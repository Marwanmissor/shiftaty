package com.marwan.shifts;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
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

abstract class DialogLayer extends ExportLayer {
    /** A period cannot hold more shifts than a person can work, and the same ceiling a restore already applies. */
    static final double MAX_SHIFTS = 500, MAX_TARGET_HOURS = 2000;
    /**
     * Per-hospital target: shifts, hours and the hours a target shift counts, all three linked.
     * Whichever he touches last is the input; the other two follow. Halves are allowed (204 h at 24 = 8.5 shifts).
     */
    void targetDialog(final int h) { showSheet(SheetFragment.target(h)); }

    /**
     * The target's body: three linked fields for one hospital's period. The sheet's fragment builds it, so a
     * rotation puts the same hospital back with the numbers he had typed but not yet saved.
     */
    void fillTarget(final SheetFragment sheet, final LinearLayout box, final AlertDialog dlg, final int h,
                    String typedShifts, String typedHours, boolean lastWasHours) {
        this.sheet = sheet;
        box.addView(tv(Loc.s(R.string.s25) + hospName(h), 19, hospText(h), true));
        box.addView(tv(Loc.s(R.string.s26), 12, MUTED, false));
        final int[] unit = {sp.getInt("htu_" + h, 12)};
        final double[] hours = {Math.max(0, hTarget(h))};
        final double[] shifts = {unit[0] > 0 ? hours[0] / unit[0] : hours[0] / 12.0};
        final boolean[] busy = {false};
        final EditText es = field(shifts[0] > 0 ? numLoc(shifts[0]) : "", true);
        final EditText ehE = field(hours[0] > 0 ? numLoc(hours[0]) : "", true);
        box.addView(tv(Loc.s(R.string.target_shifts), 12, MUTED, false));
        box.addView(es, gap());
        box.addView(tv(Loc.s(R.string.target_unit), 12, MUTED, false));
        LinearLayout ur = new LinearLayout(this);
        final TextView[] ps = new TextView[3];
        for (int i = 0; i < 3; i++) {
            final int fu = new int[]{12, 18, 24}[i];
            final TextView p = pill(MainActivity.ar(fu) + Loc.s(R.string.target_unit_h), GREEN, unit[0] == fu);
            ps[i] = p;
            p.setOnClickListener(v -> {
                unit[0] = fu;
                for (int q = 0; q < 3; q++) setPillOn(ps[q], GREEN, ps[q] == v);
                busy[0] = true;
                shifts[0] = fu > 0 ? hours[0] / fu : 0;          // the hours stay, the shift count follows
                es.setText(numLoc(shifts[0]));
                busy[0] = false;
            });
            ur.addView(p, weight());
        }
        box.addView(ur);
        box.addView(tv(Loc.s(R.string.target_hours_field), 12, MUTED, false));
        box.addView(ehE, gap());
        es.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s1, int a1, int b1, int c1) {}
            public void onTextChanged(CharSequence s1, int a1, int b1, int c1) {}
            public void afterTextChanged(android.text.Editable ed0) {
                if (busy[0]) return;
                targetLastHours = false;
                // he types Arabic-Indic digits and the Arabic decimal mark; parseNum reads both
                double v = Extras.parseNum(ed0.toString());
                if (Double.isNaN(v)) v = 0;
                // a period cannot hold more shifts than it has days, and the field used to take any number he
                // typed and store it: the count is capped and the field is rewritten, so the ceiling is visible
                double capped = Math.min(MAX_SHIFTS, Math.max(0, v));
                shifts[0] = capped;
                hours[0] = capped * unit[0];
                busy[0] = true;
                ehE.setText(hours[0] > 0 ? numLoc(hours[0]) : "");
                if (capped != v) es.setText(numLoc(capped));
                busy[0] = false;
            }
        });
        ehE.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s1, int a1, int b1, int c1) {}
            public void onTextChanged(CharSequence s1, int a1, int b1, int c1) {}
            public void afterTextChanged(android.text.Editable ed0) {
                if (busy[0]) return;
                targetLastHours = true;
                // he types Arabic-Indic digits and the Arabic decimal mark; parseNum reads both
                double v = Extras.parseNum(ed0.toString());
                if (Double.isNaN(v)) v = 0;
                // the same ceiling as the shift count, in hours: a restore already clamps at this value, so the
                // field and the file now agree instead of the field accepting 9999
                double capped = Math.min(MAX_TARGET_HOURS, Math.max(0, v));
                hours[0] = capped;
                shifts[0] = unit[0] > 0 ? hours[0] / unit[0] : hours[0] / 12.0;
                busy[0] = true;
                es.setText(shifts[0] > 0 ? numLoc(shifts[0]) : "");
                if (capped != v) ehE.setText(numLoc(capped));
                busy[0] = false;
            }
        });
        // the primary action of the dialog, so it wears the direction's accent and not the hospital's own colour:
        // a hospital colour is data, and it tells him which hospital a day belongs to
        TextView save = tv(Loc.s(R.string.s27), 15, ON_ACC, true);
        save.setGravity(Gravity.CENTER); save.setBackground(btn(CYAN)); save.setPadding(dp(8), dp(12), dp(8), dp(12));
        save.setOnClickListener(v -> {
            int t = (int) Math.round(hours[0]);
            sp.edit().putInt("ht_" + h + "_" + key(periodStart()), t).putInt("htl_" + h, t).putInt("htu_" + h, unit[0]).apply();
            dlg.dismiss(); render();
        });
        box.addView(save);
        targetShiftsField = es; targetHoursField = ehE;
        if (sheet != null) sheet.watchTarget(es, ehE);
        // a value he typed and the rotation caught: putting the text back runs the watcher above, so the other
        // field is worked out from it the same way a keystroke would. The field he was last in is the one put
        // back, so he sees exactly the digits he had left there.
        if (typedShifts == null && typedHours == null) return;
        if (typedHours != null && (lastWasHours || typedShifts == null)) ehE.setText(typedHours);
        else if (typedShifts != null) es.setText(typedShifts);
    }
    /** The two fields of the open target sheet, so a rotation can carry what he typed and has not saved. */
    EditText targetShiftsField, targetHoursField;
    /** Which of the two he was typing in, so the rotation puts that field back and not the one derived from it. */
    boolean targetLastHours;
    int selKind = 0, selHosp = 0;
    // snapshot the day before something replaces its shifts (which also drops their attendance status and notes),
    // so the dialog can offer undo for 5 seconds
    void armUndo(String k) { undoSnap = snapDays(java.util.Collections.singletonList(k)); undoDay = k; undoAt = android.os.SystemClock.uptimeMillis(); }
    void putGuarded(String k, List<int[]> l, int kind, int hosp) {
        if (ShiftStore.replaces(l, kind, hosp)) armUndo(k); else undoSnap = null;
        putShift(k, l, kind, hosp);
    }
    /** The day key of the open day sheet, or null. A rotation rebuilds the activity, and the sheet comes back. */
    String openDayKey;

    void dayDialog(final Calendar d) { dayDialog(d, -1, -1); }

    /**
     * The day sheet. rKind and rHosp are the shift it should open on when it is being put back after a rotation;
     * -1 means "whatever the day already holds".
     */
    void dayDialog(final Calendar d, final int rKind, final int rHosp) {
        showSheet(SheetFragment.day(key(d), rKind, rHosp));
    }

    /**
     * The day sheet's body and dialog, built by the fragment that hosts it: the framework re-creates the fragment
     * after a rotation, and it asks for the sheet again here. Nothing of the sheet lives in the activity any more,
     * so the rotation cannot leave half of it behind.
     */
    AlertDialog daySheet(final SheetFragment f, final String k, final int rKind, final int rHosp) {
        sheet = f;
        selKind = 0; selHosp = sp.getInt("lasthosp", 0); picked = false;
        // open on the shift that is already on that day, so opening a day and pressing Save changes nothing
        List<int[]> ex = shiftsOn(k);
        if (!ex.isEmpty()) { selKind = ex.get(0)[0]; selHosp = off(selKind) ? 0 : ex.get(0)[1]; }
        if (rKind >= 0) { selKind = rKind; selHosp = off(rKind) ? 0 : Math.max(0, rHosp); }
        final LinearLayout box = dialogBox();
        // the sheet draws the day as a bottom sheet, not a floating card: the screen's full width, docked at the
        // foot, and rounded at the top corners only
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(UiKit.CARD);
        bg.setCornerRadii(new float[]{dp(26), dp(26), dp(26), dp(26), 0, 0, 0, 0});
        bg.setStroke(dp(1), UiKit.LINE);
        box.setBackground(bg);
        box.setPadding(dp(18), dp(14), dp(18), dp(18) + insetBottom);
        final AlertDialog dlg = styledZoom(box, k);
        sheet.selection(selKind, selHosp);
        buildDay(box, PatternLearn.cal(k), k, dlg);
        // the sheet is open for exactly as long as its fragment is: the fragment clears this when it goes
        openDayKey = k;
        return dlg;
    }

    /** Show a sheet over the screens. One at a time: a second one replaces the first instead of stacking on it. */
    void showSheet(SheetFragment f) {
        try {
            android.app.FragmentManager fm = getFragmentManager();
            android.app.FragmentTransaction t = fm.beginTransaction();
            android.app.Fragment prev = fm.findFragmentByTag(SheetFragment.TAG);
            if (prev != null) t.remove(prev);
            t.add(f, SheetFragment.TAG);
            t.commit();
        } catch (Throwable ignored) {}
    }

    /** The sheet on screen, so the body can hand it what it is showing. Null when nothing is open. */
    SheetFragment sheet;

    /** A sheet has gone. The day key is cleared only when the sheet that went is the one it records. */
    void sheetClosed(SheetFragment f) {
        if (sheet == f) sheet = null;
        if (!f.isDay()) return;
        try {
            // the framework calls this before the fragment leaves the manager, so the sheet that is going is still
            // the one on record: another sheet taking its place in the same transaction is added after this
            android.app.Fragment cur = getFragmentManager().findFragmentByTag(SheetFragment.TAG);
            if (cur == null || cur == f) openDayKey = null;
        } catch (Throwable t) { openDayKey = null; }
    }
    void buildDay(final LinearLayout box, final Calendar d, final String k, final AlertDialog dlg) {
        // every tap inside the sheet redraws it through here, so this is where the sheet learns what is chosen:
        // it keeps its own copy, which is what the save reads when the activity has already gone
        if (sheet != null) sheet.selection(selKind, selHosp);
        box.removeAllViews();
        int dow = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        final List<int[]> l = shiftsOn(k);

        // header: the date on the reading edge, the close at the far end
        LinearLayout hd = new LinearLayout(this);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        // the body step, not the title: the full date at the title size runs out of the sheet's width
        TextView date = tv(DAYS[dow] + " " + ar(d.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[d.get(Calendar.MONTH)] + " " + ar(d.get(Calendar.YEAR)), T_BODY, TXT, true);
        // a normal multi-line layout: the single-line BoringLayout mis-measures this Arabic run and clips the weekday
        date.setMaxLines(2);
        hd.addView(date, new LinearLayout.LayoutParams(0, -2, 1));
        // the mark alone: the date needs the width more than the word does
        TextView close = tv("\u2715", T_BODY, MUTED, true);
        close.setPadding(dp(14), dp(10), dp(6), dp(10));
        close.setContentDescription(Loc.s(R.string.s8));
        close.setOnClickListener(v -> dlg.dismiss());
        hd.addView(close);
        // the row itself must span the sheet, or the weighted date is squeezed to the close's leftovers
        box.addView(hd, new LinearLayout.LayoutParams(-1, -2));
        if (clashOn(k)) {
            TextView cw = tv("\u26a0 " + Loc.s(R.string.clash), 13, 0xFFFF5470, true);
            cw.setPadding(0, dp(6), 0, dp(2));
            box.addView(cw);
        }
        if (undoSnap != null && k.equals(undoDay) && android.os.SystemClock.uptimeMillis() - undoAt < 5000) {
            TextView ub = pill(Loc.s(R.string.s28), CYAN, true);
            ub.setMinimumHeight(dp(48));
            final long stamp0 = undoAt;
            box.postDelayed(() -> { if (undoAt == stamp0 && undoSnap != null && dlg.isShowing()) { undoSnap = null; buildDay(box, d, k, dlg); } },
                Math.max(100, 5100 - (android.os.SystemClock.uptimeMillis() - undoAt)));
            ub.setOnClickListener(v -> { java.util.Map<String, String> sn = undoSnap; undoSnap = null; restoreSnap(sn, java.util.Collections.singletonList(k)); buildDay(box, d, k, dlg); });
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(-1, -2); ulp.topMargin = dp(8);
            box.addView(ub, ulp);
        }

        // the hospitals as chips, two to a row and the type shrunk to fit, so a long name is never cut
        if (!off(selKind) && !hids().isEmpty()) {
            List<Integer> hs1 = hids();
            if (!hs1.contains(selHosp)) selHosp = hs1.get(0);
            int shown = Math.min(hs1.size(), 3);
            int half = (getResources().getDisplayMetrics().widthPixels - dp(36)) / 2 - dp(20);
            for (int g = 0; g < shown; g += 2) {
                LinearLayout hr = new LinearLayout(this);
                hr.setPadding(0, dp(12), 0, 0);
                for (int q = g; q < g + 2; q++) {
                    if (q >= shown) { hr.addView(new View(this), weight()); continue; }
                    final int fi = hs1.get(q);
                    TextView p = sheetChip("\u25cf " + hospName(fi), selHosp == fi, hospColor(fi));
                    p.setEllipsize(null);
                    p.setTextSize(Math.min(T_MICRO, fitSize(p.getText().toString(), half)));
                    p.setOnClickListener(v -> { selHosp = fi; picked = true; buildDay(box, d, k, dlg); });
                    LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, -2, 1);
                    lp2.setMarginStart(dp(4)); lp2.setMarginEnd(dp(4));
                    hr.addView(p, lp2);
                }
                box.addView(hr);
            }
        }

        // «رمز النوبة»: the codes in two rows of four, the chosen one outlined in its own colour
        TextView kl = tv(Loc.s(R.string.s41), T_MICRO, MUTED, true);
        kl.setPadding(0, dp(12), 0, dp(6));
        box.addView(kl);
        for (int g = 0; g * 4 < ORDER.length; g++) {
            LinearLayout kr = new LinearLayout(this);
            for (int q = g * 4; q < g * 4 + 4; q++) {
                if (q >= ORDER.length) { kr.addView(new View(this), weight()); continue; }
                final int fi = ORDER[q];
                boolean on = selKind == fi;
                TextView p = sheetChip(KIND_NAME[fi], on, off(fi) ? MUTED : GREEN);
                p.setOnClickListener(v -> { selKind = fi; picked = true; buildDay(box, d, k, dlg); });
                LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(0, -2, 1);
                lp3.setMargins(dp(4), dp(4), dp(4), 0);
                kr.addView(p, lp3);
            }
            box.addView(kr);
        }

        // the shift already on the day: its time, its marks, its nap, and the way to remove it
        if (!l.isEmpty()) {
            final int[] s0 = l.get(0);
            if (!off(s0[0])) {
                LinearLayout tr = new LinearLayout(this);
                tr.setGravity(Gravity.CENTER_VERTICAL);
                tr.setPadding(0, dp(14), 0, 0);
                String times = "\u202A" + TodayScreen.hhmm(ShiftStore.START_MIN[s0[0]]) + " \u2013 " + TodayScreen.hhmm(ShiftStore.END_MIN[s0[0]]) + "\u202C";
                TextView tt = tv(Loc.s(R.string.day_time) + times, T_SMALL, TXT, true);
                tt.setMaxLines(1);
                tr.addView(tt, new LinearLayout.LayoutParams(0, -2, 1));
                TextView del = tv(Loc.s(R.string.s31), T_MICRO, 0xFFFF5470, true);
                del.setPadding(dp(10), dp(8), dp(4), dp(8));
                del.setOnClickListener(v -> {
                    undoSnap = snapDays(java.util.Collections.singletonList(k)); undoDay = k; undoAt = android.os.SystemClock.uptimeMillis();
                    delNote(k, s0); l.remove(0); saveShifts(k, l); render(); buildDay(box, d, k, dlg);
                });
                tr.addView(del);
                box.addView(tr);
                final int cur = s0.length > 2 ? s0[2] : 0;
                LinearLayout mr = new LinearLayout(this);
                mr.setPadding(0, dp(8), 0, 0);
                for (int q = 0; q < MainActivity.ST_NAME.length; q++) {
                    final int fq = q;
                    TextView sb3 = sheetChip(ST_NAME[q], ShiftStore.has(cur, ShiftStore.ST_BIT[q]), ST_COL[q]);
                    sb3.setTextSize(T_MICRO - 1);
                    sb3.setContentDescription(ST_NAME[q]);
                    sb3.setOnClickListener(v -> {
                        int nq = ShiftStore.toggle(cur, ShiftStore.ST_BIT[fq]);
                        l.set(0, new int[]{s0[0], s0[1], nq, s0.length > 3 ? s0[3] : -1});
                        saveShifts(k, l);
                        render();
                        if (ShiftStore.has(nq, ShiftStore.ST_DEDUCT) && !ShiftStore.has(cur, ShiftStore.ST_DEDUCT)) { dlg.dismiss(); noteDialog(d, k, new int[]{s0[0], s0[1], nq}); }
                        else buildDay(box, d, k, dlg);
                    });
                    LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1);
                    mlp.setMarginStart(dp(2)); mlp.setMarginEnd(dp(2));
                    mr.addView(sb3, mlp);
                }
                box.addView(mr);
                if (ShiftStore.has(cur, ShiftStore.ST_DEDUCT)) {
                    String nt1 = note(k, s0);
                    TextView nv = tv(Loc.s(R.string.s32) + (nt1.length() > 0 ? nt1 : Loc.s(R.string.s33)), 12, 0xFFFF5470, false);
                    box.addView(nv);
                }
                // the nap card: what the shift carries, the way the sheet draws it
                if (ShiftStore.napAllowed(s0[0])) {
                    LinearLayout nc = new LinearLayout(this);
                    nc.setOrientation(LinearLayout.VERTICAL);
                    // a paper card with its hairline, the same card as everything else on the sheet
                    nc.setBackground(box(CARD, LINE, M.radius));
                    nc.setPadding(dp(12), dp(10), dp(12), dp(12));
                    LinearLayout.LayoutParams nclp = new LinearLayout.LayoutParams(-1, -2);
                    nclp.topMargin = dp(12);
                    nc.setLayoutParams(nclp);
                    nc.addView(tv(Loc.s(R.string.nap_card_title), T_MICRO, MUTED, true));
                    final int cn = ShiftStore.napOf(s0);
                    LinearLayout nr = new LinearLayout(this);
                    nr.setPadding(0, dp(8), 0, 0);
                    String[] nl = {Loc.s(R.string.nap_none), Loc.s(R.string.nap_window_1), Loc.s(R.string.nap_window_2)};
                    for (int q = 0; q < 3; q++) {
                        final int nq2 = q - 1;
                        TextView nb = sheetChip(nl[q], cn == nq2 || (cn < 0 && nq2 < 0), nq2 < 0 ? MUTED : CYAN);
                        nb.setContentDescription(nl[q]);
                        nb.setOnClickListener(v -> {
                            l.set(0, ShiftStore.withNap(s0, nq2));
                            saveShifts(k, l); render(); buildDay(box, d, k, dlg);
                        });
                        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1);
                        nlp.setMarginStart(dp(3)); nlp.setMarginEnd(dp(3));
                        nr.addView(nb, nlp);
                    }
                    nc.addView(nr);
                    box.addView(nc);
                }
            }
            // a second shift on the same day keeps its own line, so nothing the app allows becomes invisible
            for (int i = 1; i < l.size(); i++) {
                final int fi = i; final int[] s = l.get(i);
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, dp(8), 0, 0);
                TextView t = tv("\u25cf " + (off(s[0]) ? KIND_NAME[s[0]] : KIND_NAME[s[0]] + " (" + ar(KIND_HOURS[s[0]]) + Loc.s(R.string.s30) + hospName(s[1])), 14, scText(s), true);
                row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
                TextView del = tv(Loc.s(R.string.s31), 13, 0xFFFF5470, true);
                del.setPadding(dp(12), dp(6), dp(12), dp(6));
                del.setOnClickListener(v -> {
                    undoSnap = snapDays(java.util.Collections.singletonList(k)); undoDay = k; undoAt = android.os.SystemClock.uptimeMillis();
                    delNote(k, s); l.remove(fi); saveShifts(k, l); render(); buildDay(box, d, k, dlg);
                });
                row.addView(del);
                box.addView(row);
            }
        }

        // one save, the width of the sheet
        TextView save = sheetSave(Loc.s(R.string.saveonly));
        save.setOnClickListener(v -> saveDay(k, l, dlg));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(14);
        box.addView(save, slp);
    }

    /** A chip on the sheet themes: the chosen one is a pale tint with its own hairline, the rest are outlined. */
    /** The largest size at or under the chip's own that still fits the string in one line, so nothing is truncated. */
    float fitSize(String t, int maxPx) {
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Fonts.ui(true));
        float size = T_MICRO;
        p.setTextSize(size * getResources().getDisplayMetrics().scaledDensity);
        while (size > 9 && p.measureText(t) > maxPx) {
            size -= 0.5f;
            p.setTextSize(size * getResources().getDisplayMetrics().scaledDensity);
        }
        return size;
    }

    TextView sheetChip(String t, boolean on, int colour) {
        TextView v = tv(t, T_MICRO, on ? readableOn(colour) : MUTED, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(8), dp(9), dp(8), dp(9));
        v.setMaxLines(1);
        // a chip label is never cut with dots: it gives up a point of size instead
        if (android.os.Build.VERSION.SDK_INT >= 26)
            v.setAutoSizeTextTypeUniformWithConfiguration(8, T_MICRO, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        v.setBackground(on ? tinted(colour, M.radiusPill, false) : box(0x00000000, LINE, M.radiusPill));
        return v;
    }

    /** The one action at the foot of the sheet: a solid block of the accent colour. */
    TextView sheetSave(String t) {
        int fill = solid(CYAN);
        TextView v = tv(t, T_SMALL, inkOnSolid(fill), true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(10), dp(14), dp(10), dp(14));
        v.setBackground(box(fill, 0, M.radius));
        return v;
    }

    /** Save: write the selected hospital and shift type, and change nothing when that is already on the day. */
    void saveDay(String k, List<int[]> l, AlertDialog dlg) {
        final int ak = selKind, ah = off(selKind) ? 0 : selHosp;
        boolean same = false;
        for (int[] x : l) if (x[0] == ak && (off(ak) || x[1] == ah)) same = true;
        if (!same) {
            final boolean rep = ShiftStore.replaces(l, ak, ah);
            final java.util.LinkedHashMap<String, String> sn = rep ? snapDays(java.util.Collections.singletonList(k)) : null;
            putShift(k, l, ak, ah);
            noteRecent(ak, ah);
            sp.edit().putInt("lasthosp", selHosp).apply();
            saveShifts(k, l);
            picked = false;
            render();
            bumpDay(k);
            if (sn != null) showUndo(Loc.s(R.string.s39), () -> restoreSnap(sn, java.util.Collections.singletonList(k)));
        }
        dlg.dismiss();
    }
    void pickers(LinearLayout box, final Runnable refresh) { pickers(box, refresh, null); }
    void pickers(LinearLayout box, final Runnable refresh, final Runnable instant) {
        if (!off(selKind)) {
            box.addView(tv(Loc.s(R.string.s40), 12, MUTED, false));
            LinearLayout hr = new LinearLayout(this);
            if (!hids().contains(selHosp)) selHosp = hids().get(0);
            List<Integer> hs1 = hids();
            LinearLayout hr2 = null;
            for (int q = 0; q < hs1.size(); q++) {
                final int fi = hs1.get(q);
                if (q % 2 == 0) { hr2 = new LinearLayout(this); box.addView(hr2); }
                TextView p = pill(hospName(fi), hospColor(fi), selHosp == fi);
                p.setOnClickListener(v -> { selHosp = fi; picked = true; refresh.run(); });
                hr2.addView(p, weight());
                if (q == hs1.size() - 1 && hs1.size() % 2 == 1 && hs1.size() > 1) hr2.addView(new View(this), weight());
            }
        }
        box.addView(tv(Loc.s(R.string.s41), 12, MUTED, false));
        for (int g = 0; g * 4 < ORDER.length; g++) {
            LinearLayout kr = new LinearLayout(this);
            for (int q = g * 4; q < g * 4 + 4; q++) {
                if (q >= ORDER.length) { kr.addView(new View(this), weight()); continue; }
                final int fi = ORDER[q];
                TextView p = pill(KIND_NAME[fi], off(fi) ? (fi == 3 ? MUTED : AMBER) : GREEN, selKind == fi);
                p.setPadding(dp(4), dp(8), dp(4), dp(8)); p.setMinimumHeight(dp(48));
                p.setOnClickListener(v -> { selKind = fi; picked = true; if (instant != null) instant.run(); else refresh.run(); });
                kr.addView(p, weight());
            }
            box.addView(kr);
        }
    }
    void noteDialog(final Calendar d, final String k, final int[] s) {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.s42), 19, 0xFFFF5470, true));
        final EditText e = field(note(k, s), false);
        box.addView(e, gap());
        TextView save = tv(Loc.s(R.string.s27), 17, Color.BLACK, true);
        save.setGravity(Gravity.CENTER); save.setBackground(btn(0xFFFF5470)); save.setPadding(dp(8), dp(14), dp(8), dp(14));
        save.setOnClickListener(v -> {
            String t = e.getText().toString().replace(",", " ").replace("~", " ").trim();
            setNote(k, s, t);
            dlg.dismiss(); render(); dayDialog(d);
        });
        box.addView(save);
        dlg.show();
        dlg.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), -2);
    }
    void repeatDialog(final Calendar d) {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.s43), 19, CYAN, true));
        pickers(box, new Runnable() { public void run() { dlg.dismiss(); repeatDialog(d); } });
        LinearLayout rp = new LinearLayout(this);
        rp.setGravity(Gravity.CENTER_VERTICAL);
        rp.setPadding(0, dp(10), 0, 0);
        rp.addView(tv(Loc.s(R.string.s44), 14, TXT, false));
        final EditText nEt = field("3", true);
        nEt.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(dp(60), -2); nl.setMargins(dp(8), 0, dp(8), 0);
        rp.addView(nEt, nl);
        rp.addView(tv(Loc.s(R.string.s45), 14, TXT, false));
        box.addView(rp);
        TextView go = tv(Loc.s(R.string.s46), 15, Color.BLACK, true);
        go.setGravity(Gravity.CENTER); go.setBackground(btn(CYAN)); go.setPadding(dp(8), dp(12), dp(8), dp(12));
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2); gl.topMargin = dp(10);
        go.setOnClickListener(v -> {
            int n = 3;
            try { n = Integer.parseInt(SettingsScreen.plainDigits(nEt.getText().toString()).trim()); } catch (Exception ignored) {}
            if (n < 1) n = 1;
            int kind = selKind, hosp = off(selKind) ? 0 : selHosp;
            Calendar e = periodEnd();
            final List<String> tk = new ArrayList<>();
            for (Calendar c2 = (Calendar) d.clone(); !c2.after(e); c2.add(Calendar.DAY_OF_MONTH, n)) tk.add(key(c2));
            final java.util.LinkedHashMap<String, String> snap = snapDays(tk);
            beginBatch(); try {
            for (String kk : tk) {
                List<int[]> ll = shiftsOn(kk);
                putShift(kk, ll, kind, hosp); saveShifts(kk, ll, false);
            }
            } catch (RuntimeException bx) { batchFail(); throw bx; } finally { endBatch(); }
            syncOut();
            render(); dlg.dismiss();
            showUndo(Loc.s(R.string.s47) + ar(tk.size()) + Loc.s(R.string.s10), () -> restoreSnap(snap, tk));
        });
        box.addView(go, gl);
        dlg.show();
        dlg.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), -2);
    }
    void bulkDialog() {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        buildBulk(box, dlg);
        dlg.show();
        dlg.getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), -2);
    }
    void buildBulk(final LinearLayout box, final AlertDialog dlg) {
        box.removeAllViews();
        box.addView(tv(Loc.s(R.string.s48) + ar(selected.size()) + Loc.s(R.string.s10), 19, CYAN, true));
        pickers(box, new Runnable() { public void run() { buildBulk(box, dlg); } });
        TextView add = tv(Loc.s(R.string.s49) + ar(selected.size()) + Loc.s(R.string.s10), 17, Color.BLACK, true);
        add.setGravity(Gravity.CENTER);
        add.setBackground(btn(CYAN));
        add.setPadding(dp(8), dp(14), dp(8), dp(14));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2); ap.topMargin = dp(12);
        add.setOnClickListener(v -> {
            int kind = selKind, hosp = off(selKind) ? 0 : selHosp;
            final List<String> tk = new ArrayList<>(selected);
            final java.util.LinkedHashMap<String, String> snap = snapDays(tk);
            beginBatch(); try {
            for (String kk : tk) {
                List<int[]> ll = shiftsOn(kk);
                putShift(kk, ll, kind, hosp); saveShifts(kk, ll, false);
            }
            } catch (RuntimeException bx) { batchFail(); throw bx; } finally { endBatch(); }
            syncOut();
            selected.clear(); selMode = false; dlg.dismiss(); render();
            showUndo(Loc.s(R.string.s50) + ar(tk.size()) + Loc.s(R.string.s10), () -> restoreSnap(snap, tk));
        });
        box.addView(add, ap);
    }
    java.util.Map<Integer, String> tName = new java.util.HashMap<>();
    java.util.Map<Integer, String> tNameEn = new java.util.HashMap<>();
    java.util.Map<Integer, Integer> tColor = new java.util.HashMap<>();
    /** A collapsible block inside a dialog: tap the header to open or close; returns the body to add views to. */
}
