package com.marwan.shifts;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Renders the real screens off-device so the layout can be looked at without a phone.
 * Writes PNGs to the directory in -Dshots.dir (default /tmp/shots).
 * Not part of the app: test sources only, and the app itself still uses no libraries.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ShotTest {

    static File outDir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

    /** A cycle that looks like a real month: day/night/off, two hospitals, and every attendance state on past days. */
    static void seed(MainActivity a) {
        Calendar c = (Calendar) a.periodStart().clone();
        int i = 0;
        while (!c.after(a.periodEnd())) {
            String k = a.key(c);
            int kind = (i % 5 == 2 || i % 7 == 6) ? 3 : (i % 3 == 0 ? 0 : 1);   // off every so often, else day/night
            int hosp = i % 2;
            List<int[]> l = a.shiftsOnL("d_", k);
            a.putShift(k, l, kind, hosp);
            if (!ShiftStore.off(kind)) {
                int st = 0;
                if (c.before(a.today())) {
                    int[] bits = {ShiftStore.ST_EARLY, ShiftStore.ST_LATE,
                            ShiftStore.ST_DEDUCT, ShiftStore.ST_LEAVE, ShiftStore.ST_ABSENT};
                    st = bits[i % bits.length];
                }
                for (int j = 0; j < l.size(); j++)
                    if (l.get(j)[0] == kind && l.get(j)[1] == hosp) l.set(j, new int[]{kind, hosp, st});
            }
            a.saveShifts(k, l);
            c.add(Calendar.DAY_OF_MONTH, 1);
            i++;
        }
    }

    /**
     * The period before this one, from the same fixture the current period uses, so the two languages compare the
     * same two months. It reads the dates straight from the period maths instead of moving the activity's offset,
     * which is cached by then and would have written these days into the month on screen.
     */
    static void seedPrev(MainActivity a, int skipEvery) {
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1), pe = PeriodCalc.end(ps);
        Calendar c = (Calendar) ps.clone();
        int i = 0;
        while (!c.after(pe)) {
            String k = a.key(c);
            int kind = skipEvery > 0 && i % skipEvery == 0 ? 3 : (i % 3 == 0 ? 0 : 1);
            List<int[]> l = a.shiftsOnL("d_", k);
            a.putShift(k, l, kind, i % 2);
            a.saveShifts(k, l);
            c.add(Calendar.DAY_OF_MONTH, 1);
            i++;
        }
    }

    /** The month before this one, seeded from the same rhythm as this one. */
    static void seedPrev(MainActivity a) { seedPrev(a, 0); }

    /** The month before this one with this month's own rhythm, so the delta is exactly zero. */
    static void seedPrevSame(MainActivity a) {
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1), pe = PeriodCalc.end(ps);
        Calendar c = (Calendar) ps.clone();
        int i = 0;
        while (!c.after(pe)) {
            String k = a.key(c);
            int kind = (i % 5 == 2 || i % 7 == 6) ? 3 : (i % 3 == 0 ? 0 : 1);
            List<int[]> l = a.shiftsOnL("d_", k);
            a.putShift(k, l, kind, i % 2);
            a.saveShifts(k, l);
            c.add(Calendar.DAY_OF_MONTH, 1);
            i++;
        }
    }

    /** Three months of one plain weekly rhythm, so the month screen has a pattern to offer. */
    static void seedRhythm(MainActivity a) {
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) {
            String k = a.key(c);
            int dow = (c.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
            int kind = dow == 6 ? 3 : (dow % 2 == 0 ? 0 : 1);
            List<int[]> l = a.shiftsOnL("d_", k);
            a.putShift(k, l, kind, dow % 2);
            a.saveShifts(k, l);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    /** The look a render asks for as the model the picker writes, so the screen is built in it from the start. */
    private static int LOOK_FAMILY = -1, LOOK_MODE = 0, LOOK_LAYOUT = -1;

    /**
     * A frame in a named look: the family and the day/night side are written as the picker writes them, before the
     * activity is built, so every screen is created in that look. The old `theme` key cannot say this - a look the
     * eight families do not hold lands on the app's own family following the phone, and a render's phone is always
     * on the day side, which is how a frame asked for dark came out pale.
     */
    static MainActivity openLook(String locale, int family, int mode) {
        LOOK_FAMILY = family;
        LOOK_MODE = mode;
        try { return open(locale, UiKit.THEME_LIGHT, true); } finally { LOOK_FAMILY = -1; }
    }

    static MainActivity open(String locale, int theme) { return open(locale, theme, false); }

    /** A frame in a named family and a named layout together: the two halves of a look, both written before the build. */
    static MainActivity openLookShape(String locale, int family, int mode, int layout) {
        LOOK_FAMILY = family;
        LOOK_MODE = mode;
        LOOK_LAYOUT = layout;
        try { return open(locale, UiKit.THEME_LIGHT, true); } finally { LOOK_FAMILY = -1; LOOK_LAYOUT = -1; }
    }

    /** A frame in a named look index: the shape is written before the activity is built, as the picker writes it. */
    static MainActivity openShape(String locale, int theme, int layout) {
        LOOK_LAYOUT = layout;
        try { return open(locale, theme, false); } finally { LOOK_LAYOUT = -1; }
    }

    static MainActivity open(String locale, int theme, boolean names) {
        return openQ(locale + "-w411dp-h891dp-xxhdpi", theme, names);
    }

    static MainActivity openQ(String qualifiers, int theme, boolean names) {
        RuntimeEnvironment.setQualifiers(qualifiers);
        Sync.OFF = true;                 // no render may reach the network
        Context app = RuntimeEnvironment.getApplication();
        // the store goes with the prefs: a render starts from an empty roster the way it starts from empty settings,
        // so nothing it draws can be a row another test left behind (the shape of bug that bit ControlLangFitTest)
        // a worker a previous test left running can write into the roster after the wipe, and then this test reads a
        // stranger's days: wait for the queue to drain before wiping, so the wipe is the last write before this
        // activity starts (UpcomingShiftNotCountedTest read ten night shifts that way, in company only)
        try { DataLayer.WORK.submit(() -> { }).get(5, java.util.concurrent.TimeUnit.SECONDS); }
        catch (Throwable ignored) {}
        RosterDb.wipeForTest(app);
        // a wipe that did not happen hands this test another test's roster, and the red it produces names the wrong
        // suspect: ask the file, and fail here with the number instead
        int leftOver = RosterDb.countForTest(app);
        if (leftOver > 0) throw new IllegalStateException(
                "the roster database survived the wipe: " + leftOver + " rows, so this test would read another test's roster");
        android.content.SharedPreferences.Editor ed = app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit()
                .clear()
                .putInt("theme", theme).putBoolean("sbg", true).putBoolean("themeIds", true);
        if (LOOK_FAMILY >= 0)
            ed.putBoolean("themeSel", true).putBoolean("themeFam6", true)
              .putInt("themeFam", LOOK_FAMILY).putInt("themeMode", LOOK_MODE);
        if (LOOK_LAYOUT >= 0)
            ed.putInt("layIdx", LOOK_LAYOUT).putInt("metIdx", LayoutSpec.ALL[LOOK_LAYOUT].meter.ordinal())
              .putBoolean("laySix", true).putBoolean("layTwenty", true).putBoolean("metSix", true);
        if (names) {
            // his two hospitals plus a third one he made up, all typed in Arabic only
            ed.putString("hids", "0,1,2")
              .putString("h0", "\u0645\u0633\u062a\u0634\u0641\u0649 \u0635\u064a\u062f\u0646\u0627\u0648\u064a").putString("he0", "")
              .putString("h1", "\u0627\u0644\u0645\u0633\u062a\u0634\u0641\u0649 \u0627\u0644\u062c\u0648\u064a \u0627\u0644\u062a\u062e\u0635\u0635\u064a").putString("he1", "")
              .putString("h2", "\u0645\u0633\u062a\u0634\u0641\u0649 \u0627\u0644\u0631\u062d\u0645\u0629").putString("he2", "");
        }
        ed.commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
        // the readers' text is read on a background thread now and kept (fifth review, item 8), so a test that
        // draws a reader asks for it first: a cold build shows the loading line, which is not what these draw
        QuranReader.loadNow(app.getAssets());
        AzkarReader.loadNow(app.getAssets());
        return a;
    }

    /** Every day cell on the page, in draw order: the frames are checked against what the cells actually set. */
    static java.util.List<View> allCells(View v) {
        java.util.List<View> out = new java.util.ArrayList<>();
        collectCells(v, out);
        return out;
    }

    private static void collectCells(View v, java.util.List<View> out) {
        if (v instanceof android.view.ViewGroup && v.getClass().getSimpleName().equals("SquareCell")) { out.add(v); return; }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectCells(g.getChildAt(i), out);
        }
    }

    static android.widget.ScrollView findScroll(View v) {
        if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.ScrollView r = findScroll(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    static void shot(MainActivity a, String name) throws Exception { shotAfter(a, name, null); }

    /**
     * A frame with a step of its own between the layout and the draw - a scroll, a tap - because a frame that renders
     * again after the step draws the screen from the top and says nothing about what the step did.
     */
    static void shotAfter(MainActivity a, String name, Runnable step) throws Exception {
        a.tabBar.setSelected(a.tab, false);
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        if (step != null) {
            step.run();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            v.layout(0, 0, w, h);
        }
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + w + "x" + h);
    }

    /**
     * The acceptance case for the type scale: ٥ against ٠ at every size the app prints, next to the other
     * pairs that have been misread on his phone (٣ against ١٣, ١٠ against ١٥).
     */

    /** The day screen with no target set at all: the state a fresh install starts in. */
    @Test public void renderNoTarget() throws Exception {
        MainActivity a = open("ar", 1, true);
        seed(a);
        workToday(a);
        android.content.SharedPreferences.Editor ed = a.sp.edit();
        for (String k : new java.util.ArrayList<>(a.sp.getAll().keySet())) {
            if (k.startsWith("ht_") || k.startsWith("htl_") || k.startsWith("hs_") || k.startsWith("hsl_") || k.startsWith("htu_") || k.equals("target")) ed.remove(k);
        }
        ed.commit();
        a.tab = 0;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        shot(a, "no-target-ar");
    }

    @Test public void renderGlyphSizes() throws Exception {
        MainActivity a = open("ar", 1);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(0xFF101014);
        int[] sizes = {UiKit.T_MICRO, UiKit.T_SMALL, UiKit.T_BODY, UiKit.T_TITLE, UiKit.T_DISPLAY};
        String[] names = {"micro", "small", "body", "title", "display"};
        for (int i = 0; i < sizes.length; i++) {
            LinearLayout row = new LinearLayout(a);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8));
            TextView lab = a.tv(names[i] + " " + sizes[i], 11, 0xFF9AA0A6, false);
            row.addView(lab, new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(a.tv("٥ ٠", sizes[i], 0xFFFFFFFF, true));
            row.addView(a.tv("  ١٥ ١٠", sizes[i], 0xFF6EE7B7, true));
            row.addView(a.tv("  ٣ ١٣", sizes[i], 0xFFFFC46B, true));
            col.addView(row);
        }
        a.setContentView(col);
        View v = a.getWindow().getDecorView();
        int w = 1080, h = 900;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(outDir(), "glyph-sizes-ar.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT glyph-sizes-ar " + w + "x" + h);
    }

    /** The whole page, not just the screen: settings pages are longer than a phone. */
    static void shotTall(MainActivity a, String name, int h) throws Exception {
        a.tabBar.setSelected(a.tab, false);
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + w + "x" + h);
    }

    /** A dialog lives in its own window, so the activity shot never shows it: measure and draw that window. */
    static void shotDialog(android.app.Dialog d, String name) throws Exception {
        View v = d.getWindow().getDecorView();
        int w = 1080;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = Math.max(1, v.getMeasuredHeight());
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + w + "x" + h);
    }

    /** Today has an off day in the seeded cycle; give it a worked shift so the attendance row shows. */
    static void workToday(MainActivity a) {
        String tk = a.key(a.today());
        List<int[]> tl = a.shiftsOnL("d_", tk);
        tl.clear();
        tl.add(new int[]{0, 0, ShiftStore.ST_EARLY});
        a.saveShifts(tk, tl);
    }

    /** True black, every tab and the board, in both languages: the theme the dark/light renders never cover. */
    @Test public void renderAmoled() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, UiKit.THEME_AMOLED);
            seed(a);
            seedPrev(a);
            workToday(a);
            for (int t = 0; t < 4; t++) {
                a.tab = t;
                a.render();
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
                shot(a, "amoled-" + lang + "-tab" + t);
            }
            a.openSettings();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            shot(a, "amoled-" + lang + "-settings");
            a.settings.page = SettingsScreen.PAGE_ROSTER;
            shot(a, "amoled-" + lang + "-roster");
        }
    }

    /**
     * The battery offer as he will meet it: the row at the end of the Alerts card, and the one-time dialog that
     * Android's own exemption needs a tap for. Both languages, and the maker's autostart path on a Xiaomi build.
     */
    @Test public void renderAwakeOffer() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, UiKit.THEME_INK);
            seed(a);
            seedPrev(a);
            a.openSettings();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            a.settings.page = SettingsScreen.PAGE_ALERTS;
            a.render();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            shotTall(a, "awake-" + lang, 2400);
        }
        // the second step, once the exemption is in place: by capability, so any phone that can open something
        MainActivity x = open("ar-rEG", UiKit.THEME_INK);
        seed(x);
        seedPrev(x);
        org.robolectric.shadows.ShadowPowerManager spm = org.robolectric.Shadows.shadowOf(
                (android.os.PowerManager) x.getSystemService(android.content.Context.POWER_SERVICE));
        spm.setIgnoringBatteryOptimizations(x.getPackageName(), true);
        // the harness resolves nothing by itself: register the system list so the second step has something to open
        org.robolectric.Shadows.shadowOf(x.getPackageManager()).addResolveInfoForIntent(
                new android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                new android.content.pm.ResolveInfo());
        x.openSettings();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        x.settings.page = SettingsScreen.PAGE_ALERTS;
        x.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        shotTall(x, "awake-ar-step2", 2400);
        assertTrue("the app counts as exempt in this render", Awake.exempt(x));

        MainActivity d = open("ar-rEG", UiKit.THEME_INK);
        seed(d);
        seedPrev(d);
        // the offer is no longer made at launch before a hospital exists, so this render asks for it directly. The
        // dialog this used to catch was the launch's own notification prompt, not the offer: this test asserts above
        // that the app is exempt, and an exempt app is never offered the battery setting. The exemption is lifted
        // here for the render, which is what the offer's own condition is.
        d.sp.edit().putBoolean("battAsked", false).apply();
        android.os.PowerManager pm2 = (android.os.PowerManager) d.getSystemService(android.content.Context.POWER_SERVICE);
        org.robolectric.Shadows.shadowOf(pm2).setIgnoringBatteryOptimizations(d.getPackageName(), false);
        d.offerAwake();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        android.app.AlertDialog latest = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("the one-time offer is a dialog he has to answer", latest);
        shotDialog(latest, "awake-ar-dialog");
        org.robolectric.util.ReflectionHelpers.setStaticField(android.os.Build.class, "MANUFACTURER", "Xiaomi");
        org.robolectric.util.ReflectionHelpers.setStaticField(android.os.Build.class, "BRAND", "Redmi");
        assertTrue("the brand is read without a permission", Awake.brandIs("xiaomi", "redmi", "poco"));
        // the brand mapping is proved by resolution, not by the brand string: register the MIUI screen and ask
        android.content.Intent miui = new android.content.Intent().setComponent(new android.content.ComponentName(
                "com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"));
        assertNull("nothing resolves until it is registered", Awake.makerAutostart(d));
        org.robolectric.Shadows.shadowOf(d.getPackageManager()).addResolveInfoForIntent(miui, new android.content.pm.ResolveInfo());
        assertNotNull("a Xiaomi phone goes straight to its own autostart screen", Awake.makerAutostart(d));
    }

    /** Every tab in the light theme, both languages: the screens that were only ever looked at in the dark. */
    @Test public void renderLightAll() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 1, true);
            seed(a);
            workToday(a);
            // his own two targets, 15 and 17 shifts, so the four tabs render the figures his footer carries
            seedTargets(a);
            for (int t = 0; t < 4; t++) {
                a.tab = t;
                a.render();
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
                shot(a, "light-" + lang + "-tab" + t);
            }
            a.openSettings();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            shot(a, "light-" + lang + "-settings2");
        }
    }

    /** اتجاه ١: زجاج هادئ — the six screens the sheet draws, in both languages, on the theme row itself. */
    @Test public void renderCalmGlass() throws Exception { renderAll("calm-", UiKit.THEME_CALM_GLASS); }

    /** Page 6: direction 1 again, drawn dark. The night side Calm Glass was missing. */
    @Test public void renderCalmGlassNight() throws Exception { renderAll("calmn-", UiKit.THEME_CALM_GLASS_NIGHT); }

    /** Page 11: direction 6, a printed timetable, and its night. */
    @Test public void renderTimetable() throws Exception { renderAll("tt-", UiKit.THEME_TIMETABLE); }
    @Test public void renderTimetableNight() throws Exception { renderAll("ttn-", UiKit.THEME_TIMETABLE_NIGHT); }

    /** Page 12: direction 7, Cardboard. */
    @Test public void renderCardboard() throws Exception { renderAll("cb-", UiKit.THEME_CARDBOARD); }

    @Test public void renderCardboardNight() throws Exception { renderAll("cbn-", UiKit.THEME_CARDBOARD_NIGHT); }

    /** Page 13: direction 8, Dusk, and the day side derived from it. */
    @Test public void renderDusk() throws Exception { renderAll("dusk-", UiKit.THEME_DUSK); }

    @Test public void renderDuskDay() throws Exception { renderAll("duskd-", UiKit.THEME_DUSK_DAY); }

    /** Page 14: direction 9, Deep Clinical Blue. */
    @Test public void renderDeepClinical() throws Exception { renderAll("dcb-", UiKit.THEME_DEEP_CLINICAL); }

    @Test public void renderDeepClinicalNight() throws Exception { renderAll("dcbn-", UiKit.THEME_DEEP_CLINICAL_NIGHT); }

    /** Page 15: direction 10, High Contrast. */
    @Test public void renderHighContrast() throws Exception { renderAll("hc-", UiKit.THEME_HIGH_CONTRAST); }

    @Test public void renderHighContrastNight() throws Exception { renderAll("hcn-", UiKit.THEME_HIGH_CONTRAST_NIGHT); }

    /** Page 16: direction 11, Ink. */
    @Test public void renderInk() throws Exception { renderAll("ink-", UiKit.THEME_INK); }

    @Test public void renderInkNight() throws Exception { renderAll("inkn-", UiKit.THEME_INK_NIGHT); }

    /** Page 17: direction 12, Emerald. */
    @Test public void renderEmerald() throws Exception { renderAll("emr-", UiKit.THEME_EMERALD); }

    @Test public void renderEmeraldNight() throws Exception { renderAll("emrn-", UiKit.THEME_EMERALD_NIGHT); }

    /** Page 18: direction 13, Sandstone. */
    @Test public void renderSandstone() throws Exception { renderAll("sst-", UiKit.THEME_SANDSTONE); }

    @Test public void renderSandstoneNight() throws Exception { renderAll("sstn-", UiKit.THEME_SANDSTONE_NIGHT); }

    /** Page 19: direction 14, Swiss Print. */
    @Test public void renderSwiss() throws Exception { renderAll("sws-", UiKit.THEME_SWISS); }

    @Test public void renderSwissNight() throws Exception { renderAll("swsn-", UiKit.THEME_SWISS_NIGHT); }

    /** Page 7: direction 2 again, drawn dark. */
    @Test public void renderPaperNight() throws Exception { renderAll("papern-", UiKit.THEME_PAPER_NIGHT); }

    @Test public void renderPaper() throws Exception { renderAll("paper-", UiKit.THEME_PAPER); }

    @Test public void renderDash() throws Exception { renderAll("dash-", UiKit.THEME_DASH); }

    @Test public void renderDashNight() throws Exception { renderAll("dashn-", UiKit.THEME_DASH_NIGHT); }

    @Test public void renderClinical() throws Exception { renderAll("clin-", UiKit.THEME_CLINICAL); }

    @Test public void renderClinicalNight() throws Exception { renderAll("clinn-", UiKit.THEME_CLINICAL_NIGHT); }

    @Test public void renderNightFirst() throws Exception { renderAll("night-", UiKit.THEME_NIGHTFIRST); }

    @Test public void renderNightFirstDay() throws Exception { renderAll("nightd-", UiKit.THEME_NIGHTFIRST_DAY); }

    /** The month-over-month card with a real delta, then with none, in Arabic: the sign has to sit on its number. */
    @Test public void renderMomSigns() throws Exception {
        MainActivity a = open("ar-rEG", UiKit.THEME_DASH, true);
        seed(a);
        seedPrev(a);
        a.tab = 2;
        shot(a, "mom-ar-negative");
        MainActivity b = open("ar-rEG", UiKit.THEME_DASH, true);
        seed(b);
        seedPrevSame(b);
        b.tab = 2;
        shot(b, "mom-ar-zero");
    }

    void renderAll(final String tag, final int theme) throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, theme, true);
            seed(a);
            seedPrev(a);
            workToday(a);
            seedPrayer(a);
            nightToday(a, 0);
            seedTargets(a);
            for (int t = 0; t < 4; t++) {
                a.tab = t;
                a.render();
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
                if (t == 3) shotTall(a, tag + lang + "-tab" + t + "-tall", 4600);
                else shot(a, tag + lang + "-tab" + t);
            }
            // this month with nothing on it yet, over three months of one rhythm: the pattern card the sheet draws
            a.tab = 1;
            a.periodOffset = 0;
            for (int off = -3; off <= -1; off++) { a.periodOffset = off; seedRhythm(a); }
            a.periodOffset = 0;
            Calendar nx = a.periodStart();
            Calendar nxe = a.periodEnd();
            while (!nx.after(nxe)) { a.saveShifts(MainActivity.key(nx), new java.util.ArrayList<int[]>()); nx.add(Calendar.DAY_OF_MONTH, 1); }
            a.render();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            shot(a, tag + lang + "-pattern");
            a.openSettings();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            shot(a, tag + lang + "-settings");

            // the day sheet, over the day it belongs to
            MainActivity b = open(loc, theme);
            seed(b);
            Calendar d = (Calendar) b.today().clone();   // today carries a shift, so the sheet shows its blocks
            b.dayDialog(d);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
            android.app.Dialog dl = org.robolectric.shadows.ShadowDialog.getLatestDialog();
            View screen = b.getWindow().getDecorView();
            int w = screen.getWidth() > 0 ? screen.getWidth() : 1080;
            int h = screen.getHeight() > 0 ? screen.getHeight() : 2200;
            screen.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            screen.layout(0, 0, w, h);
            Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bm);
            screen.draw(cv);
            cv.drawColor(0x88000000);
            View dv = dl.getWindow().getDecorView();
            int dw = (int) (w * 0.92);
            dv.measure(View.MeasureSpec.makeMeasureSpec(dw, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
            int dh = dv.getMeasuredHeight();
            dv.layout(0, 0, dw, dh);
            cv.save();
            cv.translate((w - dw) / 2f, (h - dh) / 2f);
            dv.draw(cv);
            cv.restore();
            FileOutputStream o = new FileOutputStream(new File(outDir(), tag + lang + "-daysheet.png"));
            bm.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("SHOT " + tag + lang + "-daysheet dialogH=" + dh);
        }
    }

    @Test public void renderExtras() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            for (int th : new int[]{0, 1}) {
                String mode = th == 1 ? "light" : "dark";
                MainActivity a = open(loc, th);
                seed(a);
                workToday(a);
                a.tab = 0;
                shot(a, "attendance-" + lang + "-" + mode);
                a.tab = 3;
                a.render();
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
                a.sv.scrollTo(0, 100000);
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
                shot(a, "tools-bottom-" + lang + "-" + mode);
            }
        }
    }

    /** The bottom of Today, to prove the week strip can be scrolled clear of the bar. */
    @Test public void renderTodayBottom() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 1);
            seed(a);
            workToday(a);
            a.tab = 0;
            a.render();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            a.sv.scrollTo(0, 100000);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
            shot(a, "today-bottom-" + lang + "-light");
        }
    }

    /** The day dialog, where attendance is actually marked: draw the screen, dim it, then the dialog on top. */
    @Test public void renderDayDialog() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            for (int th : new int[]{0, 1}) {
                String mode = th == 1 ? "light" : "dark";
                MainActivity a = open(loc, th);
                seed(a);
                Calendar d = (Calendar) a.today().clone();
                d.add(Calendar.DAY_OF_MONTH, -2);
                a.dayDialog(d);
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
                android.app.Dialog dl = org.robolectric.shadows.ShadowDialog.getLatestDialog();
                View screen = a.getWindow().getDecorView();
                int w = screen.getWidth() > 0 ? screen.getWidth() : 1080;
                int h = screen.getHeight() > 0 ? screen.getHeight() : 2200;
                screen.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                screen.layout(0, 0, w, h);
                Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas c = new Canvas(b);
                screen.draw(c);
                c.drawColor(0x88000000);
                View dv = dl.getWindow().getDecorView();
                int dw = (int) (w * 0.92);
                dv.measure(View.MeasureSpec.makeMeasureSpec(dw, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
                int dh = dv.getMeasuredHeight();
                dv.layout(0, 0, dw, dh);
                c.save();
                c.translate((w - dw) / 2f, (h - dh) / 2f);
                dv.draw(c);
                c.restore();
                FileOutputStream o = new FileOutputStream(new File(outDir(), "daydialog-" + lang + "-" + mode + ".png"));
                b.compress(Bitmap.CompressFormat.PNG, 100, o);
                o.close();
                System.out.println("SHOT daydialog-" + lang + "-" + mode + " dialogH=" + dh);
            }
        }
    }

    /** The Look page is the picker: twenty rows, one per look, and the night side of each rides the phone. */
    @Test public void renderThemePicker() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 1);
            seed(a);
            a.openSettings();
            a.settings.page = SettingsScreen.PAGE_LOOK;
            a.render();
            shot(a, "picker-" + lang);
            shotTall(a, "picker-" + lang + "-tall", 3200);
        }
    }

    /**
     * The target card's hospital chips: light, dark and amoled, the second hospital selected so the row has to say
     * which one the fields below edit, and the page scrolled to its end so the bottom edge can be seen against the
     * space the tab bar used to reserve.
     */
    @Test public void renderTargetSwitch() throws Exception {
        int[] themes = {UiKit.THEME_LIGHT, UiKit.THEME_DARK, UiKit.THEME_AMOLED};
        String[] tags = {"light", "dark", "amoled"};
        for (int i = 0; i < themes.length; i++) {
            MainActivity a = open("ar", themes[i], true);
            seed(a);
            seedTargets(a);
            a.openSettings();
            a.settings.page = SettingsScreen.PAGE_ROSTER;
            a.settings.sel = 0;
            a.render();
            shot(a, "target-switch-" + tags[i] + "-ar");
            a.settings.sel = 1;
            a.render();
            shot(a, "target-switch-second-" + tags[i] + "-ar");
        }
    }

    /**
     * The row of his hospitals with one hospital, with three, and with seven so it has to scroll, in light and in
     * dark. The card carries no add of its own: adding a hospital is a program-wide action on the board.
     */
    @Test public void renderTargetSwitchWidths() throws Exception {
        String[][] cases = {{"one", "0"}, {"three", "0,1,2"}, {"seven", "0,1,2,3,4,5,6"}};
        String[] more = {"\u0627\u0644\u0633\u0644\u0627\u0645", "\u0627\u0644\u0646\u0648\u0631",
                "\u0627\u0644\u0645\u0633\u062a\u0642\u0628\u0644", "\u0627\u0644\u0623\u0645\u0644"};
        for (String[] c : cases) {
            for (int th : new int[]{UiKit.THEME_LIGHT, UiKit.THEME_DARK}) {
                MainActivity a = open("ar", th, true);
                seed(a);
                seedTargets(a);
                android.content.SharedPreferences.Editor ed = a.sp.edit().putString("hids", c[1]);
                for (int i = 0; i < more.length; i++)
                    ed.putString("h" + (3 + i), more[i]).putString("he" + (3 + i), "");
                ed.commit();
                a.hidsC = null;
                a.openSettings();
                a.settings.page = SettingsScreen.PAGE_ROSTER;
                a.settings.sel = 0;
                a.render();
                shot(a, "chips-" + c[0] + "-" + (th == UiKit.THEME_LIGHT ? "light" : "dark") + "-ar");
            }
        }
    }

    /** The page scrolled: a card passing under the floating capsule, and the last one coming to rest above it. */
    @Test public void renderTargetSwitchScrolled() throws Exception {
        int[] themes = {UiKit.THEME_LIGHT, UiKit.THEME_DARK, UiKit.THEME_AMOLED};
        String[] tags = {"light", "dark", "amoled"};
        for (int i = 0; i < themes.length; i++) {
            MainActivity a = open("ar", themes[i], true);
            seed(a);
            seedTargets(a);
            a.openSettings();
            a.settings.page = SettingsScreen.PAGE_ROSTER;
            a.settings.sel = 1;
            a.render();
            shotEndAt(a, "target-switch-mid-" + tags[i] + "-ar", 0.55f);
            shotEnd(a, "target-switch-end-" + tags[i] + "-ar");
        }
    }

    /** A tab page at its own end, so the capsule is checked over the ordinary screens as well. */
    @Test public void renderTodayEnd() throws Exception {
        for (int th : new int[]{UiKit.THEME_LIGHT, UiKit.THEME_DARK}) {
            MainActivity a = open("ar", th, true);
            seed(a);
            seedTargets(a);
            a.render();
            shotEndAt(a, "today-mid-" + (th == UiKit.THEME_LIGHT ? "light" : "dark") + "-ar", 0.6f);
            shotEnd(a, "today-end-" + (th == UiKit.THEME_LIGHT ? "light" : "dark") + "-ar");
        }
    }

    /** الإعدادات as the board he approved, plus its four pages. */
    @Test public void renderSettings() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            for (int th : new int[]{0, 1}) {
                String mode = th == 1 ? "light" : "dark";
                MainActivity a = open(loc, th);
                seed(a);
                a.openSettings();
                shot(a, "settings-" + lang + "-" + mode);
            }
        }
        String[] names = {"roster", "alerts", "look", "backup"};
        for (int pg = 1; pg <= 4; pg++) {
            MainActivity a = open("ar-rEG", 1);
            seed(a);
            a.openSettings();
            a.settings.page = pg;
            a.render();
            shot(a, "settings-page-" + names[pg - 1] + "-ar-light");
        }
    }

    /** Narrow phone (360dp), a normal phone and a tablet, so the responsive rules can be seen. */
    /** The states nobody photographs: a month with no roster at all, and a single hospital. */
    /**
     * His exact case from the 4:04 screenshot: two hospitals, targets of 10 and 17 shifts, worked 9 and 5.5.
     * 9 shifts of 12h = 108h against 120h is 90%; 11 shifts of 6h = 66h against 204h is 32%.
     */
    @Test public void renderRingsCase() throws Exception {
        MainActivity a = open("ar", 1);
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new java.util.ArrayList<int[]>()); c.add(Calendar.DAY_OF_MONTH, 1); }
        seedTargets(a);
        Calendar d = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 5; i++) {                       // hospital 0: five day shifts = 60h, as he has worked
            java.util.List<int[]> l = new java.util.ArrayList<>();
            l.add(new int[]{0, 0});
            if (i < 5) l.add(new int[]{0, 1});               // hospital 1: five 12h shifts = 60h
            if (i == 4) l.add(new int[]{5, 1});              // plus one 6h shift = 66h, i.e. 5.5 shifts
            a.saveShifts(a.key(d), l);
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        a.tab = 0;
        shot(a, "case-rings-ar");
        a.openSettings();
        a.settings.page = 1;
        a.render();
        shotTall(a, "case-roster-tall-ar", 3200);
        a.settings.sel = 1;
        a.render();
        shot(a, "case-roster-h2-ar");
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        System.out.println("CASE hd0=" + g.hd[0] + " hh0=" + g.hh[0] + " hd1=" + g.hd[1] + " hh1=" + g.hh[1]
            + " t0=" + a.target(0) + " t1=" + a.target(1)
            + " pct0=" + Attendance.of(a, g, 0).percent() + " pct1=" + Attendance.of(a, g, 1).percent());
    }

    /**
     * The one roster every render is seeded with: his own two targets, 15 shifts at صيدناوي and 17 at الجوي, so
     * two screenshots of the same state can never disagree about the number on them.
     */
    static void seedTargets(MainActivity a) {
        a.sp.edit().putInt("htl_0", 180).putInt("htu_0", 12).putInt("htl_1", 204).putInt("htu_1", 12).commit();
    }

    /** Empties the period on screen, so a case can write exactly the days it needs and nothing else. */
    static void clearPeriod(MainActivity a) {
        Calendar c = (Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) {
            a.saveShifts(a.key(c), new java.util.ArrayList<int[]>());
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    /**
     * The line under the hero figure in the three states it has to say in words: nothing attended yet, exactly on
     * target, and past the target. The third carries his own December - fifteen 12-hour shifts at صيدناوي against a
     * target of fifteen, and twenty-one at الجوي against seventeen - where the old figure printed ٠ and -٤.
     */
    @Test public void renderHeroRemainder() throws Exception {
        {   // nothing attended: the roster runs ahead of today and no day has been worked yet
            MainActivity a = open("ar", UiKit.THEME_LIGHT, true);
            clearPeriod(a);
            seedTargets(a);
            Calendar c = (Calendar) a.today().clone();
            c.add(Calendar.DAY_OF_MONTH, 1);
            while (!c.after(a.periodEnd())) {
                List<int[]> l = new java.util.ArrayList<>();
                a.putShift(a.key(c), l, 0, 0);
                a.saveShifts(a.key(c), l);
                c.add(Calendar.DAY_OF_MONTH, 1);
            }
            a.tab = 0;
            shot(a, "hero-none-ar");
        }
        {   // exactly on target: fifteen 12-hour shifts against a target of fifteen, in a month that has ended
            MainActivity a = open("ar", UiKit.THEME_LIGHT, true);
            a.periodOffset = -1;
            clearPeriod(a);
            a.sp.edit().putInt("htl_0", 180).putInt("htu_0", 12).putInt("htl_1", 0).putInt("htu_1", 12).commit();
            Calendar c = (Calendar) a.periodStart().clone();
            for (int i = 0; i < 15; i++) {
                List<int[]> l = a.shiftsOnL("d_", a.key(c));
                a.putShift(a.key(c), l, 0, 0);
                a.saveShifts(a.key(c), l);
                c.add(Calendar.DAY_OF_MONTH, 1);
            }
            a.tab = 0;
            shot(a, "hero-met-ar");
        }
        {   // past the target, and his December's two targets on one screen
            MainActivity a = open("ar", UiKit.THEME_LIGHT, true);
            a.periodOffset = -1;
            clearPeriod(a);
            seedTargets(a);
            Calendar c = (Calendar) a.periodStart().clone();
            for (int i = 0; i < 15; i++) {          // صيدناوي: fifteen 12-hour shifts, exactly its target
                List<int[]> l = a.shiftsOnL("d_", a.key(c));
                a.putShift(a.key(c), l, 0, 0);
                a.saveShifts(a.key(c), l);
                c.add(Calendar.DAY_OF_MONTH, 1);
            }
            c = (Calendar) a.periodStart().clone();
            c.add(Calendar.DAY_OF_MONTH, 9);
            for (int i = 0; i < 21; i++) {          // الجوي: twenty-one, four past its target of seventeen
                List<int[]> l = a.shiftsOnL("d_", a.key(c));
                a.putShift(a.key(c), l, 0, 1);
                a.saveShifts(a.key(c), l);
                c.add(Calendar.DAY_OF_MONTH, 1);
            }
            a.tab = 0;
            shot(a, "hero-over-ar");
        }
    }

    /** The states that break layouts: a hospital name far longer than the row, and targets in the thousands of hours. */
    /** A day carrying a shift at each hospital: the cell that used to spill out of its own height. */
    @Test public void renderCalendarTwoHospitals() throws Exception {
        MainActivity a = open("ar", UiKit.THEME_LIGHT, true);
        seed(a);
        seedPrayer(a);
        seedTargets(a);
        String k = MainActivity.key(a.today());
        java.util.List<int[]> l = new java.util.ArrayList<>(a.shiftsOnL("d_", k));
        l.add(new int[]{0, 1});
        l.add(new int[]{4, 0});
        a.saveShifts(k, l);
        a.tab = 1;
        shot(a, "cal-two");
    }

    @Test public void renderStress() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 0, true);
            String longName = lang.equals("ar")
                ? "\u0627\u0644\u0645\u0633\u062a\u0634\u0641\u0649 \u0627\u0644\u062c\u0627\u0645\u0639\u064a \u0627\u0644\u062a\u062e\u0635\u0635\u064a \u0644\u0644\u0637\u0648\u0627\u0631\u0626 \u0648\u0627\u0644\u062d\u0631\u0648\u0642 \u0648\u0627\u0644\u062c\u0631\u0627\u062d\u0627\u062a \u0627\u0644\u062f\u0642\u064a\u0642\u0629 \u0628\u0645\u062f\u064a\u0646\u0629 \u0646\u0635\u0631"
                : "University Specialized Hospital for Emergency, Burns and Microsurgery, Nasr City Branch";
            a.sp.edit().putString("h0", longName).putInt("htl_0", 9999).putInt("htl_1", 1200).apply();
            seed(a);
            workToday(a);
            for (int t = 0; t <= 3; t++) { a.tab = t; shot(a, "stress-tab" + t + "-" + lang); }
            a.openSettings();
            shot(a, "stress-settings-" + lang);
            a.settings.page = 1;
            shot(a, "stress-roster-" + lang);
        }
    }

    @Test public void renderEmptyStates() throws Exception {
        for (int theme : new int[]{0, UiKit.THEME_AMOLED}) {
            for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
                String lang = loc.startsWith("ar") ? "ar" : "en";
                String tail = lang + (theme == 0 ? "" : "-amoled");
                MainActivity a = open(loc, theme);
                Calendar c = (Calendar) a.periodStart().clone();
                while (!c.after(a.periodEnd())) {
                    a.saveShifts(a.key(c), new java.util.ArrayList<int[]>());
                    c.add(Calendar.DAY_OF_MONTH, 1);
                }
                for (int t = 0; t <= 3; t++) { a.tab = t; shot(a, "empty-tab" + t + "-" + tail); }
                a.openSettings();
                shot(a, "empty-settings-" + tail);
                a.sp.edit().putString("hids", "0").apply();
                a.tab = 0;
                shot(a, "onehosp-tab0-" + tail);
                a.openSettings();
                shot(a, "onehosp-settings-" + tail);
            }
        }
    }

    @Test public void renderResponsive() throws Exception {
        String[][] sizes = {{"w360dp-h740dp-xhdpi", "narrow"}, {"w411dp-h891dp-xxhdpi", "phone"}, {"w800dp-h1280dp-xhdpi", "tablet"}};
        for (String[] sz : sizes) {
            for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
                String lang = loc.startsWith("ar") ? "ar" : "en";
                MainActivity a = openQ(loc + "-" + sz[0], 0, true);
                seed(a);
                workToday(a);
                a.tab = 0;
                a.render();
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
                shot(a, "size-" + sz[1] + "-today-" + lang);
                a.openSettings();
                shot(a, "size-" + sz[1] + "-settings-" + lang);
            }
        }
    }

    /** Draw the screen, dim it, then draw the newest dialog on top of it. */
    static void dialogShot(MainActivity a, String name) throws Exception {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        android.app.Dialog dl = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        View screen = a.getWindow().getDecorView();
        int w = screen.getWidth() > 0 ? screen.getWidth() : 1080;
        int h = screen.getHeight() > 0 ? screen.getHeight() : 2200;
        screen.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        screen.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        screen.draw(c);
        c.drawColor(0x88000000);
        View dv = dl.getWindow().getDecorView();
        int dw = (int) (w * 0.92);
        dv.measure(View.MeasureSpec.makeMeasureSpec(dw, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        int dh = dv.getMeasuredHeight();
        dv.layout(0, 0, dw, dh);
        c.save();
        c.translate((w - dw) / 2f, (h - dh) / 2f);
        dv.draw(c);
        c.restore();
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " h=" + dh);
    }

    static android.widget.TextView findButton(View v, String text) {
        if (v instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) v).getText();
            if (t != null && t.toString().trim().startsWith(text)) return (android.widget.TextView) v;
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.TextView r = findButton(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    static void edits(View v, java.util.List<android.widget.EditText> out) {
        if (v instanceof android.widget.EditText) { out.add((android.widget.EditText) v); return; }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) edits(g.getChildAt(i), out);
        }
    }

    /**
     * The target sheet has one field, the count, and the 12/18/24 chips beside it. Decision 12 (Beta 1): a chip
     * never rewrites the count. This test used to pin the hours field and 17 turning into 8.5 on the 24 chip; that
     * behaviour was replaced on purpose, and the hours field is gone.
     */
    @Test public void targetCountStaysAcrossUnits() throws Exception {
        MainActivity a = open("en-rUS", 1, true);
        seed(a);
        a.targetDialog(0);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        android.app.Dialog dl = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        View root = dl.getWindow().getDecorView();
        java.util.List<android.widget.EditText> eds = new java.util.ArrayList<>();
        edits(root, eds);
        assertEquals("one field: the count", 1, eds.size());
        android.widget.EditText shifts = eds.get(0);
        shifts.setText("17");
        for (String u : new String[]{"24", "18", "12"}) {
            android.widget.TextView p = findButton(root, u);
            assertNotNull(u, p);
            p.performClick();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200));
            assertEquals("after " + u, "17", shifts.getText().toString());
        }
        dialogShot(a, "target-linked-en-light");
    }

    /** The repeating-pattern dialog: the normal apply button and, under it, "fill empty days only". */
    @Test public void renderPattern() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 1);
            seed(a);
            a.qk.patternDialog();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
            android.app.Dialog dl = org.robolectric.shadows.ShadowDialog.getLatestDialog();
            View screen = a.getWindow().getDecorView();
            int w = screen.getWidth() > 0 ? screen.getWidth() : 1080;
            int h = screen.getHeight() > 0 ? screen.getHeight() : 2200;
            screen.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            screen.layout(0, 0, w, h);
            Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(b);
            screen.draw(c);
            c.drawColor(0x88000000);
            View dv = dl.getWindow().getDecorView();
            int dw = (int) (w * 0.92);
            dv.measure(View.MeasureSpec.makeMeasureSpec(dw, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
            int dh = dv.getMeasuredHeight();
            dv.layout(0, 0, dw, dh);
            c.save();
            c.translate((w - dw) / 2f, (h - dh) / 2f);
            dv.draw(c);
            c.restore();
            FileOutputStream o = new FileOutputStream(new File(outDir(), "pattern-" + lang + ".png"));
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("SHOT pattern-" + lang + " dialogH=" + dh);
        }
    }

    // ---------- 4.4.4: the prayer times, the nap, the updater, the learned pattern ----------

    /** A month of prayer times in the shape the source gives them, for the month on screen. */
    static void seedPrayer(MainActivity a) {
        java.util.LinkedHashMap<String, String[]> m = new java.util.LinkedHashMap<>();
        Calendar c = (Calendar) a.today().clone();
        c.set(Calendar.DAY_OF_MONTH, 1);
        int days = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int i = 0; i < days; i++, c.add(Calendar.DAY_OF_MONTH, 1))
            m.put(PrayerCache.key(c), new String[]{"05:0" + (i % 10), "11:59", "15:0" + (i % 10), "17:3" + (i % 10), "19:0" + (i % 10)});
        PrayerCache.save(a.sp, Sync.monthKey(a.today()), m);
    }

    /** Today holds a night shift with a nap when nap >= 0, so the nap card has a shift to belong to. */
    static void nightToday(MainActivity a, int nap) {
        String tk = a.key(a.today());
        List<int[]> tl = a.shiftsOnL("d_", tk);
        tl.clear();
        tl.add(new int[]{1, 0, 0, nap});
        a.saveShifts(tk, tl);
    }

    /** The whole window, drawn after scrolling, so a card below the fold can be looked at. */
    /** The bottom of the page: laid out first, then scrolled as far as it goes, so the last card is where it rests. */
    static void shotEnd(MainActivity a, String name) throws Exception {
        shotEndAt(a, name, 1f);
    }

    /** A point on the way down: 0.5 is the middle of the scroll range. */
    static void shotEndAt(MainActivity a, String name, float f) throws Exception {
        a.tabBar.setSelected(a.tab, false);
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        int end = 0;
        if (a.sv != null && a.sv.getChildCount() > 0) {
            end = Math.max(0, a.sv.getChildAt(0).getHeight() - a.sv.getHeight());
            a.sv.scrollTo(0, Math.round(end * f));
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(500));
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            v.layout(0, 0, w, h);
        }
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + w + "x" + h + " end=" + end + " at=" + a.sv.getScrollY());
    }

    static void shotAt(MainActivity a, String name, int scrollY) throws Exception {
        a.tabBar.setSelected(a.tab, false);
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        if (a.sv != null) {
            a.sv.scrollTo(0, scrollY);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(500));
        }
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        int h = v.getHeight() > 0 ? v.getHeight() : 2200;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + w + "x" + h);
    }

    /** The prayer card and the nap card, in both languages and all three themes. */
    @Test public void renderPrayerAndNap() throws Exception {
        String[] locs = {"ar-rEG", "en-rUS"};
        int[] themes = {0, 1, UiKit.THEME_AMOLED};
        String[] names = {"dark", "light", "amoled"};
        for (int li = 0; li < locs.length; li++) {
            String lang = li == 0 ? "ar" : "en";
            for (int ti = 0; ti < themes.length; ti++) {
                MainActivity a = open(locs[li], themes[ti]);
                seed(a);
                seedPrayer(a);
                nightToday(a, 1);
                a.tab = 0;
                shotAt(a, "prayer-" + lang + "-" + names[ti], 0);
                shotAt(a, "nap-" + lang + "-" + names[ti], 700);
            }
        }
    }

    /** No times saved, and a check that could not reach the network: the two quiet states. */
    @Test public void renderPrayerEmptyAndOffline() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 1);
            seed(a);
            a.sp.edit().putBoolean(Sync.A_ERR, true).putLong(Sync.A_AT, System.currentTimeMillis()).commit();
            a.tab = 0;
            shot(a, "prayer-empty-" + lang);
            a.openSettings();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            shotAt(a, "updates-offline-" + lang, 100000);
        }
    }

    /** The updates card: an update waiting with its note, then the same card with nothing to do. */
    @Test public void renderUpdatesCard() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 1);
            seed(a);
            a.sp.edit()
                .putBoolean(Sync.A_ERR, false)
                .putBoolean(Sync.A_FOUND, true)
                .putLong(Sync.A_AT, System.currentTimeMillis())
                .putString(Sync.A_TAG, "v4.4.5")
                .putString(Sync.A_NAME, "Shiftaty 4.4.5")
                .putString(Sync.A_BODY, "\u0645\u0627 \u062a\u063a\u064a\u0631\n\u0661. \u0643\u0634\u0648\u0641\u0627\u062a \u0623\u0635\u062d\u0627\u0628\u0643\n\u0662. \u062b\u064a\u0645\u0627\u062a \u0625\u0636\u0627\u0641\u064a\u0629")
                .putString(Sync.A_APK, "https://example.test/x.apk")
                .putString(Sync.A_PAGE, "https://example.test/page")
                .putLong(Sync.A_SIZE, 824591).commit();
            a.openSettings();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            shotAt(a, "updates-found-" + lang, 100000);
            a.sp.edit().putBoolean(Sync.A_FOUND, false).putString(Sync.A_TAG, "").commit();
            shotAt(a, "updates-latest-" + lang, 100000);
        }
    }

    /** The day dialog on a night shift: the three nap choices under the attendance marks. */
    @Test public void renderNapDialog() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 0);
            seed(a);
            nightToday(a, 0);
            a.dayDialog(a.today());
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            dialogShot(a, "nap-dialog-" + lang);
        }
    }

    /** Three months of roster and an empty month: the pattern sheet the calendar offers at the start of a month. */
    @Test public void renderPatternSheet() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            for (int th : new int[]{0, 1}) {
                String mode = th == 1 ? "light" : "dark";
                MainActivity a = open(loc, th);
                String mk = Sync.monthKey(a.today());
                String[] w = PatternLearn.window(mk);
                int[] cycle = {0, 1, 3, 1, 0};
                Calendar c = PatternLearn.cal(w[0]);
                int n = PatternLearn.daysBetween(w[0], w[1]);
                for (int i = 0; i <= n; i++, c.add(Calendar.DAY_OF_MONTH, 1)) {
                    String k = a.key(c);
                    int slot = i % cycle.length;
                    List<int[]> l = a.shiftsOnL("d_", k);
                    l.clear();
                    a.putShift(k, l, cycle[slot], cycle[slot] == 3 ? 0 : (slot == 0 || slot == 3 ? 0 : 1));
                    a.saveShifts(k, l);
                }
                a.tab = 1;
                shot(a, "pattern-sheet-" + lang + "-" + mode);
            }
        }
    }

    /** The look page lists the whole theme table, and every row in it has to draw a screen, not just a swatch. */
    @Test public void renderThemeTable() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 0);
            seed(a);
            a.openSettings();
            a.settings.page = SettingsScreen.PAGE_LOOK;
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            shotAt(a, "themes-" + lang, 0);
            a.settingsOpen = false;
            a.tab = 0;
            for (int t = 0; t < UiKit.themeCount(); t++) {
                a.themeLive(t);
                a.tab = 0;
                shot(a, "theme-" + t + "-" + lang);
            }
        }
    }

    /**
     * The day screen in one theme and one language. The three alternative layouts this used to switch between are
     * gone: only the panel ships, so there is nothing to switch.
     */
    static void panelShot(int theme, String loc, String name) throws Exception {
        {
            MainActivity a = open(loc, theme, true);
            seed(a);
            seedPrayer(a);
            seedTargets(a);
            nightToday(a, -1);
            {
                // the panel is where the attendance chips live, and a selected one is the state he reported as
                // unreadable in dark mode: the render carries one so the label can be checked in pixels
                String tk = a.key(a.today());
                List<int[]> tl = a.shiftsOnL("d_", tk);
                if (!tl.isEmpty()) {
                    int[] s0 = tl.get(0);
                    tl.set(0, new int[]{s0[0], s0[1], ShiftStore.ST_EARLY, s0.length > 3 ? s0[3] : -1});
                    a.saveShifts(tk, tl);
                }
            }
            a.tab = 0;
            shot(a, name);
        }
    }

    /** The day screen as the app now draws it, in the four states he checks: both languages, both sides. */
    @Test public void renderAppStates() throws Exception {
        for (String loc : new String[]{"ar", "en"})
            for (int th : new int[]{UiKit.THEME_LIGHT, UiKit.THEME_DARK}) {
                MainActivity a = open(loc, th, true);
                seed(a);
                seedPrayer(a);
                seedTargets(a);
                nightToday(a, -1);
                a.tab = 0;
                shot(a, "app-" + loc + (th == UiKit.THEME_DARK ? "-dark" : "-light"));
            }
    }

    @Test public void renderPanelAr() throws Exception { panelShot(UiKit.THEME_LIGHT, "ar", "panel-ar"); }
    @Test public void renderPanelEn() throws Exception { panelShot(UiKit.THEME_LIGHT, "en", "panel-en"); }
    @Test public void renderPanelDarkAr() throws Exception { panelShot(UiKit.THEME_DARK, "ar", "panel-dark-ar"); }
    @Test public void renderPanelDarkEn() throws Exception { panelShot(UiKit.THEME_DARK, "en", "panel-dark-en"); }

    /** The shift that has actually begun at this hour: a day shift inside the working day, else the night. */
    static int startedKind() {
        Calendar now = Calendar.getInstance();
        int m = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        if (m >= ShiftStore.START_MIN[0] && m < ShiftStore.END_MIN[0]) return 0;
        return 1;
    }

    /** The day that shift belongs to: tonight's after eight, yesterday's night before the day starts. */
    static Calendar startedDay(MainActivity a) {
        Calendar now = Calendar.getInstance();
        int m = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        Calendar d = (Calendar) a.today().clone();
        if (startedKind() == 1 && m < ShiftStore.START_MIN[1]) d.add(Calendar.DAY_OF_MONTH, -1);
        return d;
    }

    static void seedOne(MainActivity a, Calendar day, int kind) {
        String k = a.key(day);
        List<int[]> l = a.shiftsOnL("d_", k);
        a.putShift(k, l, kind, 0);
        a.saveShifts(k, l);
    }

    /**
     * The answer flag, seen. A shift that has begun and that nobody has answered says «مش متأكد» and leaves
     * «في الميعاد» unlit; the same shift answered «في الميعاد» drops the word and lights the chip. The day sheet says
     * the same thing about a past shift, and says nothing about a day that has not happened.
     */
    @Test public void renderUnknownAnswer() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, UiKit.THEME_INK, true);
            seed(a);
            Calendar day = startedDay(a);
            int kind = startedKind();
            a.saveShifts(a.key(day), new java.util.ArrayList<int[]>());   // one shift on the day, the one that has begun
            seedOne(a, day, kind);
            shot(a, "unknown-" + lang);
            a.qk.clearStatus(day, a.key(day), kind, 0);
            shot(a, "answered-" + lang);
            // the day sheet, on a day that has passed and holds a shift nobody answered
            Calendar y = (Calendar) a.today().clone();
            y.add(Calendar.DAY_OF_MONTH, -1);
            a.saveShifts(a.key(y), new java.util.ArrayList<int[]>());
            seedOne(a, y, 0);
            a.dayDialog(y);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            android.app.AlertDialog dlg = null;
            for (android.app.Dialog d : org.robolectric.shadows.ShadowDialog.getShownDialogs())
                if (d instanceof android.app.AlertDialog) dlg = (android.app.AlertDialog) d;
            if (dlg != null) shotDialog(dlg, "unknown-day-" + lang);
        }
    }
}
