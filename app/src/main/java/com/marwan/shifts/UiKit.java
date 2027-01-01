package com.marwan.shifts;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ImageView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

abstract class UiKit extends Activity {
    abstract void render();
    /** Attendance states in display order (index matches ShiftStore.ST_BIT): 0 early, 1 late, 2 deduct, 3 leave, 4 absence. */
    static final String[] ST_NAME = new String[5];
    // the marks are drawn characters, one family, one weight: an emoji in this row reads as a sticker among them
    static final String[] ST_MARK = {" ▲", " ◷", " ✕", " ▽", " ⊘"};
    /** The mark for a shift that is on time: the one state the grid draws in its own colour and no other mark. */
    static final String ST_ON_MARK = "✓";
    /** The switch track: a capsule on purpose, the platform's own shape. Named so the shape checks can exempt it. */
    static final String TAG_SWITCH = "switch";
    static final int[] ST_COL = {0xFF4DB38A, 0xFFD9A441, 0xFFD9605E, 0xFFB69CEB, 0xFF9AA3B2};
    /** "حضر بدري • مشي تمام" for a shift's status mask. */
    static String stText(int st) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ST_NAME.length; i++) if (ShiftStore.has(st, ShiftStore.ST_BIT[i])) { if (sb.length() > 0) sb.append(" • "); sb.append(ST_NAME[i]); }
        return sb.toString();
    }
    static String stMarks(int st) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ST_MARK.length; i++) if (ShiftStore.has(st, ShiftStore.ST_BIT[i])) sb.append(ST_MARK[i]);
        return sb.toString();
    }
    /** Board tokens: the second surface, a matte accent, its wash and the ink that reads on it (no neon anywhere). */
    static boolean LIGHT = false;
    /** The theme on screen: a helper has to tell a direction's night side from one of the old dark rows. */
    static int CUR = 0;
    /** True black theme: pure #000 surfaces so OLED pixels switch off, and no moving background. */
    static boolean AMOLED = false;
    /** True when the phone (and so the app) is laid out right to left. */
    static boolean RTL = true;
    /**
     * Opens the share sheet, and says so instead of crashing when the phone has nothing that can take the file.
     * Three share taps called startActivity(createChooser) unguarded: a phone with no gallery and no mail app
     * threw ActivityNotFoundException on the main thread and took the app down.
     */
    void chooser(android.content.Intent i, int titleRes) {
        try {
            startActivity(android.content.Intent.createChooser(i, Loc.s(titleRes)));
        } catch (android.content.ActivityNotFoundException none) {
            android.util.Log.w("shiftaty", "share: no app takes " + i.getType(), none);
            android.widget.Toast.makeText(this, Loc.s(R.string.share_none), android.widget.Toast.LENGTH_LONG).show();
        } catch (Throwable t) {
            // a SecurityException on the URI or a file too big for the sheet is not "no app installed", and telling
            // him that sent him looking for a gallery he already has
            android.util.Log.w("shiftaty", "share failed", t);
            android.widget.Toast.makeText(this, Loc.s(R.string.share_failed), android.widget.Toast.LENGTH_LONG).show();
        }
    }

    static final String[] KIND_NAME = new String[10];
    static final int[] KIND_HOURS = {12, 12, 24, 0, 0, 6, 6, 12, 18, 18};
    /** Loads the editable shift start times and hours (also into ShiftStore's tables). The app, the reminders and the widget run in different processes, so each entry point calls this. */
    static void applyTimes(android.content.SharedPreferences sp) {
        ShiftTimes.load(sp);
        for (int k = 0; k < KIND_HOURS.length; k++) KIND_HOURS[k] = ShiftTimes.hours(k);
    }
    static final int[] ORDER = {0, 1, 5, 6, 2, 8, 9, 3};   // the types he can pick; C and leave are gone
    static boolean off(int k) { return ShiftStore.off(k); }
    static final String[] DAYS = new String[7];
    static final String[] DAYS_SHORT = new String[7];
    static final String[] MONTHS = new String[12];
    static class AuroraView extends View {
        final android.graphics.Paint[] ps = new android.graphics.Paint[3];
        final int[] cols = {skin().cyan, skin().mag, skin().aur3};
        float phase = 0f; android.animation.ValueAnimator va; int lastW = 0; long lastDraw = 0;
        float shift = 0f; android.animation.ValueAnimator sa;
        final android.graphics.Paint pb = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        /** Slides the colour blobs sideways when the tab changes (parallax). */
        void shiftTo(final float to) {
            // a look whose onDraw draws nothing does not need a 900ms animator to move it: with motion off the shift is
            // set where the tab change put it
            if (!MotionFx.on(getContext())) { shift = to; invalidate(); return; }
            if (sa != null) sa.cancel();
            final float from = shift;
            sa = android.animation.ValueAnimator.ofFloat(0f, 1f);
            sa.setDuration(400); sa.setInterpolator(MotionFx.EASE_OUT);
            sa.addUpdateListener(a -> { shift = from + (to - from) * (Float) a.getAnimatedValue(); invalidate(); });
            sa.start();
        }
        AuroraView(Context c) { super(c); for (int i = 0; i < 3; i++) ps[i] = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG); }
        int dp(int v) { return Glass.dp(v); }
        void start() {
            if (va != null) return;
            if (AMOLED || getContext().getSharedPreferences("shifts", 0).getBoolean("staticBg", false)) { invalidate(); return; }
            // power save, a phone set to no animations, and the high-contrast looks all stop the drift
            if (!MotionFx.on(getContext())) { invalidate(); return; }
            va = android.animation.ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
            va.setDuration(40000); va.setInterpolator(new android.view.animation.LinearInterpolator());
            va.setRepeatCount(android.animation.ValueAnimator.INFINITE);
            va.addUpdateListener(a -> { long now = android.os.SystemClock.uptimeMillis(); if (now - lastDraw < 48) return; lastDraw = now; phase = (Float) a.getAnimatedValue(); invalidate(); });
            va.start();
        }
        void stop() { if (va != null) { va.cancel(); va = null; } }
        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); start(); }
        @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); stop(); }
        @Override protected void onDraw(android.graphics.Canvas cv) {
            int w = getWidth(), h = getHeight();
            if (w == 0 || AMOLED) return;   // black stays black: nothing drawn, nothing animating
            // Liquid Glass draws its blobs a little smaller, so the wash has a direction to it instead of covering the
            // whole ground evenly: an even wash behind a transparent card is a flat dark with a slightly different
            // dark in front of it, and the glass has nothing to be glass over
            float rad = w * (glass(CUR) ? 0.72f : 0.9f);
            if (lastW != w) {
                lastW = w;
                // Liquid Glass carries more of the wash than the other themes, because its cards are glass: at a
                // fourteenth of white over a deep ground there was nothing behind them to see, and "transparent"
                // read as "dark panel". Everywhere else the wash stays as faint as it was.
                int[] al = glass(CUR) ? new int[]{0x4E, 0x3A, 0x2C} : new int[]{0x14, 0x11, 0x0E};
                for (int i = 0; i < 3; i++) {
                    int c = cols[i] & 0xFFFFFF;
                    ps[i].setShader(new android.graphics.RadialGradient(0, 0, rad, (al[i] << 24) | c, c, android.graphics.Shader.TileMode.CLAMP));
                }
            }
            float[][] base = {{0.15f, 0.12f}, {0.95f, 0.45f}, {0.2f, 0.88f}};
            for (int i = 0; i < 3; i++) {
                float ox = (float) Math.sin(phase + i * 2.1f) * w * 0.18f + shift * w * (0.22f + 0.1f * i), oy = (float) Math.cos(phase * 1f + i * 1.7f) * h * 0.08f;
                cv.save(); cv.translate(base[i][0] * w + ox, base[i][1] * h + oy);
                cv.drawCircle(0, 0, rad, ps[i]);
                cv.restore();
            }
        }
    }
    /** One small icon: sun in light mode, moon in dark mode. Tap flips it. */
    static class ThemeToggle extends View {
        boolean light; float prog = 1f;
        final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        ThemeToggle(Context c, boolean light) { super(c); this.light = light; }
        void flip(boolean toLight) {
            light = toLight;
            if (!MotionFx.on(getContext())) { prog = 1f; invalidate(); return; }
            android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
            va.setDuration(MotionFx.NORMAL); va.setInterpolator(MotionFx.EASE_OUT);
            va.addUpdateListener(a -> { prog = (Float) a.getAnimatedValue(); invalidate(); });
            va.start();
        }
        @Override protected void onMeasure(int w, int h) { float d = getResources().getDisplayMetrics().density; setMeasuredDimension((int) (40 * d), (int) (40 * d)); }
        @Override protected void onDraw(android.graphics.Canvas cv) {
            float d = getResources().getDisplayMetrics().density, cx = getWidth() / 2f, cy = getHeight() / 2f, r = 6.5f * d;
            cv.save(); cv.rotate((1f - prog) * -70f, cx, cy); cv.scale(0.6f + 0.4f * prog, 0.6f + 0.4f * prog, cx, cy);
            p.setShader(null); p.setColor(skin().txt); p.setStyle(android.graphics.Paint.Style.FILL);
            if (light) {
                cv.drawCircle(cx, cy, r * 0.62f, p);
                p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(1.6f * d); p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                for (int i = 0; i < 8; i++) { cv.drawLine(cx, cy - r * 1.0f, cx, cy - r * 1.35f, p); cv.rotate(45, cx, cy); }
            } else {
                android.graphics.Path a = new android.graphics.Path(), b = new android.graphics.Path();
                a.addCircle(cx, cy, r, android.graphics.Path.Direction.CW);
                b.addCircle(cx + r * 0.6f, cy - r * 0.45f, r * 0.85f, android.graphics.Path.Direction.CW);
                a.op(b, android.graphics.Path.Op.DIFFERENCE);
                cv.drawPath(a, p);
            }
            cv.restore();
        }
    }
    static int al(int a, int c) { return (a << 24) | (c & 0xFFFFFF); }
    /**
     * The theme table. One row per theme, and a theme is never a branch inside a screen: everything a screen needs
     * comes from its row. Adding a theme is adding one row here and one name in res/array/theme_names, in both
     * languages, and nothing else.
     *
     * Palette order: skin().bg, skin().card, skin().cyan (primary), skin().mag (secondary), skin().aur3, skin().txt, skin().muted, skin().line, skin().frost, skin().deep, skin().hdr, skin().green, skin().amber.
     */
    /**
     * The other half of a look: the dimensions. A theme is a palette and a set of measurements and both live in the
     * same row, so no screen ever branches on which theme is on. These are the numbers read off the direction
     * sheets: the type ladder in sp, the line height as a multiple of the size, the corners and the rhythm in dp,
     * and how a card is built (a flat fill with a hairline, or the glass surface 4.4.4 used).
     */
    static final class Metrics {
        /** micro..display are the five named steps; num is the step a figure inside content uses (a day number in
         *  the month grid, a value on a card), so a look can run a 26sp screen title without the grid growing. */
        final int micro, small, body, title, display, num;
        final float lineMul;
        final int radius, radiusSmall, radiusPill;
        final int gutter, cardPad, cardPadY, cardGap, sectionGap, rule;
        /** rules: this look separates rows with a hairline; flat: it draws no glass.
         *  bordered is deliberately unused and stays that way: he asked for no outlines around cells, cards or chips in
         *  any theme, and the look's own borderDp is what decides one now. Do not wire it up without his word. */
        final boolean rules, bordered, flat;
        Metrics(int micro, int small, int body, int title, int display, float lineMul,
                int radius, int radiusSmall, int radiusPill, int gutter, int cardPad, int cardPadY,
                int cardGap, int sectionGap, int rule, boolean rules, boolean bordered, boolean flat) {
            this(micro, small, body, title, display, title, lineMul, radius, radiusSmall, radiusPill, gutter,
                    cardPad, cardPadY, cardGap, sectionGap, rule, rules, bordered, flat);
        }
        Metrics(int micro, int small, int body, int title, int display, int num, float lineMul,
                int radius, int radiusSmall, int radiusPill, int gutter, int cardPad, int cardPadY,
                int cardGap, int sectionGap, int rule, boolean rules, boolean bordered, boolean flat) {
            this.micro = micro; this.small = small; this.body = body; this.title = title; this.display = display;
            this.num = num;
            this.lineMul = lineMul;
            this.radius = radius; this.radiusSmall = radiusSmall; this.radiusPill = radiusPill;
            this.gutter = gutter; this.cardPad = cardPad; this.cardPadY = cardPadY;
            this.cardGap = cardGap; this.sectionGap = sectionGap; this.rule = rule;
            this.rules = rules; this.bordered = bordered; this.flat = flat;
        }
    }

    /** 4.4.4's own dimensions, kept for the six rows that shipped with them: the glass surface, 26dp corners. */
    static final Metrics M_GLASS = new Metrics(11, 13, 15, 18, 24, 1.15f, 26, 14, 16, 18, 16, 14, 12, 14, 1, false, false, false);
    /**
     * The merged default's own dimensions: 16dp corners, matte cards separated by a hairline, and a ladder that runs
     * from a 10sp caption to a 28sp display. Bordered and flat, because a shadow is what disappears on true black.
     */
    static final Metrics M_MERGE = new Metrics(10, 12, 15, 20, 28, 18, 1.24f, 16, 10, 16, 16, 16, 14, 10, 14, 1,
            true, true, true);
    /** The dimensions of the theme on screen. */
    static Metrics M = M_GLASS;

    static final class Theme {
        final int[] pal;
        /** The accent's fill value: the same hue at the value its ink needs. 0 means "derive it from the accent". */
        final int fill;
        /** The settings board's accent set. acc 0 means "take it from the palette's primary", which is what Material You does. */
        final int acc, accSoft, accInk, onAcc;
        final boolean light, amoled, dynamic;
        /** The row's dimensions: type ladder, corners, rhythm, how a card is built. */
        final Metrics m;
        Theme(int[] pal, boolean light, boolean amoled, boolean dynamic, int acc, int accSoft, int accInk, int onAcc) {
            this(pal, light, amoled, dynamic, acc, accSoft, accInk, onAcc, M_GLASS, 0);
        }
        Theme(int[] pal, boolean light, boolean amoled, boolean dynamic, int acc, int accSoft, int accInk, int onAcc, Metrics m) {
            this(pal, light, amoled, dynamic, acc, accSoft, accInk, onAcc, m, 0);
        }
        /** A row with its accent fill: the last field of the row, never set after the row is built. */
        Theme(int[] pal, boolean light, boolean amoled, boolean dynamic, int acc, int accSoft, int accInk, int onAcc,
              Metrics m, int fill) {
            this.pal = pal; this.light = light; this.amoled = amoled; this.dynamic = dynamic;
            this.acc = acc; this.accSoft = accSoft; this.accInk = accInk; this.onAcc = onAcc; this.m = m;
            this.fill = fill;
        }
    }

    /** The ids are what SharedPreferences has stored since 4.2: they keep their number for ever, whatever is added. */
    static final int THEME_DARK = 0, THEME_LIGHT = 1, THEME_SYSTEM = 2, THEME_MONET_DARK = 3, THEME_MONET_LIGHT = 4, THEME_AMOLED = 5;
    /** The direction sheets' own rows, in the order of the PDF: 6 is page 1. */
    static final int THEME_CALM_GLASS = 6;
    /** Page 6 is direction 1 drawn again by the other tool, and it draws it dark: Calm Glass's night. */
    static final int THEME_CALM_GLASS_NIGHT = 14;
    /** Page 7 is direction 2 again, drawn dark: Paper Editorial's night. */
    static final int THEME_PAPER_NIGHT = 15;
    /** Page 11: the first direction that is new rather than a second take, a printed timetable. */
    static final int THEME_TIMETABLE = 16;
    static final int THEME_TIMETABLE_NIGHT = 17;
    static final int THEME_CARDBOARD = 18;
    static final int THEME_CARDBOARD_NIGHT = 19;
    static final int THEME_DUSK = 20;
    static final int THEME_DUSK_DAY = 21;
    static final int THEME_DEEP_CLINICAL = 22;
    static final int THEME_DEEP_CLINICAL_NIGHT = 23;
    static final int THEME_HIGH_CONTRAST = 24;
    static final int THEME_HIGH_CONTRAST_NIGHT = 25;
    static final int THEME_INK = 26;
    static final int THEME_INK_NIGHT = 27;
    static final int THEME_EMERALD = 28;
    static final int THEME_EMERALD_NIGHT = 29;
    static final int THEME_SANDSTONE = 30;
    static final int THEME_SANDSTONE_NIGHT = 31;
    static final int THEME_SWISS = 32;
    static final int THEME_SWISS_NIGHT = 33;
    /** The default he set: AMOLED and Monet as one look, with a day side and a true-black night side. */
    static final int THEME_MERGE_DAY = 34;
    static final int THEME_MERGE_NIGHT = 35;
    /** Page 2 of the sheets: Paper Editorial. */
    static final int THEME_PAPER = 7;
    /** Page 3 of the sheets: Data Dashboard. */
    static final int THEME_DASH = 8;
    /** The same direction after dark. */
    static final int THEME_DASH_NIGHT = 9;
    /** The sheet's fourth direction, and its night. */
    static final int THEME_CLINICAL = 10;
    static final int THEME_CLINICAL_NIGHT = 11;
    /** The sheet's fifth direction is dark first, so its counterpart is the day. */
    static final int THEME_NIGHTFIRST = 12;
    static final int THEME_NIGHTFIRST_DAY = 13;

    static final int[][] MATTE = {
        {0xFF0E1013, 0xFF171A20, 0xFF7FA6F5, 0xFFB69CEB, 0xFF7C8AA5, 0xFFECEFF4, 0xFF8B93A1, 0xFF2A2F39, 0xFFFFFFFF, 0xFF12151A, 0xFF1F232B, 0xFF4DB38A, 0xFFD9A441},
        {0xFFF3F4F6, 0xFFFFFFFF, 0xFF2F5AD0, 0xFF6B45C8, 0xFF64748B, 0xFF14181F, 0xFF5B6472, 0xFFDDE1E7, 0xFF000000, 0xFFEBEDF0, 0xFFE3E6EA, 0xFF1C8A5C, 0xFFB5740C}};
    /** Fixed fallback when the phone has no Material You palette (Android 11 and below, or a stripped ROM). */
    static final int[][] MONET_FALLBACK = {
        {0xFF121216, 0xFF1C1B20, 0xFFD0BCFF, 0xFFCCC2DC, 0xFF8E9099, 0xFFE7E1E9, 0xFF9A94A3, 0xFF3A3843, 0xFFFFFFFF, 0xFF0D0C11, 0xFF26242B, 0xFF8FD3A8, 0xFFE8C07A},
        {0xFFFDF7FF, 0xFFFFFFFF, 0xFF6750A4, 0xFF625B71, 0xFF7D5260, 0xFF1D1B20, 0xFF5A5563, 0xFFCAC4D0, 0xFF000000, 0xFFF2ECF4, 0xFFEDE6EF, 0xFF1C8A5C, 0xFFB5740C}};
    /** True black: surfaces barely lift off the background and the hairlines do the work; accents are bright but not neon. */
    /**
     * True black, and a hairline that is a line: #22252C measured 1.3:1 on black, which is a line you cannot see on
     * his phone at night, and the merged palette's own #3A3E46 measured 2.0:1 there. The AMOLED row takes that value
     * (found by the merged look's test once the merged look was folded into the app's own family).
     */
    static final int[] AMOLED_PAL = {0xFF000000, 0xFF0D0E11, 0xFF8AB4FF, 0xFFC4A8FF, 0xFF5E6B88, 0xFFF4F6FA, 0xFF8C93A0, 0xFF3A3E46, 0xFFFFFFFF, 0xFF050506, 0xFF16181D, 0xFF52C79A, 0xFFE3B04B};

    /**
     * اتجاه ١: زجاج هادئ / Calm Glass, measured off page 1 of the sheets: a cool paper ground, white cards, one deep
     * teal accent, 20dp corners, hairlines instead of shadows, and a ladder that runs from a 10sp caption to a 26sp
     * screen title and a 32sp display.
     */
    static final int[] CALM_GLASS = {0xFFF2F6F7, 0xFFFDFDFD, 0xFF306860, 0xFF4A7A73, 0xFF6E9A93, 0xFF1B2422, 0xFF5F6B6A,
            0xFFDCE4E4, 0xFFFFFFFF, 0xFFE7EBEA, 0xFFEBF1F1, 0xFF2F6B4F, 0xFFA8762A};
    static final Metrics M_CALM_GLASS = new Metrics(10, 12, 15, 26, 32, 20, 1.28f, 20, 12, 16, 16, 16, 16, 10, 14, 1, true, false, true);

    /**
     * The same direction after dark, taken off page 6 of the sheets: the cool paper goes to a blue-black #151C24, the
     * white cards to #222931, and the one teal is the same hue lifted until the figures read on it (2.7:1 becomes
     * 6.7:1). The measurements are the light row's, untouched, so the shape never changes with the mode.
     */
    static final int[] CALM_GLASS_NIGHT = {0xFF151C24, 0xFF222931, 0xFF5FBFAF, 0xFF7FA9A3, 0xFF8FA8A6, 0xFFECF0EF,
            0xFF98A6A4, 0xFF2C333C, 0xFF1B222A, 0xFF10161C, 0xFF1E262E, 0xFF6FCFA8, 0xFFE0A44F};

    /** Page 2: warm sand ground, paper cards, navy accent, ink text. Flat, 1px rules, 8-10dp corners. */
    static final int[] PAPER = {0xFFE6E2D7, 0xFFF6F3EC, 0xFF214771, 0xFF84473E, 0xFF4F6070, 0xFF15130F, 0xFF67645A,
            0xFFD8D1C2, 0xFFFAF9F4, 0xFFEFECE5, 0xFFE5ECF4, 0xFF3C6B4A, 0xFFA8762A};
    static final Metrics M_PAPER = new Metrics(10, 12, 15, 20, 28, 18, 1.22f, 10, 6, 8, 18, 14, 14, 10, 16, 1, true, true, true);

    /**
     * The same paper after dark, off page 7: the sand goes to a warm near-black #1B1A16 with the cards at #26231E,
     * the navy lifts to #8FA9EA so it can be read as text, and the fill value is the sheet's own #1E3B8B, which
     * carries white at 10.2:1. The measurements are the light row's, untouched.
     */
    static final int[] PAPER_NIGHT = {0xFF1B1A16, 0xFF26231E, 0xFF8FA9EA, 0xFFC79A8E, 0xFFA8A093, 0xFFF5F1E6,
            0xFFA9A292, 0xFF3A362E, 0xFF2B2822, 0xFF14130F, 0xFF332F28, 0xFF6FC79A, 0xFFE0B05A};

    /** Page 3: cool grey ground, white cards, one blue, figures on an 8px grid with 1px rules. */
    static final int[] DASH = {0xFFEFF2F7, 0xFFFFFFFF, 0xFF235688, 0xFF5A7696, 0xFF8FA6BF, 0xFF16202B, 0xFF676E7C,
            0xFFE3E6EB, 0xFFF7F8FC, 0xFFE8EDF4, 0xFFEDF1F7, 0xFF2C7A5B, 0xFFB4762A};
    static final Metrics M_DASH = new Metrics(9, 11, 14, 18, 26, 20, 1.18f, 8, 4, 6, 14, 12, 12, 8, 12, 1, true, true, true);

    /** Clinical Calm, page 4 of the sheets: warm sand under warm white cards, one deep green, 28dp roundness. */
    static final int[] CLINICAL = {0xFFF3F2ED, 0xFFFAF9F4, 0xFF386B5A, 0xFF966A3D, 0xFF6B7F76, 0xFF181713, 0xFF6C6A62,
            0xFFE1DED3, 0xFFE9E8E3, 0xFFE3ECE7, 0xFFEDEBE2, 0xFF2F7A5A, 0xFFB07A2E};
    /** The same calm after dark: the sand goes to a warm near-black, the green lifts until it reads. */
    static final int[] CLINICAL_NIGHT = {0xFF171A18, 0xFF1F2320, 0xFF7FBFA6, 0xFFC79067, 0xFF9AAAA2, 0xFFF1EFE7,
            0xFFA8A79C, 0xFF2C322E, 0xFF232824, 0xFF1B2621, 0xFF1D211E, 0xFF6FBF9A, 0xFFD9A45E};
    /** Night-First Dark, page 5: near-black under a blue-dark card, amber kept for the night and what is urgent. */
    static final int[] NIGHTFIRST = {0xFF0D0E12, 0xFF141821, 0xFFE5A54B, 0xFFD08A6A, 0xFF8FA0C0, 0xFFFCFCFC, 0xFF8A8F9C,
            0xFF232833, 0xFF1C2029, 0xFF101319, 0xFF181C25, 0xFF6FBF9A, 0xFFE5A54B};
    /** Its day: the same amber, darkened until it reads on paper, and the same cool cast in the greys. */
    static final int[] NIGHTFIRST_DAY = {0xFFF2F3F7, 0xFFFFFFFF, 0xFFB87A18, 0xFFB07A5A, 0xFF6F7F9E, 0xFF14161C,
            0xFF686E7D, 0xFFE1E4EB, 0xFFEDEFF4, 0xFFF7F8FA, 0xFFF0F2F6, 0xFF2F7A5A, 0xFFB87A18};
    static final Metrics M_NIGHTFIRST = new Metrics(10, 12, 14, 17, 24, 18, 1.2f, 12, 8, 16, 14, 14, 12, 10, 12, 1,
            true, true, true);

    /**
     * Direction 6, page 11 of the sheets: a timetable. Paper ground, square corners, and every division made by a
     * 1px near-black rule instead of a gap, so the panels butt against each other like a printed schedule. One print
     * red does the accent work, with blue and green left for the bars they belong to.
     */
    static final int[] TIMETABLE = {0xFFF3F2ED, 0xFFFFFFFF, 0xFFB3272B, 0xFF1F4CD2, 0xFF1F9E8A, 0xFF131313, 0xFF6B6A64,
            0xFF131313, 0xFFE5E4DF, 0xFFEAE7E0, 0xFFE5E4DF, 0xFF1F7A5C, 0xFFA8762A};
    static final Metrics M_TIMETABLE = new Metrics(10, 11, 13, 16, 26, 16, 1.2f, 0, 0, 0, 12, 12, 10, 0, 0, 1,
            true, true, true);
    /** The same schedule after dark: the paper goes to #131313, the red lifts to #F08A84 so it reads as text, and the
     *  fill value stays the print red, which carries white at 6.5:1 on either side. */
    static final int[] TIMETABLE_NIGHT = {0xFF131313, 0xFF1A1C19, 0xFFF08A84, 0xFF7FA0EE, 0xFF63C4B2, 0xFFF3F2ED,
            0xFF9A9A93, 0xFF3A3A38, 0xFF1F211E, 0xFF0E0F0D, 0xFF242622, 0xFF6FC79A, 0xFFD9A45E};

    /** Page 12 of the sheets: direction 7, Cardboard. Muted sand paper, a muted teal, soft corners. */
    static final int[] CARDBOARD = {0xFFF4EFEB, 0xFFFAF7F0, 0xFF1F7A6E, 0xFFAE523C, 0xFFCAA46C, 0xFF221F1A, 0xFF726B61,
            0xFFE4DBD2, 0xFFEFE8E2, 0xFFF7F2EC, 0xFFEFE8E2, 0xFF2F7A5A, 0xFF8A5A16};
    /** 18dp corners and 16dp padding: the sheet's cards are the softest on the block bar Timetable's rules. */
    static final Metrics M_CARDBOARD = new Metrics(11, 13, 15, 18, 26, 18, 1.25f, 18, 12, 16, 16, 16, 14, 10, 14, 1,
            false, false, true);
    /** Cardboard after dark: the sand goes to a warm near-black and the teal lifts until it reads as text; the fill
     *  value stays the deeper teal, which carries white at 5.2:1. */
    static final int[] CARDBOARD_NIGHT = {0xFF221F1A, 0xFF2B2620, 0xFF5FC4B4, 0xFFD08A76, 0xFFD9B07E, 0xFFF4EFE7,
            0xFFA69C90, 0xFF3A342C, 0xFF332D26, 0xFF2A2520, 0xFF241F1B, 0xFF6FC79A, 0xFFD9A45E};

    /** Page 13 of the sheets: direction 8, Dusk. Indigo-violet ground, stepped surfaces, a muted lavender. */
    static final int[] DUSK = {0xFF181423, 0xFF201B31, 0xFFB6A4D8, 0xFFD0AABF, 0xFF8E7FC0, 0xFFFCFCFC,
            0xFF9A93AE, 0xFF312A4B, 0xFF28223C, 0xFF241E36, 0xFF1C1729, 0xFF6FC79A, 0xFFD9A45E};
    /** Dusk's day: the same violet hue at high value and low saturation, so it reads as the same family in
     *  daylight, and the lavender keeps its hue and its chroma while its value drops until it carries ink. */
    static final int[] DUSK_DAY = {0xFFE8E4F5, 0xFFF9F7FF, 0xFF7A689C, 0xFF7A3759, 0xFF6B5CA5, 0xFF14121A,
            0xFF686570, 0xFFC8C1DB, 0xFFEEEAF9, 0xFFDCD5ED, 0xFFEEEAF9, 0xFF2F7A5A, 0xFF8A5A16};
    static final Metrics M_DUSK = new Metrics(11, 13, 15, 18, 26, 20, 1.24f, 20, 12, 16, 16, 16, 14, 10, 14, 1,
            false, false, true);

    /** Page 14 of the sheets: direction 9, Deep Clinical Blue. White cards on a pale blue-grey, one strong blue. */
    static final int[] DEEP_CLINICAL = {0xFFE8EDF1, 0xFFFFFFFF, 0xFF0B5FFF, 0xFF0D2237, 0xFF4F7090, 0xFF0D2237,
            0xFF5D6B79, 0xFFD7E0E7, 0xFFF1F5F8, 0xFFF7FAFC, 0xFFEAF0F4, 0xFF1F7A5C, 0xFFA8762A};
    /** After dark the navy takes the ground and the blue lifts until it reads as text; the fill stays #0B5FFF,
     *  which carries white at 5.13:1 on either side. */
    static final int[] DEEP_CLINICAL_NIGHT = {0xFF081827, 0xFF0D2237, 0xFF6B9BFF, 0xFFA8C4E8, 0xFF7FA0C0, 0xFFFFFFFF,
            0xFF8FA3B5, 0xFF1B3348, 0xFF112C44, 0xFF0F2739, 0xFF0B1F30, 0xFF5FBF95, 0xFFD9A45E};
    static final Metrics M_DEEP_CLINICAL = new Metrics(10, 12, 15, 17, 24, 18, 1.2f, 10, 6, 16, 14, 14, 12, 8, 12, 1,
            true, true, true);

    /** Page 15 of the sheets: direction 10, High Contrast. White cards on white, separated by a 2px black rule. */
    static final int[] HIGH_CONTRAST = {0xFFFFFFFF, 0xFFFFFFFF, 0xFF0246FF, 0xFF000000, 0xFF4A4A4A, 0xFF000000,
            0xFF4A4A4A, 0xFF000000, 0xFFD9D9D9, 0xFFF2F2F2, 0xFFD9D9D9, 0xFF006B3C, 0xFF8A4B00};
    /** Its night is a true inversion: black ground, white ink, the same rules doing the separating. The blue stays a
     *  flat fill carrying white and is never drawn as a glow. */
    static final int[] HIGH_CONTRAST_NIGHT = {0xFF000000, 0xFF000000, 0xFF6E9BFF, 0xFFFFFFFF, 0xFFC8C8C8, 0xFFFFFFFF,
            0xFFC8C8C8, 0xFFFFFFFF, 0xFF1A1A1A, 0xFF141414, 0xFF1A1A1A, 0xFF3FD68A, 0xFFFFB74D};
    static final Metrics M_HIGH_CONTRAST = new Metrics(12, 14, 16, 20, 28, 20, 1.3f, 6, 4, 6, 16, 16, 14, 10, 14, 2,
            true, true, true);

    /** Page 16 of the sheets: direction 11, Ink. Warm paper, ink black, one ochre line, a very large figure. */
    static final int[] INK = {0xFFF6F3EC, 0xFFFFFDF7, 0xFF7A5A2E, 0xFF1A1713, 0xFF6B6157, 0xFF14110D, 0xFF6E675C,
            0xFFD9D2C4, 0xFFEFEAE0, 0xFFE8E5DE, 0xFFE1DCCF, 0xFF2F7A5A, 0xFFA8762A};
    /** Ink after dark: the paper goes to a warm near-black and the ochre lifts until it reads. */
    static final int[] INK_NIGHT = {0xFF14120E, 0xFF1C1915, 0xFFD8B77E, 0xFFF5F0E6, 0xFF9A9285, 0xFFF5F0E6,
            0xFF9A9285, 0xFF34302A, 0xFF221E19, 0xFF1C1915, 0xFF221E19, 0xFF6FC79A, 0xFFD9A45E};
    /** The sheet's own type scale runs to a 76pt figure; the ladder stops at the display step, which carries it. */
    static final Metrics M_INK = new Metrics(10, 12, 14, 18, 40, 18, 1.28f, 2, 2, 2, 18, 16, 14, 12, 16, 1,
            true, true, true);

    /** Page 17 of the sheets: direction 12, Emerald. White cards on a pale green-grey, one green. */
    static final int[] EMERALD = {0xFFF5F6F1, 0xFFFFFFFF, 0xFF167553, 0xFF7A4B2A, 0xFF5F7E6F, 0xFF12211A, 0xFF63706A,
            0xFFDCE1DA, 0xFFEEEFEA, 0xFFE9EAE5, 0xFFE2E5DE, 0xFF167553, 0xFFA8762A};
    static final int[] EMERALD_NIGHT = {0xFF0F1512, 0xFF161D19, 0xFF4FBF94, 0xFFC79067, 0xFF7FA093, 0xFFF1F4F0,
            0xFF8FA096, 0xFF24302A, 0xFF1A231E, 0xFF1A231E, 0xFF202A24, 0xFF4FBF94, 0xFFD9A45E};
    static final Metrics M_EMERALD = new Metrics(10, 12, 15, 18, 26, 18, 1.24f, 16, 10, 16, 16, 16, 14, 10, 14, 1,
            false, false, true);

    /** Page 18 of the sheets: direction 13, Sandstone. The same build as Emerald on warm sand, one terracotta. */
    static final int[] SANDSTONE = {0xFFF6EDE4, 0xFFFFFDFA, 0xFFA95032, 0xFF6B5B4A, 0xFFA98467, 0xFF2A211A, 0xFF78685B,
            0xFFE2D5C6, 0xFFEEE6DB, 0xFFE9E0D1, 0xFFE2D6C5, 0xFF2F7A5A, 0xFFA8762A};
    static final int[] SANDSTONE_NIGHT = {0xFF171210, 0xFF201917, 0xFFE08A6A, 0xFFC4A98F, 0xFFA98467, 0xFFF7EFE6,
            0xFFA08D7C, 0xFF352A24, 0xFF241C19, 0xFF241C19, 0xFF2A211D, 0xFF6FC79A, 0xFFD9A45E};

    /** Page 19 of the sheets: direction 14, Swiss Print. White on grey, ink black rules, one red, square corners. */
    static final int[] SWISS = {0xFFE9E9E9, 0xFFFFFFFF, 0xFFD51F2B, 0xFF171717, 0xFF6B6B6B, 0xFF111111, 0xFF5C5C5C,
            0xFF111111, 0xFFF2F2F2, 0xFFE9E9E9, 0xFFDEDEDE, 0xFF157553, 0xFFA8762A};
    static final int[] SWISS_NIGHT = {0xFF0B0B0B, 0xFF141414, 0xFFFF5A5A, 0xFFFFFFFF, 0xFF9A9A9A, 0xFFFAFAFA,
            0xFFA8A8A8, 0xFFFFFFFF, 0xFF1C1C1C, 0xFF141414, 0xFF1C1C1C, 0xFF4FBF94, 0xFFD9A45E};
    static final Metrics M_SWISS = new Metrics(11, 12, 15, 20, 28, 20, 1.2f, 0, 0, 0, 14, 14, 12, 8, 12, 3,
            true, true, true);

    static final Metrics M_CLINICAL = new Metrics(12, 14, 16, 20, 28, 22, 1.35f, 28, 16, 16, 20, 20, 18, 12, 16, 1,
            true, true, true);

    /**
     * The dark side of a direction is its own palette turned down, not inverted greys: the ground keeps the
     * direction's hue at low value, the card is one step above it, the accent is the same hue lifted until the
     * figures still read, and the metrics are the light row's, untouched, so the shape never changes with the mode.
     */
    static final int[] DASH_NIGHT = {0xFF12161C, 0xFF1A2028, 0xFF6EA8E0, 0xFF8FA6BF, 0xFFA9BED6, 0xFFE8EDF4, 0xFF98A2AE,
            0xFF262E38, 0xFF1E252E, 0xFF151B22, 0xFF1B232C, 0xFF5FBF95, 0xFFD9A45E};

    /**
     * The rows, in id order. Every screen and every list indexes this table, so the number of themes is
     * THEME_TABLE.length and never a constant written down somewhere else.
     */
    /** The two ids Liquid Glass draws with: the app's own look from here on. */
    static final int THEME_GLASS_DAY = 36;
    static final int THEME_GLASS_NIGHT = 37;

    /**
     * Liquid Glass's fallback palette: the aurora's blue and teal when the phone has no wallpaper colours to give.
     * Index 10 is the rest cell's fill (a recorded Off day), and it is a step below the card on both sides: at #F4F7FB
     * a rest day was white on the white card by day, so the cell was there and could not be seen.
     */
    static final int[] GLASS_DAY = {0xFFEEF2F7, 0xFFFFFFFF, 0xFF3D6FB4, 0xFF5B8FD6, 0xFF7FB6C9, 0xFF16202B,
            0xFF5A6675, 0xFFD6DEE8, 0xFFFFFFFF, 0xFFE8EDF4, 0xFFE4EAF2, 0xFF1F8A63, 0xFF9A6A12};
    static final int[] GLASS_NIGHT = {0xFF080B12, 0xFF12161F, 0xFF6FA8FF, 0xFF9BC0FF, 0xFF5FBFAF, 0xFFE9EEF6,
            0xFF8C93A0, 0xFF222833, 0xFFFFFFFF, 0xFF05070C, 0xFF0B1018, 0xFF52C79A, 0xFFE3B04B};

    static final Theme[] THEME_TABLE = {
        new Theme(MATTE[0], false, false, false, 0xFF6FA9A1, al(0x1C, 0xFF6FA9A1), 0xFFA6D0C9, 0xFF06100E),
        new Theme(MATTE[1], true, false, false, 0xFF2E6A62, al(0x14, 0xFF2E6A62), 0xFF1F4E48, 0xFFFFFFFF),
        new Theme(MATTE[0], false, false, false, 0xFF6FA9A1, al(0x1C, 0xFF6FA9A1), 0xFFA6D0C9, 0xFF06100E),
        new Theme(MONET_FALLBACK[0], false, false, true, 0, 0, 0xFFA6D0C9, 0xFF06100E),
        new Theme(MONET_FALLBACK[1], true, false, true, 0, 0, 0xFF1F4E48, 0xFFFFFFFF),
        new Theme(AMOLED_PAL, false, true, false, 0xFF6FA9A1, 0xFF0E1C1A, 0xFFA6D0C9, 0xFF06100E),
        new Theme(CALM_GLASS, true, false, false, 0xFF306860, al(0x14, 0xFF306860), 0xFF24504A, 0xFFFFFFFF, M_CALM_GLASS),
        new Theme(PAPER, true, false, false, 0xFF214771, 0xFFE5ECF4, 0xFF1B3557, 0xFFFFFFFF, M_PAPER),
        new Theme(DASH, true, false, false, 0xFF235688, 0xFFE3EAF3, 0xFF1B4569, 0xFFFFFFFF, M_DASH),
        new Theme(DASH_NIGHT, false, false, false, 0xFF6EA8E0, 0xFF1B2734, 0xFF9CC6EE, 0xFF0B1117, M_DASH, 0xFF436688),
        new Theme(CLINICAL, true, false, false, 0xFF386B5A, 0xFFE3ECE7, 0xFF2A5446, 0xFFFFFFFF, M_CLINICAL),
        new Theme(CLINICAL_NIGHT, false, false, false, 0xFF7FBFA6, 0xFF1B2621, 0xFF9FD6C0, 0xFF0C1210, M_CLINICAL, 0xFF476A5C),
        new Theme(NIGHTFIRST, false, false, false, 0xFFE5A54B, 0xFF1B1F26, 0xFFF0C079, 0xFF0B0C10, M_NIGHTFIRST, 0xFFE5A54B),
        new Theme(NIGHTFIRST_DAY, true, false, false, 0xFFB87A18, 0xFFF6EFE2, 0xFF8C5C10, 0xFFFFFFFF, M_NIGHTFIRST),
        new Theme(CALM_GLASS_NIGHT, false, false, false, 0xFF5FBFAF, al(0x1C, 0xFF5FBFAF), 0xFF9FD9D0, 0xFF06100E, M_CALM_GLASS, 0xFF306860),
        new Theme(PAPER_NIGHT, false, false, false, 0xFF8FA9EA, al(0x1C, 0xFF8FA9EA), 0xFFB7C8F2, 0xFF0D1830, M_PAPER, 0xFF1E3B8B),
        new Theme(TIMETABLE, true, false, false, 0xFFB3272B, 0xFFF3E4E3, 0xFF8C1D21, 0xFFFFFFFF, M_TIMETABLE),
        new Theme(TIMETABLE_NIGHT, false, false, false, 0xFFF08A84, al(0x1C, 0xFFF08A84), 0xFFF7B4AF, 0xFF2A0806, M_TIMETABLE, 0xFFB3272B),
        new Theme(CARDBOARD, true, false, false, 0xFF1F7A6E, 0xFFDCEBE7, 0xFF175F55, 0xFFFFFFFF, M_CARDBOARD, 0xFF1F7A6E),
        new Theme(CARDBOARD_NIGHT, false, false, false, 0xFF5FC4B4, al(0x1C, 0xFF5FC4B4), 0xFF8FD8CC, 0xFF0F2B27, M_CARDBOARD, 0xFF1F7A6E),
        // Dusk's fill carries dark ink on purpose, the way Night-First's amber does: the lavender measures 7.88:1
        // under #1A1526 and only 2.26:1 under white. The ink is measured on the fill, not assumed to be white, so
        // do not "fix" this to white.
        new Theme(DUSK, false, false, false, 0xFFB6A4D8, al(0x1C, 0xFFB6A4D8), 0xFFD6C9EC, 0xFF1A1526, M_DUSK),
        new Theme(DUSK_DAY, true, false, false, 0xFF7A689C, 0xFFE4DEF4, 0xFF7A689C, 0xFFFFFFFF, M_DUSK, 0xFF6A588C),
        new Theme(DEEP_CLINICAL, true, false, false, 0xFF0B5FFF, 0xFFDCE8FF, 0xFF0B5FFF, 0xFFFFFFFF, M_DEEP_CLINICAL),
        new Theme(DEEP_CLINICAL_NIGHT, false, false, false, 0xFF6B9BFF, al(0x1C, 0xFF6B9BFF), 0xFF9DBBFF, 0xFF06121E, M_DEEP_CLINICAL, 0xFF0B5FFF),
        new Theme(HIGH_CONTRAST, true, false, false, 0xFF0246FF, 0xFFD9E3FF, 0xFF0246FF, 0xFFFFFFFF, M_HIGH_CONTRAST),
        new Theme(HIGH_CONTRAST_NIGHT, false, false, false, 0xFF6E9BFF, al(0x22, 0xFF6E9BFF), 0xFF9DBBFF, 0xFF000000, M_HIGH_CONTRAST, 0xFF0246FF),
        new Theme(INK, true, false, false, 0xFF7A5A2E, 0xFFEFE6D4, 0xFF7A5A2E, 0xFFFFFFFF, M_INK, 0xFF7A5A2E),
        new Theme(INK_NIGHT, false, false, false, 0xFFD8B77E, al(0x1C, 0xFFD8B77E), 0xFFEBD3A9, 0xFF1B1509, M_INK, 0xFF7A5A2E),
        new Theme(EMERALD, true, false, false, 0xFF167553, 0xFFDCEFE7, 0xFF167553, 0xFFFFFFFF, M_EMERALD, 0xFF167553),
        new Theme(EMERALD_NIGHT, false, false, false, 0xFF4FBF94, al(0x1C, 0xFF4FBF94), 0xFF7FD8B6, 0xFF04140D, M_EMERALD, 0xFF167553),
        new Theme(SANDSTONE, true, false, false, 0xFFA95032, 0xFFF2DFD6, 0xFFA95032, 0xFFFFFFFF, M_EMERALD, 0xFFA95032),
        new Theme(SANDSTONE_NIGHT, false, false, false, 0xFFE08A6A, al(0x1C, 0xFFE08A6A), 0xFFF0B49B, 0xFF22100A, M_EMERALD, 0xFFA95032),
        new Theme(SWISS, true, false, false, 0xFFD51F2B, 0xFFF7D9DB, 0xFFD51F2B, 0xFFFFFFFF, M_SWISS, 0xFFD51F2B),
        new Theme(SWISS_NIGHT, false, false, false, 0xFFFF5A5A, al(0x22, 0xFFFF5A5A), 0xFFFF8C8C, 0xFF140306, M_SWISS, 0xFFD51F2B),
        // The default: AMOLED and Monet in one look. The palette is the phone's wallpaper, resolved in monetMerge;
        // the only thing decided here is that the night side is true black and that both sides are matte and bordered.
        // acc 0 means «take the wallpaper's primary», accInk 0 means «derive the ink from that primary».
        new Theme(MONET_FALLBACK[1], true, false, true, 0, 0, 0, 0xFFFFFFFF, M_MERGE),
        new Theme(MONET_FALLBACK[0], false, true, true, 0, 0, 0, 0xFFFFFFFF, M_MERGE),
        // Liquid Glass, the app's own look: the wallpaper's accents over a deep ground at night and a soft one by
        // day, with the glass itself drawn by Glass.Surface. The ground and the cards are decided here, not measured
        // off the wallpaper, so the aurora is the only thing the phone's colours move.
        new Theme(GLASS_DAY, true, false, true, 0, 0, 0, 0xFFFFFFFF, M_GLASS),
        new Theme(GLASS_NIGHT, false, false, true, 0, 0, 0, 0xFFFFFFFF, M_GLASS)
    };

    static int themeCount() { return THEME_TABLE.length; }
    static Theme themeAt(int t) { return THEME_TABLE[norm(t)]; }
    /** Theme names, filled from res/array/theme_names at the same index as the table. */
    static final String[] THEME_NAME = new String[THEME_TABLE.length];

    static int norm(int t) { return t >= 0 && t < THEME_TABLE.length ? t : 0; }

    /**
     * One picker row: the id the row stores, and the two sides it draws as. The three numbers used to be three
     * arrays read in step by every helper, which is how a row could be added to one and forgotten in another. A row
     * is one line here, and adding a direction is adding a line.
     */
    static final class PickRow {
        final int id, day, night;
        PickRow(int id, int day, int night) { this.id = id; this.day = day; this.night = night; }
    }

    /**
     * The picker's twenty rows, in order: the six looks 4.4.4 already shipped, then the fourteen directions from the
     * sheets. A direction is one row, because its night side is not a second choice, it is the same look after dark.
     */
    static final PickRow[] PICKS = {
            new PickRow(34, 34, 35),
            new PickRow(2, 2, 2),
            new PickRow(3, 3, 3),
            new PickRow(4, 4, 4),
            new PickRow(5, 5, 5),
            new PickRow(6, 6, 14),
            new PickRow(7, 7, 15),
            new PickRow(8, 8, 9),
            new PickRow(10, 10, 11),
            new PickRow(12, 13, 12),
            new PickRow(16, 16, 17),
            new PickRow(18, 18, 19),
            new PickRow(20, 21, 20),
            new PickRow(22, 22, 23),
            new PickRow(24, 24, 25),
            new PickRow(26, 26, 27),
            new PickRow(28, 28, 29),
            new PickRow(30, 30, 31),
            new PickRow(32, 32, 33)
    };

    /**
     * The eight looks the app keeps, each one design with its day and its night side. A family is a data row: cutting
     * the list later is deleting a line here, and nothing in a screen knows how many there are.
     *
     * Chosen from the twenty that shipped, by character, with two rules: the app's own look stays because the stored
     * default points at it, and high contrast stays because it is not a look but how someone who cannot read the
     * screen uses the app.
     */
    static final class Family {
        final int day, night;
        Family(int day, int night) { this.day = day; this.night = night; }
    }

    /**
     * The six families the picker draws, in order. Liquid Glass is the app's own look; it is not the default a
     * fresh install opens on, which is AMOLED (Selection.AMOLED_FAMILY), and the two surfaces that are one colour
     * by nature carry the same row on both sides.
     *
     * The ids keep their numbers for ever, and the order of this list is what a saved family index means: a family
     * is only ever added at the end or replaced in place, never inserted, or every saved choice moves with it.
     */
    static final Family[] FAMILIES = {
            new Family(THEME_GLASS_DAY, THEME_GLASS_NIGHT),   // زجاج سائل
            new Family(THEME_INK, THEME_INK_NIGHT),           // حبر
            new Family(THEME_EMERALD, THEME_EMERALD_NIGHT),   // زمردي
            new Family(THEME_SANDSTONE, THEME_SANDSTONE_NIGHT), // حجر رملي
            new Family(THEME_AMOLED, THEME_AMOLED),           // أسود AMOLED
            new Family(THEME_HIGH_CONTRAST, THEME_HIGH_CONTRAST_NIGHT) // تباين عالٍ
    };

    /** «اتبع نظام الموبايل», its own choice and not a family: it is the phone's answer, not a look. */
    static final int FOLLOW_SYSTEM = 2;

    /** The twelve looks the picker draws, six families' day then its night, in the order of the families. */
    static final int[] CHOICES = choices();

    static int[] choices() {
        int[] out = new int[FAMILIES.length * 2];
        for (int i = 0; i < FAMILIES.length; i++) {
            out[i * 2] = FAMILIES[i].day;
            out[i * 2 + 1] = FAMILIES[i].night;
        }
        return out;
    }

    static boolean isChoice(int t) {
        for (int c : CHOICES) if (c == t) return true;
        return t == FOLLOW_SYSTEM;
    }

    /**
     * Where a stored look lands once the list is cut: a kept look stays itself, the follow-system choice stays, and a
     * look that is no longer offered lands on the day or night side of the app's own family, by whether it was a
     * light look. A phone sitting on a dropped id never ends up on nothing.
     */
    static int kept(int t) {
        t = norm(t);
        if (isChoice(t)) return t;
        // the plan's default family, AMOLED, not the first row: a phone whose look is gone opens where a fresh
        // install opens, and family 0 is Liquid Glass
        Family def = FAMILIES[Selection.AMOLED_FAMILY];
        return themeAt(t).light ? def.day : def.night;
    }

    /** The ids the picker offers, in order: what the row grid draws, read from the rows themselves. */
    static final int[] PICK = pickIds();

    /** The light side of each row, read from the rows: the arrays are views of PICKS, never a second source. */
    static final int[] PAIR_DAY = pickSide(true);
    /** The dark side of each row, read from the rows. */
    static final int[] PAIR_NIGHT = pickSide(false);

    static int[] pickSide(boolean day) {
        int[] out = new int[PICKS.length];
        for (int i = 0; i < PICKS.length; i++) out[i] = day ? PICKS[i].day : PICKS[i].night;
        return out;
    }

    static int[] pickIds() {
        int[] out = new int[PICKS.length];
        for (int i = 0; i < PICKS.length; i++) out[i] = PICKS[i].id;
        return out;
    }

    /** The row a stored id belongs to, or -1 for an id the picker does not offer. */
    static int pickRowOf(int t) {
        for (int i = 0; i < PICKS.length; i++)
            if (PICKS[i].id == t || PICKS[i].day == t || PICKS[i].night == t) return i;
        return -1;
    }

    static int pickIndex(int t) {
        for (int i = 0; i < PICKS.length; i++) if (PICKS[i].id == t) return i;
        return -1;
    }

    static boolean isMonet(int t) { return themeAt(t).dynamic; }
    /** The thirteen colours actually drawn: the row's own palette, or the phone's wallpaper colours for Material You. */
    static int[] palette(Context ctx, int t) {
        Theme th = themeAt(t);
        if (!th.dynamic) return th.pal;
        if (glass(t)) return glassMerge(ctx, th.light);
        if (merged(t)) return monetMerge(ctx, th.light);
        return monet(ctx, th.light);
    }
    /** The two rows that are AMOLED and Monet in one: the wallpaper's accent, on true black or on white. */
    static boolean merged(int t) { return t == THEME_MERGE_DAY || t == THEME_MERGE_NIGHT; }

    /** The app's own look: Liquid Glass. */
    static boolean glass(int t) { return t == THEME_GLASS_DAY || t == THEME_GLASS_NIGHT; }

    /**
     * The Liquid Glass palette: the wallpaper's accents for the aurora and for the accent, over the two grounds this
     * look is drawn on - #080B12 at night, #EEF2F7 by day - with the cards and the inks decided here so the glass
     * reads the same whatever the wallpaper is.
     */
    static int[] glassMerge(Context ctx, boolean light) {
        int[] m = monet(ctx, light);
        if (light) {
            // the day side: a soft ground, white glass on it, and the wallpaper's accent deepened until it reads as
            // text on white rather than as a tint
            int acc = readable(m[2], 0xFFEEF2F7, 0xFF16202B, 4.5);
            return new int[]{0xFFEEF2F7, 0xFFFFFFFF, acc, m[3], m[4], 0xFF16202B, 0xFF5A6675, 0xFFD6DEE8,
                    0xFFFFFFFF, 0xFFE8EDF4, 0xFFE4EAF2, 0xFF1F8A63, 0xFF9A6A12};
        }
        // the night side: the deep ground, the card one step above it, and inks that read on both
        int acc = m[2];
        return new int[]{0xFF080B12, 0xFF12161F, acc, m[3], m[4], 0xFFE9EEF6, 0xFF8C93A0, 0xFF222833,
                0xFFFFFFFF, 0xFF05070C, 0xFF0B1018, 0xFF52C79A, 0xFFE3B04B};
    }

    /**
     * The merged palette: the wallpaper's accents, with the surfaces decided instead of measured off it. On the night
     * side the ground is #000000, the card is the smallest step above it that still separates a card (#0D0E11), the
     * hairline is #22252C - visible on black, invisible against nothing - and the inks are the ones that read on
     * black. No shadow is asked to do work here, because a shadow on true black is not there.
     */
    static int[] monetMerge(Context ctx, boolean light) {
        int[] m = monet(ctx, light);
        // the hairline is #3A3E46 and not the #22252C the old AMOLED row used: on true black that measured 1.3:1, which
        // is a line you cannot see on his phone at night. This one measures 2.0:1 on black and still reads on the card,
        // so a card is separated by a border that is there rather than by a shadow that is not.
        if (!light) return new int[]{0xFF000000, 0xFF0D0E11, m[2], m[3], m[4], 0xFFF4F6FA, 0xFF8C93A0,
                0xFF3A3E46, 0xFFFFFFFF, 0xFF050506, 0xFF16181D, 0xFF52C79A, 0xFFE3B04B};
        // the day side is the wallpaper on white: the card is pure white, so the ground takes the smallest tint of the
        // wallpaper's own neutral, and the hairline is deepened until it is a line on white and not a suggestion
        return new int[]{m[0], 0xFFFFFFFF, m[2], m[3], m[4], m[5], m[6], blend(m[7], m[5], 0.14f), 0xFFFFFFFF,
                m[9], m[10], m[11], m[12]};
    }
    /** The theme actually drawn: system resolves to dark/light, monet keeps its own two variants. */
    static int resolve(Context ctx, int t) {
        t = norm(t);
        if (t == FOLLOW_SYSTEM) {
            // the phone's side of the plan's default family, AMOLED: the two legacy matte ids this used to answer with
            // are not offered by the picker any more, so a phone following the system drew a look nobody chose
            boolean night = (ctx.getResources().getConfiguration().uiMode
                    & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                    == android.content.res.Configuration.UI_MODE_NIGHT_YES;
            Family def = FAMILIES[Selection.AMOLED_FAMILY];
            return night ? def.night : def.day;
        }
        return t;
    }
    /**
     * One theme, resolved once. Everything a screen needs to draw is decided when the theme is applied, not while it
     * is drawing: this object is built there, handed to the screens through {@link #skin()}, and never changed after.
     * The static fields above are its first reader; they exist so a screen that has not been moved over yet still
     * draws the same colours, not a second copy of them.
     */
    // ---------- the neutrals a control keeps in every theme ----------
    /**
     * The greys of a control that is off, and the white a thumb carries. They are the same in all twenty themes by
     * design - an off switch is not the theme's accent, and a thumb is a thumb - so they are named here once instead
     * of being written as hexes in the control code, where a second copy could drift from this one.
     */
    static final int OFF_FILL_LIGHT = 0xFFE4E8EE, OFF_FILL_DARK = 0xFF1B2534;
    /** The two wells a control sits in on the true-black look: a field's ground, and the ground of a chip that is off. */
    static final int WELL_AMOLED = 0xFF171A21, WELL_AMOLED_OFF = 0xFF14161B;
    static final int TRACK_GREY_LIGHT = 0xFFC7CEDA, TRACK_GREY_DARK = 0xFF2B3748;
    static final int THUMB = 0xFFFFFFFF;
    static final int PANEL_LIGHT = 0xFFFFFFFF, PANEL_DARK = 0xFF141518, PANEL_DEEP_DARK = 0xFF101114;

    static final class Skin {
        final int theme, bg, card, cyan, mag, aur3, txt, muted, line, frost, deep, hdr, green, amber;
        final int amberTxt, greenTxt, accTxt, acc, accSoft, accInk, onAcc, s2, ink2;
        final int[] stCol;
        final Metrics m;
        final boolean light, amoled, rtl;
        /** The look this skin drew, after the guards in skinFor: its topology, its bar, its icon size and its border.
         *  A screen reads the look from here, so a guard that changes a look changes it everywhere at once. */
        final LayoutSpec spec;
        /** The border a control wears: the look's own number from its row, raised where a guard needs one. */
        final int cardBorderDp;
        /** The border a guard added on top of the look's own, and 0 when no guard fired. A card, a sheet and a chip
         *  read this one: his rule of 24 December was that nothing wears a border he did not ask for, so a look's own
         *  row is worn where a control already wore it, and a surface takes one only when a guard decides it must. */
        final int guardBorderDp;
        /** The two inks the widget draws with, decided here instead of inside its build: the quiet label on a card,
         *  and the app's name on the background. Both fall back to the plain ink when the colour does not read. */
        final int labelOnCard, titleOnBg;
        Skin(int theme, int[] x, Metrics m, boolean light, boolean amoled, boolean rtl,
             int amberTxt, int greenTxt, int acc, int accSoft, int accInk, int onAcc, int s2, int ink2, int[] stCol,
             LayoutSpec spec, int cardBorderDp, int guardBorderDp) {
            this.spec = spec; this.cardBorderDp = cardBorderDp; this.guardBorderDp = guardBorderDp;
            this.theme = theme;
            this.bg = x[0]; this.card = x[1]; this.cyan = x[2]; this.mag = x[3]; this.aur3 = x[4];
            this.txt = x[5]; this.muted = x[6]; this.line = x[7]; this.frost = x[8]; this.deep = x[9];
            this.hdr = x[10]; this.green = x[11]; this.amber = x[12];
            this.m = m; this.light = light; this.amoled = amoled; this.rtl = rtl;
            this.amberTxt = amberTxt; this.greenTxt = greenTxt; this.acc = acc; this.accSoft = accSoft;
            // a label drawn on an accent fill has to read on it: the merged night side's accent is a light blue, and
            // white on it measures 1.7:1, so the ink follows the accent instead of being fixed by the theme row
            // the ink on the accent has to read at the body-text floor, not the large-text one: 4.5, not 3.0
            this.onAcc = contrast(onAcc, acc) >= 4.5 ? onAcc : inkOnSolid(acc);
            this.accInk = accInk; this.s2 = s2; this.ink2 = ink2; this.stCol = stCol;
            this.accTxt = readable(acc, x[0], x[5], 4.5);
            this.labelOnCard = contrast(x[6], x[1]) >= 4.5 ? x[6] : x[5];
            this.titleOnBg = contrast(acc, x[0]) >= 4.5 ? acc : x[5];
        }
    }

    /**
     * The theme on the phone, resolved. Never null after the first apply. Volatile because the widget and the
     * reminder resolve a theme from a background thread while the activity draws with the one it applied (the
     * fifth review, item 9).
     */
    static volatile Skin SKIN;

    /** The layout on screen: PANEL until Selection carries the one he picked. */
    static volatile int LAYOUT = 0;
    /** The meter arrangement on screen, by the same rule. */
    static volatile LayoutSpec.MeterStyle METER = LayoutSpec.MeterStyle.RING;

    static Skin skin() { return SKIN; }

    /**
     * One theme's tokens, resolved from a context and a theme id and nothing else: no static field is read or
     * written here, so a process that has never drawn a screen - the widget - gets the same answer as the activity.
     * The activity's applyTheme mirrors this object into the fields the screens still read; the widget keeps its
     * own copy. One resolver, so there is no second set of rules to drift.
     */
    static Skin skinFor(Context ctx, int t) { return skinFor(ctx, t, LayoutSpec.at(LAYOUT)); }

    /** The same resolver for a layout that is not the one on screen: a theme's card shows its own shape. */
    static Skin skinFor(Context ctx, int t, LayoutSpec look) {
        Theme th = themeAt(t);
        int[] x = palette(ctx, t);
        // the app's own language decides the direction: the context can still carry the language the activity was
        // created with, which is how an English screen came out with Arabic layout
        boolean rtl = Loc.rtl;
        // ink only: a status colour drawn as a label is text, and amber on every light theme was 3.07:1 while
        // green was 3.94:1. The fills keep the colour the theme was drawn with.
        int amberTxt = readable(x[12], x[0], x[5], 4.5);
        int greenTxt = readable(x[11], x[0], x[5], 4.5);
        // the settings board's own tokens, derived from the theme so nothing is hardcoded per screen
        int acc = th.acc != 0 ? th.acc : x[2];
        int accSoft = th.acc != 0 ? th.accSoft : al(th.light ? 0x14 : 0x1C, acc);
        // the ink on the accent is held at the body-text floor of 4.5, as the sealed plan requires: a row whose own
        // ink does not reach it takes the derived one (this used to be left as the theme drew it).
        // a row with no ink of its own takes the ink of the accent it was handed: on a wallpaper accent a fixed ink
        // is a guess that fails on the first wallpaper with a pale or a deep tone
        int accInk = readable(th.accInk == 0 ? acc : th.accInk, x[0], x[5], 4.5);
        int s2 = blend(x[1], x[0], 0.55f);
        int ink2 = blend(x[5], x[6], 0.3f);
        int[] st = {x[11], x[12], th.light ? 0xFFC2403F : 0xFFD9605E, x[3],
                th.light ? 0xFF6B7280 : 0xFF9AA3B2};
        // the guard a high-contrast look needs to be one: no step of its ladder may fall under 12sp, whatever row the
        // palette came from. It is applied here, in the one place a skin is built, so no screen can draw a 9sp caption
        // in the look that exists to be read at a distance.
        Metrics m = th.m;
        // the look he picked, before the guards: a guard changes a look only where the combination it guards needs it
        LayoutSpec spec = look;
        // the border is the look's own unless a guard decides one is needed to keep a card readable
        int guardBorderDp = 0;
        int cardBorderDp = spec.borderDp;
        // the ink the lines are drawn with, which a guard may have to deepen before a line reads on this palette
        int line = x[7];
        if (t == THEME_HIGH_CONTRAST || t == THEME_HIGH_CONTRAST_NIGHT) {
            // the file's floors, on the look and on the skin's own Metrics, from the one set of numbers in LayoutSpec
            spec = spec.contrastSafe();
            cardBorderDp = spec.borderDp;
            guardBorderDp = spec.borderDp;
            if (m.micro < LayoutSpec.HC_MICRO || m.small < LayoutSpec.HC_SMALL)
                m = new Metrics(Math.max(LayoutSpec.HC_MICRO, m.micro), Math.max(LayoutSpec.HC_SMALL, m.small),
                        m.body, m.title, m.display, m.num,
                        m.lineMul, m.radius, m.radiusSmall, m.radiusPill, m.gutter, m.cardPad, m.cardPadY,
                        m.cardGap, m.sectionGap, m.rule, m.rules, m.bordered, m.flat);
            // a divider has to be a line in this look: the file asks for 3.0:1 on the ground and on the card, so a
            // palette whose hairline falls short has it deepened toward its own ink until it holds on both
            line = readable(line, x[0], x[5], 3.0);
            line = readable(line, x[1], x[5], 3.0);
        }
        // guard: stacked cards after dark. On the emerald and sandstone nights the card stood a hair above its ground and
        // a page of separate cards read as one flat page, so the card is lifted toward its own ink until it shows.
        if (spec.surface == LayoutSpec.SurfaceMode.STACKED_CARDS && !th.light && !th.amoled
                && contrast(x[0], x[1]) >= CARD_SEPARATION) {
            x = x.clone();
            int from = x[1];
            for (float f = 0.01f; contrast(x[0], x[1]) < CARD_LIFT && f <= 0.12f; f += 0.01f) x[1] = blend(from, x[5], f);
        }
        // guard: stacked cards that sit on their own ground. Where the card is the ground (or within a hair of it) the
        // cards would melt into the page, so the border does the separating work a shadow cannot do on a flat look.
        if (spec.surface == LayoutSpec.SurfaceMode.STACKED_CARDS && cardsNeedABorder(x[0], x[1])) {
            if (cardBorderDp < 1) cardBorderDp = 1;
            if (guardBorderDp < 1) guardBorderDp = 1;
            // and the border's own colour has to read: 2.0:1 is the number this file gives a line on true black, so a
            // hairline that falls short of it on either surface is deepened toward the ink until it holds on both
            line = readable(line, x[1], x[5], 2.0);
            line = readable(line, x[0], x[5], 2.0);
        }
        // guard: AMOLED. The ground is pinned to true black - the look exists to be black, not nearly black - the
        // divider has to read on it at 2.0:1 (the number the file gives, and what #3A3E46 measures on black), and a
        // one-panel look does not float its bar on nothing: a capsule on true black reads as a bubble over a void.
        // The aurora already stops on this look (AuroraView.start), so there is no second switch for the motion.
        if (th.amoled) {
            if (x[0] != 0xFF000000) { x = x.clone(); x[0] = 0xFF000000; }
            // on the ground, which is the surface the file names: #3A3E46 measures 1.956:1 on black, just under the
            // file's own 2.0, so the guard lifts it by the smallest step toward the ink that reaches it
            line = readable(line, 0xFF000000, x[5], 2.0);
            if (spec.surface == LayoutSpec.SurfaceMode.SINGLE_PANEL
                    && spec.nav == LayoutSpec.NavBarMode.FLOATING_FLAT)
                spec = spec.withNav(LayoutSpec.NavBarMode.TRANSPARENT_FLAT);
        }
        if (line != x[7]) { x = x.clone(); x[7] = line; }
        return new Skin(t, x, m, th.light, th.amoled, rtl, amberTxt, greenTxt, acc, accSoft, accInk,
                th.onAcc, s2, ink2, st, spec, cardBorderDp, guardBorderDp);
    }

    /**
     * The theme on the phone, applied: the skin is built once by skinFor and handed to everything that draws. Nothing
     * here decides a colour of its own - if a token looks wrong, it is wrong in skinFor and wrong for the widget too,
     * which is the point. The type steps and the status colours are still mirrored here for the screens that read
     * them by name.
     */
    static synchronized void applyTheme(Context ctx, int t) {
        t = resolve(ctx, t);
        Skin s = skinFor(ctx, t);
        SKIN = s;
        // the dimensions, the flags and the type steps are not colours: they stay named fields because screens and
        // helpers read them by name, and they are set here from the same resolved skin
        M = s.m;
        LIGHT = s.light;
        AMOLED = s.amoled;
        RTL = s.rtl;
        // The ladder comes from the layout, not from a literal and not from the family: one scale for the whole app
        // at any moment, so no screen can mix sizes, and the layout he picked is the thing that decides it. The
        // layout is PANEL until Selection carries his choice (92, work order of 26 December).
        LayoutSpec lay = s.spec;
        T_MICRO = lay.micro; T_SMALL = lay.small; T_BODY = lay.body; T_TITLE = lay.title; T_DISPLAY = lay.display;
        // the hero is the layout's largest step too: it was a literal 24, so step() cut every look whose display is
        // above it - 26 on stacked cards, 30 on the ruled sheet - down to 24 and the largest type was never drawn
        T_HERO = lay.display;
        T_NUM = lay.title;
        CUR = t;
        for (int i = 0; i < ST_COL.length; i++) ST_COL[i] = s.stCol[i];
    }
    /**
     * A look's whole palette without a Context: the one it would draw if it were on screen now. Liquid Glass answers
     * with its own two grounds instead of the wallpaper's, because its ground is decided and not measured, and the
     * picker's cards must show the look they stand for rather than a guess at the wallpaper.
     */
    static int[] paletteOf(int t) {
        Theme th = themeAt(t);
        if (glass(t)) return th.light ? GLASS_DAY : GLASS_NIGHT;
        if (th.dynamic) return th.light ? MONET_FALLBACK[1] : MONET_FALLBACK[0];
        return th.pal;
    }

    /**
     * The five colours a family's card in the picker draws with: its ground, the card it puts on that ground, its
     * accent, and the two inks. Read from the look itself, so a card cannot say one thing while the app draws another.
     */
    static int[] swatch(int t) {
        int[] x = paletteOf(t);
        return new int[]{x[0], x[1], x[2], x[5], x[6]};
    }

    /** Palette colours for the theme chooser swatches. */
    static int[] previewOf(int t) {
        Theme th = themeAt(t);
        int[] x = th.dynamic ? (th.light ? MONET_FALLBACK[1] : MONET_FALLBACK[0]) : th.pal;
        return new int[]{x[0], x[2], x[3], x[4]};
    }
    /**
     * The colour it was, moved toward the theme's ink in the smallest step that reads as text on this background.
     * A status colour used as a label is text, and amber on a light theme was 3.07:1. Mixing toward the theme's own
     * ink keeps the hue and the theme's character instead of swapping in a hand-tuned hex. Fills never use this.
     */
    static int readable(int c, int bg, int ink, double min) {
        if (contrast(c, bg) >= min) return c;
        int out = c;
        for (int i = 1; i <= 20; i++) {
            out = blend(c, ink, i / 20f);
            if (contrast(out, bg) >= min) return out;
        }
        return out;
    }

    static int blend(int a, int b, float t) {
        return Color.rgb(Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * t), Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * t), Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }
    /**
     * Material You palette built the way Material 3 builds its own: the phone's wallpaper tones, with a surface that is
     * the neutral tone 6 (dark) or 98 (light), a card one step above it, and the accent at tone 80 (dark) or 40 (light)
     * so text on it always reads. Android 12+ only; every read is guarded because some ROMs ship without system_* colours.
     */
    static int[] monet(Context ctx, boolean light) {
        int[] fb = MONET_FALLBACK[light ? 1 : 0];
        if (android.os.Build.VERSION.SDK_INT < 31) return fb;
        try {
            android.content.res.Resources r = ctx.getResources();
            int n10 = r.getColor(android.R.color.system_neutral1_10), n50 = r.getColor(android.R.color.system_neutral1_50), n100 = r.getColor(android.R.color.system_neutral1_100),
                n800 = r.getColor(android.R.color.system_neutral1_800), n900 = r.getColor(android.R.color.system_neutral1_900),
                v100 = r.getColor(android.R.color.system_neutral2_100), v300 = r.getColor(android.R.color.system_neutral2_300),
                v700 = r.getColor(android.R.color.system_neutral2_700), v800 = r.getColor(android.R.color.system_neutral2_800);
            int p, s2, t3;
            if (light) { p = r.getColor(android.R.color.system_accent1_600); s2 = r.getColor(android.R.color.system_accent2_500); t3 = r.getColor(android.R.color.system_accent3_600); }
            else { p = r.getColor(android.R.color.system_accent1_200); s2 = r.getColor(android.R.color.system_accent2_300); t3 = r.getColor(android.R.color.system_accent3_200); }
            int bg, card, txt, muted, line, hdr, deep;
            if (light) {
                bg = blend(n50, Color.WHITE, 0.55f); card = Color.WHITE; txt = blend(n900, Color.BLACK, 0.25f); muted = v700;
                line = v100; hdr = n100; deep = blend(n100, n50, 0.5f);
            } else {
                bg = blend(n900, Color.BLACK, 0.45f); card = blend(n900, n800, 0.3f); txt = n100; muted = v300;
                line = v800; hdr = blend(n800, n900, 0.35f); deep = blend(n900, Color.BLACK, 0.7f);
            }
            if (Color.alpha(p) == 0 || Color.alpha(bg) == 0) return fb;
            return new int[]{bg, card, p, t3, s2, txt, muted, line, 0xFFFFFFFF, deep, hdr,
                light ? 0xFF1C8A5C : 0xFF52C79A, light ? 0xFFB5740C : 0xFFE3B04B};
        } catch (Throwable e) {
            return fb;
        }
    }
    /** Hospital colors, toned down: no neon. */
    static int matte(int c) {
        float[] hsv = new float[3]; Color.colorToHSV(c, hsv);
        hsv[1] = Math.min(hsv[1], 0.5f); hsv[2] = LIGHT ? Math.min(hsv[2], 0.78f) : Math.min(hsv[2], 0.86f);
        return Color.HSVToColor(hsv);
    }
    /** Liquid-glass panel. The old fill/edge arguments are kept so existing callers still compile; edgeA is the accent. */
    android.graphics.drawable.Drawable glass(int fill, int radiusDp, int edgeA, int edgeB) {
        return Glass.surface(radiusDp, edgeA | 0xFF000000, ((fill >>> 24) >= 0xE0) ? 1f : 0.55f);
    }
    /** Neon palette colours are unreadable as text on the light theme: darken them there. */
    /**
     * A colour used as small text on a card: the colour itself when it reads at 4.5:1 there, otherwise the least
     * step toward the text colour that does, so the hue still says green or red but the words stay readable.
     */
    static int legible(int c) {
        for (int i = 0; i <= 10; i++) {
            int x = blend(c, skin().txt, i / 10f);
            if (contrast(x, skin().card) >= 4.5) return x;
        }
        return skin().txt;
    }
    static int txtOn(int c) { return LIGHT ? Color.rgb((int) (Color.red(c) * 0.55), (int) (Color.green(c) * 0.55), (int) (Color.blue(c) * 0.55)) : c; }
    static boolean lum(int c) { return (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) > 140; }
    void pressFx(final View v) { Glass.press(v); }
    /**
     * Outlines: his decision of 24 December, by voice note - «مش عايزها متحددة، بيبقى في كده حوالين الأزرار وحوالين
     * الحاجة عايز ألغيه»: no border around the buttons or around anything else, in every theme. It was one switch
     * because it was one fault, and the switch is gone: the looks table of 26 December then gave three of the twenty
     * looks a border of their own (Ink 1dp, AMOLED 1dp, high contrast 2dp), so the answer is no longer one flag for
     * the whole app. The border is now the look's own number in its row, raised only where a guard needs one, and
     * every surface reads it through {@link #cardBorderDp()}. The rule he gave is still the rule: no look draws a
     * border it did not ask for.
     */

    /** The softest corner anything takes: a card, a sheet, a field or a control is never sharper than this. */
    /** Every corner in the app is now the look's own: the two floors that used to raise a small request (14 and 20)
     *  are gone, because they made a chip the same shape in all six looks. A caller asks for the corner it wants. */

    // ---------- ui helpers ----------
    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }
    /**
     * A hairline, drawn only where the theme asks for outlines. Every surface that used to call setStroke itself now
     * comes through here, so one flag decides for the whole app (the beta4 work order, item 10). Where the ring was
     * the only thing separating a control from the page, the control takes the s2 fill instead: with no outline the
     * shape still has to read as a shape.
     */
    void edge(GradientDrawable g, int widthDp, int color) {
        int w = guardBorderDp();
        if (w > 0) g.setStroke(Math.max(1, dp(Math.max(widthDp, w))), color);
    }

    /**
     * The card border in dp, decided once by the guards in {@link #skinFor} and read by every surface that frames a
     * card, a sheet or a chip: 0 means this look draws no border. It replaces the old single switch, which could only
     * answer yes or no for the whole app; now the look's own row answers, and a guard raises it where a combination
     * needs a border to stay readable (the sealed plan's guards, work order 90).
     */
    static int cardBorderDp() {
        Skin s = SKIN;
        return s != null ? s.cardBorderDp : LayoutSpec.at(LAYOUT).borderDp;
    }

    /**
     * The border a guard added, in dp, and 0 when none fired: the number a card, a sheet and a chip wear. His rule of
     * 24 December is why this is separate from {@link #cardBorderDp()} - a look's own border is worn by its controls,
     *  which already wore it, and a surface only takes a border when a guard decides the combination needs one.
     */
    static int guardBorderDp() {
        Skin s = SKIN;
        return s != null ? s.guardBorderDp : 0;
    }

    /**
     * The separation a card needs from its ground before it reads as a card of its own. Below this the two surfaces
     * melt together and a border has to do the work (work order 90, section 4, second guard).
     *
     * The number is mine, and this is why it is 1.05: the smallest separation the twenty looks already ship is 1.063
     * (CLINICAL), so 1.05 leaves every look he has approved exactly as it is and catches the combination that is
     * truly flat - the high-contrast palettes are 1.000, where the card IS the ground, and a Material You wallpaper
     * can land the card on the ground the same way.
     */
    static final double CARD_SEPARATION = 1.05;
    /** What a card on a dark page of separate cards is lifted to, so the page reads as cards. */
    static final double CARD_LIFT = 1.22;

    /** Whether a card on this ground needs a border to be seen as a card. */
    static boolean cardsNeedABorder(int bg, int card) { return contrast(bg, card) < CARD_SEPARATION; }

    /**
     * A surface at the look's own corner that can never end in a half circle, whatever its height: the one shape a
     * chip, a badge, a row button and a track take now (his rule, 27 December).
     */
    android.graphics.drawable.Drawable softBox(int fill, int stroke) {
        int w = guardBorderDp();
        return new Glass.Soft(fill, stroke, stroke == 0 || w == 0 ? 0 : dp(w));
    }

    GradientDrawable box(int fill, int stroke, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill); g.setCornerRadius(dp(radiusDp));
        int w = guardBorderDp();
        if (stroke != 0 && w > 0) g.setStroke(Math.max(1, dp(w)), stroke);
        return g;
    }
    /**
     * The type ladder: five named steps, and the numbers behind them come from the active theme's row, because
     * each direction on the sheets has its own scale. Screens name a step and never a size, so a look that runs a
     * 26sp screen title and a 32sp display against a 10sp caption changes every screen by changing one row.
     */
    /**
     * One type scale for the whole app, six steps and two weights. Every screen draws from it; nothing is set at a
     * size that is not one of these, because a screen with its own sizes is the inconsistency he rejects.
     * The whole scale came down one step when he said the type was too big on the day screen.
     */
    static int T_HERO = 24, T_DISPLAY = 20, T_TITLE = 15, T_BODY = 12, T_SMALL = 11, T_MICRO = 10, T_NUM = 15;

    /**
     * A numeral or a single glyph inside a fixed shape. A TextView centres its line box, and the line box keeps room
     * under the baseline for descenders a digit never uses, plus the font's own padding: the ink ends up above the
     * middle of a circle. This centres the ink itself, measured from the paint, so it holds at any text scale.
     */
    static void centreInk(TextView v) {
        v.setIncludeFontPadding(false);
        v.setGravity(android.view.Gravity.CENTER);
        CharSequence cs = v.getText();
        if (cs == null || cs.length() == 0) return;
        android.graphics.Paint p = v.getPaint();
        android.graphics.Paint.FontMetricsInt fm = p.getFontMetricsInt();
        android.graphics.Rect r = new android.graphics.Rect();
        p.getTextBounds(cs.toString(), 0, cs.length(), r);
        float box = (fm.ascent + fm.descent) / 2f;
        float ink = (r.top + r.bottom) / 2f;
        v.setTranslationY(box - ink);
    }

    /**
     * Every size the app asks for lands on a step of the one scale: a caller asking for 14 or 19 gets the step at or
     * below it, never a size of its own. That is what keeps a screen from mixing sizes he did not choose, and it
     * means a literal size written years ago cannot drift away from the scale again.
     */
    static int step(int sp) {
        if (sp >= T_HERO) return T_HERO;
        if (sp >= T_DISPLAY) return T_DISPLAY;
        if (sp >= T_TITLE) return T_TITLE;
        if (sp >= T_BODY) return T_BODY;
        if (sp >= T_SMALL) return T_SMALL;
        return T_MICRO;
    }

    /**
     * Text at a size the ladder does not clamp: the tasbih's counter is 52sp on purpose, and step() would pull it down
     * to the display step. Used where the number itself is the interface, never for prose.
     */
    TextView tvRaw(String t, float sp, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(sp); v.setTextColor(color); v.setTypeface(Fonts.ui(bold));
        // the high-contrast look is read at a distance and its lines need air: every text it draws gets 2dp more
        if (CUR == THEME_HIGH_CONTRAST || CUR == THEME_HIGH_CONTRAST_NIGHT) v.setLineSpacing(dp(2), 1f);
        return v;
    }

    TextView tv(String t, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(step(size)); v.setTextColor(color);
        v.setTypeface(Fonts.ui(bold));
        if (CUR == THEME_HIGH_CONTRAST || CUR == THEME_HIGH_CONTRAST_NIGHT) v.setLineSpacing(dp(2), 1f);
        return v;
    }
    /** A hospital name, never truncated: it gives up a point of size before it gives up a letter. */
    TextView nameText(String t, float size, int color, boolean bold) {
        int step = step(Math.round(size));
        TextView v = tv(t, step, color, bold);
        v.setMaxLines(1);
        if (android.os.Build.VERSION.SDK_INT >= 26 && step > 9) {
            // the autosize range has to be a range: a step of 9, or one below the floor, throws on Android 8 and up,
            // and two looks run their micro step at 10, so a name at the small steps had no autosize at all
            v.setAutoSizeTextTypeUniformWithConfiguration(9, step, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            v.setTextSize(step);
        } else v.setTextSize(step * 0.85f);
        return v;
    }
    /**
     * A work type as a small tag beside a name: the accent's own soft tint behind the accent ink, so it reads as a
     * label and not as a second name. Its ink is pushed to the contrast the cards get, so it stays readable in the
     * light themes as well.
     */
    TextView tagView(String word) {
        TextView v = tv(word, 9, legible(skin().accInk), true);
        v.setPadding(dp(5), dp(1), dp(5), dp(2));
        GradientDrawable g = new GradientDrawable();
        g.setColor(skin().accSoft);
        // a tag is a pill like every other small surface, and the pill is the look's own: four dp here plus the old
        // floor meant every theme's tag was the same shape, which is what he asked to stop
        g.setCornerRadius(dp(M.radiusPill));
        v.setBackground(g);
        return v;
    }
    LinearLayout card(int stroke) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        // the argument was ignored: the week-limit card asked for an amber edge and got the theme's own. A card that
        // asks for a colour now gets it, and a card that asks for none keeps exactly what it had before.
        // a card keeps an edge only where a caller asked for one by colour, and only while outlines are on
        // the separation guard decides, not the look's bordered flag: CardSeparationGuard exists to stop two cards
        // merging into each other, and AMOLED, Emerald, Sandstone and Glass all turn that flag off, so on those four
        // a card had no edge at all and the guard was off on the themes that needed it most
        int edge = stroke != 0 ? stroke : (guardBorderDp() > 0 ? skin().line : 0);
        // the printed page has no cards: a section is ruled off from the one above it and stands on the page itself
        boolean printed = stroke == 0 && Face.now() == Face.INK;
        l.setBackground(printed ? new Face.Rule(skin().txt)
                : edge != 0 || M.flat ? box(skin().card, edge, M.radius) : Glass.surface(M.radius, skin().cyan, 0.55f));
        int side = printed ? 2 : M.cardPad;
        l.setPadding(dp(side), dp(M.cardPadY), dp(side), dp(M.cardPadY));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(M.cardGap);
        l.setLayoutParams(p);
        return l;
    }
    /** A section label the way the sheets set one: small, spaced out, and upper case where the script has case. */
    TextView label(String t) {
        TextView v = tv(M.flat && Loc.en ? t.toUpperCase(java.util.Locale.US) : t, T_MICRO, skin().muted, true);
        // tracking on Arabic pulls the joined letters apart for no gain: it is set for the Latin script only
        if (M.flat && Loc.en) v.setLetterSpacing(0.09f);
        return v;
    }
    /** A drawn rule at the theme's own weight: the sheets use a line where 4.4.4 used a shadow. */
    View rule() {
        View v = new View(this);
        v.setBackgroundColor(skin().line);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, dp(M.rule))));
        return v;
    }
    /** A pale tint of a colour with its own hairline, the way the sheets draw a day cell: the colour marks the
     *  cell, it does not flood it. A dashed hairline is what the sheet uses for today. */
    /**
     * The today mark: the theme's accent as a dashed hairline over the day's own tint, with a hairline of the card
     * colour between them when the accent sits too close to the day's colour to read as a border.
     */
    android.graphics.drawable.Drawable todayCell(int tint, int radiusDp) {
        int ring = skin().cyan;
        boolean gap = contrast(ring, blend(skin().card, tint, 0.12f)) < 3.0;
        // a capped box, not a fixed radius: at the largest font the cell is taller than it is wide and a fixed corner
        // turned its circle into a vertical pill (his frame, 27 December)
        GradientDrawable fill = new Glass.Capped(0.3f);
        fill.setColor(al(0x1E, tint));
        fill.setCornerRadius(dp(radiusDp));
        GradientDrawable line = new Glass.Capped(0.3f);
        line.setColor(0);
        line.setCornerRadius(dp(radiusDp));
        line.setStroke(Math.max(1, dp(M.rule)), al(0xCC, ring), dp(4), dp(3));
        if (!gap) return new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{fill, line});
        GradientDrawable sep = new GradientDrawable();
        sep.setColor(0);
        sep.setCornerRadius(dp(radiusDp));
        sep.setStroke(Math.max(1, dp(M.rule)), skin().card);
        android.graphics.drawable.LayerDrawable l =
            new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{fill, sep, line});
        l.setLayerInset(1, dp(1), dp(1), dp(1), dp(1));
        return l;
    }
    /**
     * A translucent surface: the glass edge on a direction drawn with one, the theme's own rule on a bordered
     * direction. Calm Glass keeps its glass; a theme whose premise is rules gets a rule.
     */
    GradientDrawable tinted(int colour, int radiusDp, boolean dashed) {
        GradientDrawable g = new Glass.Capped(0.3f);   // the corner follows the box, so a tall cell is not a pill
        g.setColor(al(0x1E, colour));
        g.setCornerRadius(dp(radiusDp));
        if (dashed) g.setStroke(Math.max(1, dp(M.rule)), al(0xCC, colour), dp(4), dp(3));
        else g.setStroke(Math.max(1, dp(M.rule)), al(0x59, colour));
        return g;
    }
    static double relLum(int c) {
        double[] v = new double[3];
        int[] ch = {Color.red(c), Color.green(c), Color.blue(c)};
        for (int i = 0; i < 3; i++) {
            double x = ch[i] / 255.0;
            v[i] = x <= 0.03928 ? x / 12.92 : Math.pow((x + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }
    /** The ink that reads on a solid fill: dark on a light accent, light on a dark one. */
    static int inkOnSolid(int fill) {
        return contrast(0xFF000000, fill) >= contrast(0xFFFFFFFF, fill) ? 0xFF000000 : 0xFFFFFFFF;
    }
    /**
     * The accent used as a fill. A direction's night side lifts its accent until it can be read as text, and a fill
     * of that lifted value goes pale with dark ink on it, which is a second look rather than the same one after dark.
     * A fill keeps the hue at the value white ink needs, so both sides of a direction fill with the same colour, and
     * the lifted value stays for the thin jobs: text, a hairline, a bar, an outline.
     */
    static int solid(int c) {
        if (LIGHT || CUR < THEME_CALM_GLASS) return c;
        Theme th = THEME_TABLE[norm(CUR)];
        if (th.fill != 0 && (c == th.pal[2] || c == th.acc)) return th.fill;
        int r = Color.red(c), g = Color.green(c), b = Color.blue(c);
        for (float f = 0.92f; f > 0.1f; f -= 0.03f) {
            int t = Color.rgb((int) (r * f), (int) (g * f), (int) (b * f));
            if (contrast(t, 0xFFFFFFFF) >= 6.0) return t;
        }
        return c;
    }

    /** {@link #solid} for a theme that is not the one on screen. */
    static int solidFor(Skin k, int c) {
        if (k.light || k.theme < THEME_CALM_GLASS) return c;
        Theme th = THEME_TABLE[norm(k.theme)];
        return th.fill != 0 ? th.fill : c;
    }

    static double contrast(int a, int b) {
        double la = relLum(a), lb = relLum(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }
    /** A label written on a tint of its own colour. The colour keeps the label when it holds on that tint; when it
     *  does not, the ink that reads on it takes over, so a label never sits at the ground's own value. */
    int readableOn(int colour) {
        int fill = blend(skin().card, colour, 0.12f);
        if (contrast(colour, fill) >= 3.0) return colour;
        return contrast(skin().txt, fill) >= contrast(skin().muted, fill) ? skin().txt : skin().muted;
    }
    /** A radius a glass surface would use: a direction whose own corner radius is 0 draws it square instead. */
    /** A flat direction drawn at a hairline radius reads as square: its cells, chips and bars follow the corner. */
    /** No theme is drawn square any more: the floor is the same in all of them. */
    static boolean squared() { return false; }

    /** A chip: a pill at the theme's own radius, filled flat on the sheet themes and glassy on the old six. */
    TextView chip(String t, int fill, int ink, boolean bold) {
        TextView v = tv(t, T_MICRO, ink, bold);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(11), dp(6), dp(11), dp(6));
        v.setMaxLines(1);
        v.setBackground(Ctrl.on() ? Ctrl.pillBg(fill, true) : M.flat ? box(fill, 0, M.radiusPill) : Glass.accent(12, fill));
        return v;
    }
    static String ar(int n) { return Loc.num(n); }

    /**
     * The word for days after a count, in the language's own plural form. The Arabic forms live in the strings files
     * with the rest of the Arabic, not spelled out in Java: one, two, three to ten, then the singular again.
     */
    static String dayWord(int n) {
        return " " + Loc.plural(n, R.string.day_1, R.string.day_2, R.string.day_few, R.string.day_many);
    }
    /** Between the two ends of a date range: the arrow points the way the language reads. */
    static String arrow() { return RTL ? " ← " : " → "; }
    static String hrs(double h) {
        double r = Math.round(h * 10) / 10.0;
        if (r == Math.floor(r)) return ar((int) r);
        return ar((int) Math.floor(r)) + (Loc.en ? "." : Loc.s(R.string.s285)) + ar((int) Math.round((r - Math.floor(r)) * 10));
    }
    /** Thin progress bar: planned hours as a dim glass fill behind, done hours as a glowing gradient in front. */
    static class FrameLayoutLike extends View {
        double done, planned; int tg; float prog = 1f;
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        FrameLayoutLike(Context c, double d, double pl, int t) { super(c); done = d; planned = pl; tg = t; }
        @Override protected void onDraw(android.graphics.Canvas cv) {
            float w = getWidth(), h = getHeight(), r = h / 2;
            // the bar fills from the side the language starts on: right in Arabic, left in English
            p.setShader(null);
            p.setColor(al(LIGHT ? 0x16 : 0x22, LIGHT ? 0x000000 : 0xFFFFFF));
            cv.drawRoundRect(0, 0, w, h, r, r, p);
            float t = Math.max(1, tg);
            float pw = (float) Math.min(1.0, planned / t) * w;
            float dw = (float) Math.min(1.0, done / t) * w;
            if (pw > 0) { p.setColor(al(0x77, skin().cyan)); if (RTL) cv.drawRoundRect(w - Math.max(pw, h), 0, w, h, r, r, p); else cv.drawRoundRect(0, 0, Math.max(pw, h), h, r, r, p); }
            if (dw > 0) {
                float x0 = RTL ? w - Math.max(dw, h) : 0, x1 = RTL ? w : Math.max(dw, h);
                p.setShader(new android.graphics.LinearGradient(RTL ? x1 : x0, 0, RTL ? x0 : x1, 0, new int[]{Glass.mixWhite(skin().green, 0.3f), skin().green, skin().cyan}, null, android.graphics.Shader.TileMode.CLAMP));
                cv.drawRoundRect(x0, 0, x1, h, r, r, p);
                p.setShader(null);
            }
        }
    }
    TextView cellText(String t, int size, int color, boolean bold) {
        TextView v = tv(t, size, color, bold);
        v.setGravity(Gravity.CENTER); v.setMaxLines(1);
        return v;
    }
    // ---------- dialogs ----------
    java.util.HashMap<String, View> cellViews = new java.util.HashMap<>();
    /** Real background blur behind a dialog window (Android 12+); other versions just get the dim. */
    void blurFx(final android.app.Dialog d, final boolean in) {
        if (android.os.Build.VERSION.SDK_INT < 31 || d.getWindow() == null) return;
        try {
            final Window w = d.getWindow();
            final WindowManager.LayoutParams lp = w.getAttributes();
            lp.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
            w.setDimAmount(LIGHT ? 0.16f : 0.3f);
            if (!MotionFx.on(this)) { if (in) { lp.setBlurBehindRadius(dp(26)); w.setAttributes(lp); } return; }
            final android.animation.ValueAnimator va = android.animation.ValueAnimator.ofInt(in ? 0 : dp(26), in ? dp(26) : 0);
            va.setDuration(MotionFx.SHEET);
            va.addUpdateListener(x -> { try { lp.setBlurBehindRadius((Integer) x.getAnimatedValue()); w.setAttributes(lp); } catch (Throwable ignored) {} });
            va.start();
        } catch (Throwable ignored) {}
    }
    class ZoomDialog extends AlertDialog {
        View content; String ck; boolean closing;
        ZoomDialog(Context c, int t) { super(c, t); }
        /** On its way out it takes no touch: a second tap ran the button again, and undo then put back the wrong day. */
        @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) { return closing || super.dispatchTouchEvent(e); }
        float[] offset() {
            View src = cellViews.get(ck);
            if (src == null || !src.isAttachedToWindow() || content == null) return new float[]{0, 0, 0.15f};
            int[] a = new int[2], b = new int[2];
            src.getLocationOnScreen(a); content.getLocationOnScreen(b);
            float sx = (a[0] + src.getWidth() / 2f) - (b[0] + content.getWidth() / 2f);
            float sy = (a[1] + src.getHeight() / 2f) - (b[1] + content.getHeight() / 2f);
            float sc = Math.max(0.08f, Math.min(0.3f, src.getWidth() * 1f / Math.max(1, content.getWidth())));
            return new float[]{sx, sy, sc};
        }
        @Override public void dismiss() {
            if (closing || content == null || !isShowing()) { try { super.dismiss(); } catch (Exception e) {} return; }
            // with motion off there is no zoom to watch: it closes at once, which is the rule in high contrast, in
            // power save and under reduced motion
            if (!MotionFx.on(UiKit.this)) { closing = true; try { super.dismiss(); } catch (Exception e) {} return; }
            closing = true;
            blurFx(this, false);
            float[] o = offset();
            content.animate().cancel();
            content.animate().alpha(0f).scaleX(o[2]).scaleY(o[2]).translationX(o[0]).translationY(o[1]).setDuration(240)
                .setInterpolator(new android.view.animation.AccelerateInterpolator(1.4f))
                .withEndAction(() -> { try { super.dismiss(); } catch (Exception e) {} }).start();
        }
    }
    AlertDialog styledZoom(View content, String key) {
        ScrollView dsv = new ScrollView(this);
        dsv.addView(content, new ViewGroup.LayoutParams(-1, -2));
        final ZoomDialog dlg = new ZoomDialog(this, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar);
        dlg.setView(dsv);
        dlg.content = dsv; dlg.ck = key;
        dlg.create();
        Dlg.track(dlg);
        dlg.getWindow().setBackgroundDrawable(new ColorDrawable(0x00000000));
        final View dv = dsv;
        dv.setAlpha(0f);
        dlg.setOnShowListener(x -> { blurFx(dlg, true); dv.post(() -> {
            float[] o = dlg.offset();
            dv.setScaleX(o[2]); dv.setScaleY(o[2]); dv.setTranslationX(o[0]); dv.setTranslationY(o[1]); dv.setAlpha(0f);
            if (!MotionFx.on(UiKit.this)) { dv.setAlpha(1f); dv.setScaleX(1f); dv.setScaleY(1f); dv.setTranslationX(0); dv.setTranslationY(0); return; }
            dv.animate().alpha(1f).scaleX(1f).scaleY(1f).translationX(0).translationY(0).setDuration(MotionFx.SHEET)
                .setInterpolator(MotionFx.EASE_OUT).start();
        }); });
        return dlg;
    }
    /** Bottom sheet: floats above the bottom edge, springs up, blurs what is behind it. */
    class SheetDialog extends AlertDialog {
        View content; boolean closing;
        SheetDialog(Context c, int t) { super(c, t); }
        /** On its way out it takes no touch: a second tap ran the button again, and undo then put back the wrong day. */
        @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) { return closing || super.dispatchTouchEvent(e); }
        /** Dismiss at once, no exit animation: used for progress overlays, which must never be left on screen. */
        void closeNow() { closing = true; try { super.dismiss(); } catch (Exception ignored) {} }
        @Override public void dismiss() {
            if (closing || content == null || !isShowing()) { try { super.dismiss(); } catch (Exception e) {} return; }
            // the same rule as the zoom: no slide where motion is off
            if (!MotionFx.on(UiKit.this)) { closing = true; try { super.dismiss(); } catch (Exception e) {} return; }
            closing = true;
            blurFx(this, false);
            content.animate().cancel();
            content.animate().translationY(content.getHeight() * 0.5f + dp(80)).alpha(0f).setDuration(260)
                .setInterpolator(new android.view.animation.AccelerateInterpolator(1.5f))
                .withEndAction(() -> { try { super.dismiss(); } catch (Exception e) {} }).start();
        }
    }
    /**
     * A whole screen of its own: the window takes the display, no dim, no rounded card and no wrapper scroll.
     *
     * The readers were shown through {@link #styled}, which puts the content inside a ScrollView for the sheet's
     * spring. A page of the Quran and a chapter of adhkar scroll in their own lists, so that wrapper gave them a
     * second scroll to fight (the fifth review, item 8).
     */
    AlertDialog fullScreen(View content) {
        // a non-floating window, not a dialog card: a floating window measures its card around the content, so the
        // MATCH_PARENT below resolved to the content's own height and the reader came out as a card ending 43% of
        // the way down the glass with empty window under it (his screenshot, 201677). This theme's window takes the
        // display, which is the whole point of this method
        final SheetDialog dlg = new SheetDialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        dlg.setView(content, 0, 0, 0, 0);
        content.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        dlg.content = content;
        dlg.create();
        Dlg.track(dlg);
        Window w = dlg.getWindow();
        // the theme's own ground, not a fixed black: a reader closed on a light theme flashed black for a frame
        w.setBackgroundDrawable(new ColorDrawable(skin().bg));
        w.setGravity(Gravity.TOP);
        w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        w.setDimAmount(0f);
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams lp = w.getAttributes();
        // the same IME flags the sheets clear: a page has no field, but the theme would keep the window from
        // resizing when the keyboard is up elsewhere and the layout is settled by then
        lp.flags &= ~(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
        // no dim here: styled() is also the window the paged Quran and the readers open in, and those must show the
        // page behind them untouched (QuranPagedTest). A sheet that wants the page dimmed asks for it itself.
        lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED;
        w.setAttributes(lp);
        // the page fills the glass, so its first line and its last row sit under the status bar and the gesture bar
        // on Android 15 and 16: the window's own insets are applied to the content instead (item 7)
        final View page = content;
        // the page's own padding is kept and the bars are added to it: the reader sets its padding, and this must not
        // be a second set of numbers that only one screen agrees with
        final int padL = page.getPaddingLeft(), padT = page.getPaddingTop();
        final int padR = page.getPaddingRight(), padB = page.getPaddingBottom();
        page.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets in = insets.getInsets(
                        android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
                top = in.top; bottom = in.bottom;
            } else {
                top = insets.getSystemWindowInsetTop(); bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(padL, padT + top, padR, padB + bottom);
            return insets;
        });
        page.requestApplyInsets();
        return dlg;
    }

    /**
     * A confirmation's window: the same skin surface, radius and type as the sheets, centred instead of docked, so a
     * confirm follows the light and dark themes like everything else the app draws.
     */
    AlertDialog centred(View content) {
        // a non-floating window, not a dialog card: a floating window measures its card around the content, so the
        // MATCH_PARENT below resolved to the content's own height and the reader came out as a card ending 43% of
        // the way down the glass with empty window under it (his screenshot, 201677). This theme's window takes the
        // display, which is the whole point of this method
        final SheetDialog dlg = new SheetDialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        dlg.setView(content);
        dlg.content = content;
        dlg.create();
        Dlg.track(dlg);
        Window w = dlg.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0x00000000));
        w.setGravity(Gravity.CENTER);
        // a decision darkens what is behind it: without this the box reads as a card lying on the page
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.setDimAmount(0.55f);
        w.setLayout(dialogWidth(0.92f), -2);
        return dlg;
    }

    AlertDialog styled(View content) {
        ScrollView dsv = new ScrollView(this);
        dsv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        dsv.addView(content, new ViewGroup.LayoutParams(-1, -2));
        // a non-floating window, not a dialog card: a floating window measures its card around the content, so the
        // MATCH_PARENT below resolved to the content's own height and the reader came out as a card ending 43% of
        // the way down the glass with empty window under it (his screenshot, 201677). This theme's window takes the
        // display, which is the whole point of this method
        final SheetDialog dlg = new SheetDialog(this, android.R.style.Theme_DeviceDefault_NoActionBar);
        dlg.setView(dsv);
        dlg.content = dsv;
        dlg.create();
        Dlg.track(dlg);        // the lock closes what it knows about, and a sheet is a window of its own
        Window w = dlg.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0x00000000));
        w.setGravity(Gravity.BOTTOM);
        w.setLayout(dialogWidth(0.94f), -2);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.y = dp(14);
        // The dialog theme the sheet is built on asks the IME to stay hidden and marks the window ALT_FOCUSABLE_IM,
        // so a field took focus and drew a cursor while the keyboard could never attach. Five sheets cleared the
        // flags one by one after showing; the Add-hospital sheet never did, and a first-run user could not type his
        // hospital's name at all. Cleared here, for every sheet, before the window is shown rather than after, and
        // the IME state left to the system instead of always-hidden.
        lp.flags &= ~(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
        lp.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED;
        w.setAttributes(lp);
        final View dv = dsv;
        // the keyboard's own inset, not the resize flag: from targetSdk 35 the system ignores SOFT_INPUT_ADJUST_RESIZE
        // for a window that does not consume WindowInsets.Type.ime(), so a field could sit under the keyboard with the
        // sheet never moving (his videos of build 83)
        dsv.setOnApplyWindowInsetsListener((v2, ins) -> {
            int bottom;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                bottom = Math.max(ins.getInsets(android.view.WindowInsets.Type.ime()).bottom,
                        ins.getInsets(android.view.WindowInsets.Type.systemBars()).bottom);
            } else {
                bottom = ins.getSystemWindowInsetBottom();
            }
            if (v2.getPaddingBottom() != bottom)
                v2.setPadding(v2.getPaddingLeft(), v2.getPaddingTop(), v2.getPaddingRight(), bottom);
            return ins;
        });
        dlg.setOnShowListener(x -> {
            blurFx(dlg, true);
            // the sheet he opens most often took two thirds of a second to settle, and moved on a phone told not to
            MotionFx.sheetIn(dv);
        });
        return dlg;
    }
    /**
     * How wide a dialog or sheet is: a share of the glass on a phone, and on a tablet the same readable column the
     * screen itself uses (840 dp), instead of a sheet stretched across the whole display with a line of type a
     * foot long. Every dialog width in the app comes through here.
     */
    int dialogWidth(float share) {
        return Math.min((int) (getResources().getDisplayMetrics().widthPixels * share), dp(840));
    }

    LinearLayout dialogBox() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(sheet(32));
        l.setPadding(dp(18), dp(16), dp(18), dp(16));
        return l;
    }
    /**
     * A tick box drawn rather than typed. The empty box and the ticked one are font glyphs, and the font draws them at
     * different sizes and weights: on this build the empty one measured 31x41 and the ticked one a different square, so
     * a row changed shape as he ticked it, and the empty one started in the accent while a box ticked twice came back
     * muted. One square, the look's own corner, two states.
     */
    class TickBox extends View {
        boolean on;
        TickBox() { super(UiKit.this); }
        @Override protected void onMeasure(int w, int h) {
            int s = dp(21);
            setMeasuredDimension(s, s);
        }
        // one paint and one path for the life of the view: onDraw runs on every frame of a scroll, and a tick box per
        // row was allocating both each time
        final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path tickPath = new Path();
        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight());
            float in = Math.max((float) dp(2), s * 0.07f);
            float rad = Math.min((float) dp(Ctrl.on() ? Ctrl.CORNER : 6), (s - 2 * in) / 2f);
            Paint p = tickPaint;
            p.reset();
            p.setAntiAlias(true);
            if (on) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(skin().mag);
                c.drawRoundRect(in, in, s - in, s - in, rad, rad, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max((float) dp(2), s * 0.11f));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeJoin(Paint.Join.ROUND);
                p.setColor(btnInk(skin().mag));
                Path t = tickPath;
                t.reset();
                t.moveTo(s * 0.28f, s * 0.52f);
                t.lineTo(s * 0.44f, s * 0.68f);
                t.lineTo(s * 0.73f, s * 0.35f);
                c.drawPath(t, p);
            } else {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max((float) dp(1), s * 0.075f));
                p.setColor(skin().muted);
                c.drawRoundRect(in, in, s - in, s - in, rad, rad, p);
            }
        }
    }
    /** Fully opaque, matte sheet background: nothing behind it shows through. */
    android.graphics.drawable.Drawable sheet(int radiusDp) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(skin().card);
        g.setCornerRadius(dp(radiusDp));
        int w = guardBorderDp();
        if (w > 0) g.setStroke(Math.max(1, dp(w)), skin().line);
        return g;
    }

    TextView pill(String t, int color, boolean on) {
        TextView v = tv(t, Ctrl.on() ? Ctrl.pillText() : 14, Color.WHITE, true);
        v.setGravity(Gravity.CENTER);
        if (Ctrl.on()) v.setPadding(dp(Ctrl.pillPadH()), dp(Ctrl.pillPadV()), dp(Ctrl.pillPadH()), dp(Ctrl.pillPadV()));
        else v.setPadding(dp(10), dp(10), dp(10), dp(10));
        v.setMinimumHeight(dp(Ctrl.on() ? Ctrl.pillHeight() : 48));   // a finger needs 48: 44 was under the platform minimum
        setPillOn(v, color, on);
        pressFx(v);
        return v;
    }
    /** Primary action button background: glossy solid colour. */
    android.graphics.drawable.Drawable btn(int color) { return Ctrl.on() ? Ctrl.primary(color) : Glass.accent(16, solid(color)); }
    /** The ink for a label written on btn(color): measured on the fill btn() draws, which solid() may have darkened. */
    int btnInk(int color) { return Ctrl.on() ? Ctrl.primaryInk(color) : inkOnSolid(solid(color)); }
    /**
     * The fill under a white label: darkened until white ink holds 4.5:1 on the lightest stop of the gradient btn()
     * paints. A filled button's label is white in this app, so a fill that cannot carry white is taken down until it
     * can, rather than the ink flipping to black and the row reading as two designs.
     */
    /** Selected pills are solid glossy colour, unselected ones are clear glass with coloured text. */
    void setPillOn(TextView v, int color, boolean on) {
        if (Ctrl.on()) { v.setBackground(Ctrl.pillBg(color, on)); v.setTextColor(Ctrl.pillInk(color, on)); return; }
        int fill = solid(color);
        v.setBackground(on ? Glass.accent(16, fill) : chipOff());
        v.setTextColor(on ? inkOnSolid(fill) : txtOn(color));
    }
    /** Off-state chip and switch track: a plain matte grey that stays visible on the light theme too. */
    android.graphics.drawable.Drawable chipOff() {
        if (Ctrl.on()) return Ctrl.pillBg(skin().acc, false);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(LIGHT ? 0xFFE4E8EE : 0xFF1B2534);
        g.setCornerRadius(dp(16));
        int w = guardBorderDp();
        if (w > 0) g.setStroke(Math.max(1, dp(w)), skin().line);
        return g;
    }

    /** The track of a switch in its off state. */
    android.graphics.drawable.Drawable trackOff() {
        if (Ctrl.on()) return Ctrl.trackBg(skin().green, false);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(LIGHT ? 0xFFC7CEDA : 0xFF2B3748);
        g.setCornerRadius(dp(11));
        return g;
    }

    LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(dp(3), dp(3), dp(3), dp(3));
        return p;
    }
    // ---------- export ----------
    static String en(int n) { return String.valueOf(n); }
    int mix(int c, float t) { return Color.rgb((int) (Color.red(c) * (1 - t) + 255 * t), (int) (Color.green(c) * (1 - t) + 255 * t), (int) (Color.blue(c) * (1 - t) + 255 * t)); }
    int deep(int c) { return Color.rgb((int) (Color.red(c) * 0.72), (int) (Color.green(c) * 0.72), (int) (Color.blue(c) * 0.72)); }
    void fitText(android.graphics.Canvas cv, android.graphics.Paint p, String t, float cx, float cy, float maxW, float size) {
        p.setTextSize(size);
        while (p.measureText(t) > maxW && size > 4) { size -= 0.5f; p.setTextSize(size); }
        cv.drawText(t, cx, cy + size * 0.35f, p);
    }
    EditText field(String val, boolean num) {
        EditText e = new EditText(this);
        e.setText(val); e.setTextColor(skin().txt); e.setTextSize(T_BODY);
        e.setTypeface(Fonts.ui(false));
        e.setMaxLines(1);
        // a field is a well, not a line of text: with the outline gone a faint fill and a hairline read as nothing at
        // all, and «ساعة» beside «دقيقة» in the custom alert looked like two words in a sentence (his voice note of
        // 24 December). The fill is deeper where the outline is off, so the box is still a box
        // on a dark card a black wash is invisible: the well has to be a tint of the opposite, or the field reads as
        // a label sitting on the page (his screen recording of the first run, 24 December)
        e.setBackground(Ctrl.on() ? Ctrl.fieldBg()
                : guardBorderDp() > 0 ? box(al(LIGHT ? 0x12 : 0x40, 0x000000), al(0x33, skin().frost), 14)
                : box(al(LIGHT ? 0x1F : 0x2A, LIGHT ? 0x000000 : 0xFFFFFF), 0, 14));
        e.setHintTextColor(skin().muted);
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        // a target can be a half shift (8.5), and TargetCount.parse already reads the Arabic decimal mark, a point
        // and a comma: the field refused every one of them because the decimal flag was never set
        if (num) {
            // an integer field: no decimal key on the keyboard and no decimal mark past the filter, so a day or an
            // hour cannot be typed as 8.5 and then refused. A field that takes a fraction says so (fieldFrac).
            e.setInputType(InputType.TYPE_CLASS_NUMBER);
            e.setFilters(new android.text.InputFilter[]{numberOnly(e, false)});
            // a numeric field lays its text out on a one-million-pixel line so it can scroll, and in an Arabic build
            // the start gravity then measures that line against the view and puts the value a million pixels to the
            // left: the field showed its box and nothing else. Numbers are short, so the line is the field's own width
            e.setHorizontallyScrolling(false);
        }
        // the keyboard comes up on the tap, not on a second one. A click listener, not a focus listener: several
        // screens set their own focus listener to validate the value, and this must not replace it
        e.setOnClickListener(v -> showIme(v));
        return e;
    }
    /** A numeric field that takes a fraction, like a target in shifts: 8.5 is a real half shift. */
    EditText fieldFrac(String val) {
        EditText e = field(val, true);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setFilters(new android.text.InputFilter[]{numberOnly(e, true)});
        // the tag is what the sweep reads: a field that parses a fraction must offer the decimal key
        e.setTag("fraction");
        return e;
    }

    /**
     * A numeric field that refuses letters however they arrive. The input type alone only shapes the keyboard: a
     * paste, a dictation or a hardware keyboard walks straight past it and the field ends up holding words. The
     * offending characters are dropped, the value already typed stays, and the field says why.
     */
    android.text.InputFilter numberOnly(final EditText e) { return numberOnly(e, true); }

    android.text.InputFilter numberOnly(final EditText e, final boolean fraction) {
        // the last value the field really held: a replacement that leaves no digit at all puts it back, so typing a
        // word over 17 cannot empty the field and let Save write "no target" over his 17
        final String[] last = { e.getText() == null ? "" : e.getText().toString() };
        return (source, start, end, dest, dstart, dend) -> {
            StringBuilder keep = new StringBuilder();
            boolean refused = false;
            for (int i = start; i < end; i++) {
                char ch = source.charAt(i);
                // the digits in what he pasted stay: "12abc" leaves 12, it does not empty the field
                boolean mark = fraction && (ch == '.' || ch == ',' || '\u066B' == ch || '\u066C' == ch);
                if (Character.isDigit(ch) || mark) keep.append(ch);
                else refused = true;
            }
            // TextView.setText hands the filter an empty destination - the whole value is being replaced - while a
            // finger or a paste arrives as an insertion into the text that is there. The two need different answers:
            // a refused replacement puts the old value back, a refused insertion inserts nothing at all. Recording
            // only the characters that came in made the second case put the last digit back in instead
            // (Gemini on 03c92bb, 26 December).
            boolean whole = dest.length() == 0;
            String after = whole ? keep.toString()
                    : dest.subSequence(0, dstart) + keep.toString() + dest.subSequence(dend, dest.length());
            if (!refused) {
                last[0] = after;
                return null;
            }
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> refuse(e, Loc.s(R.string.num_only)));
            if (keep.length() == 0) return whole && last[0].length() > 0 ? last[0] : "";
            last[0] = after;
            return keep.toString();
        };
    }

    /**
     * Refuses a value: marks the field with the reason, brings the keyboard back to it, and tells the caller not to
     * save. Every save path uses this so a wrong entry is never written silently.
     */
    boolean refuse(EditText e, String why) {
        if (e == null) return false;
        // the phone says no and the field says where: one answer, from one place, for every save path that refuses
        MotionFx.refuse(e);
        e.setError(why);
        e.requestFocus();
        showIme(e);
        return false;
    }
    /** Ask the IME for a field, after the window has had its say. Harmless where the keyboard is already up. */
    void showIme(final View v) {
        v.post(() -> {
            try {
                android.view.inputmethod.InputMethodManager imm =
                        (android.view.inputmethod.InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) imm.showSoftInput(v, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
            } catch (Throwable ignored) {}
        });
    }
    /** A small caption above a field on a full page: the words the sheets used to carry in their own layout. */
    TextView label(int res) {
        TextView t = tv(Loc.s(res), T_MICRO, skin().muted, true);
        t.setPadding(0, dp(8), 0, 0);
        return t;
    }
    LinearLayout.LayoutParams gap() { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(4); p.bottomMargin = dp(8); return p; }
    /**
     * The app's one switch: a rounded track with a white knob on it, the same control on every screen that has one.
     *
     * Off puts the knob at the edge the row's reading starts from and on puts it at the far edge. That is one
     * expression in both languages: START and END follow the row's direction, so Arabic mirrors it with no second
     * rule written anywhere. The track fills with the theme's own accent when it is on and the quiet grey when it is
     * off, the knob stays white in both states, and there is no tick.
     */
    View switchControl(final boolean[] st, final Runnable onChange) {
        // the control he taps is the box; the track inside it is what is drawn and what carries the switch's tag,
        // which is the shape every check and every screen already reads
        final android.widget.FrameLayout box = new android.widget.FrameLayout(this);
        final android.widget.FrameLayout track = new android.widget.FrameLayout(this);
        final View knob = new View(this);
        android.graphics.drawable.GradientDrawable kg = new android.graphics.drawable.GradientDrawable();
        kg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        kg.setColor(Ctrl.knobInk(skin().acc, st[0]));
        knob.setBackground(kg);
        android.widget.FrameLayout.LayoutParams kp = new android.widget.FrameLayout.LayoutParams(dp(18), dp(18));
        kp.gravity = Gravity.CENTER_VERTICAL | (st[0] ? Gravity.END : Gravity.START);
        kp.setMargins(dp(2), 0, dp(2), 0);
        track.addView(knob, kp);
        track.setBackground(st[0] ? onTrack() : trackOff());
        track.setTag(TAG_SWITCH);   // the platform's own switch shape, which he ruled stays: the shape checks skip it
        box.addView(track, new android.widget.FrameLayout.LayoutParams(-1, -1));
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(Ctrl.on() ? Ctrl.trackW() : 40), dp(Ctrl.on() ? Ctrl.trackH() : 22)));
        box.setOnClickListener(v -> {
            st[0] = !st[0];
            android.widget.FrameLayout.LayoutParams q = (android.widget.FrameLayout.LayoutParams) knob.getLayoutParams();
            q.gravity = Gravity.CENTER_VERTICAL | (st[0] ? Gravity.END : Gravity.START);
            knob.setLayoutParams(q);
            track.setBackground(st[0] ? onTrack() : trackOff());
            if (Ctrl.on()) { kg.setColor(Ctrl.knobInk(skin().acc, st[0])); knob.setBackground(kg); }
            if (onChange != null) onChange.run();
        });
        pressFx(box);
        return box;
    }

    /** The track's fill while the switch is on: the theme's own accent, the same one the rest of the screen carries. */
    private android.graphics.drawable.Drawable onTrack() {
        return Ctrl.on() ? Ctrl.trackBg(skin().acc, true) : Glass.accent(11, solid(skin().acc));
    }

    /** A settings row: label on one side, the app's switch on the other. One line, aligned with the rest. */
    LinearLayout switchRow(final String label, final boolean[] st) { return switchRow(label, st, null); }
    LinearLayout switchRow(final String label, final boolean[] st, final Runnable onChange) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));
        row.addView(tv(label, 14, skin().txt, false), new LinearLayout.LayoutParams(0, -2, 1));
        final View sw = switchControl(st, onChange);
        row.addView(sw);
        // the whole row is the target, and it goes through the switch's own listener: one toggle, written once
        row.setOnClickListener(v -> sw.performClick());
        pressFx(row);
        return row;
    }

    /** A settings row with a small number field on the other side, right-aligned. */
    LinearLayout valueRow(String label, EditText e) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));
        row.addView(tv(label, 14, skin().txt, false), new LinearLayout.LayoutParams(0, -2, 1));
        e.setGravity(Gravity.CENTER);
        row.addView(e, new LinearLayout.LayoutParams(dp(76), -2));
        return row;
    }

    /** A quiet line of explanation under a row. */
    TextView note(String t) {
        TextView v = tv(t, 12, skin().muted, false);
        v.setPadding(0, dp(2), 0, dp(8));
        return v;
    }
}
