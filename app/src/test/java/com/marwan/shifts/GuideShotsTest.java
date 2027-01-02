package com.marwan.shifts;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

/** The screens the how-to video shows, with made-up hospitals, and where every word on them sits. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class GuideShotsTest {
    static final String H0 = "مستشفى النور", H1 = "مستشفى السلام";

    @Before public void pin() { TestClock.pin(TestClock.local(2027, Calendar.JANUARY, 18, 10, 30)); }
    @After public void real() { TestClock.real(); }

    static void idle(int s) { Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(s)); }

    static MainActivity one(int fam, int mode) { return app(fam, mode, 1); }
    static MainActivity two() { return app(0, 1, 2); }

    static MainActivity app(int fam, int mode, int hosps) {
        MainActivity a = ShotTest.openLook("ar-rEG", fam, mode);
        ShotTest.seedPrayer(a);
        ShotTest.seedTargets(a);
        a.sp.edit().putString("hids", hosps == 2 ? "0,1" : "0").putString("h0", H0).putString("h1", H1)
                .putString("he0", "").putString("he1", "").putString("hsl_0", hosps == 2 ? "12/1" : "15/1")
                .putString("hsl_1", "8/1").commit();
        a.hidsC = null;
        String[] m = hosps == 2
                ? new String[]{"D0", "N1", "", "D0", "D0", "N1", "", "D0", "N0", "", "D1", "D0", "N1", "", "D0", "D1", "",
                    "D0", "N1", "", "D0", "", "N0", "", "D1", "D0", "", "N1", "", "D0", ""}
                : new String[]{"D0", "N0", "", "", "D0", "N0", "", "", "D0", "N0", "", "", "D0", "N0", "", "", "",
                    "D0", "N0", "", "", "D0", "N0", "", "", "D0", "N0", "", "", "D0", ""};
        fill(a, a.periodStart(), m, true);
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), -1);
        fill(a, ps, m, false);
        return a;
    }

    static void fill(MainActivity a, Calendar from, String[] m, boolean marks) {
        Calendar c = (Calendar) from.clone(), end = PeriodCalc.end(from);
        for (int i = 0; i < m.length && !c.after(end); i++, c.add(Calendar.DAY_OF_MONTH, 1)) {
            List<int[]> l = new ArrayList<>();
            if (!m[i].isEmpty()) {
                int st = !marks ? 0 : i == 4 ? ShiftStore.ST_LATE : i == 8 ? ShiftStore.ST_EARLY : i == 12 ? ShiftStore.ST_LEAVE : 0;
                l.add(new int[]{m[i].charAt(0) == 'D' ? 0 : 1, m[i].charAt(1) - '0', st});
            }
            a.saveShifts(MainActivity.key(c), l);
        }
    }

    static Calendar jan(int d) { Calendar c = Calendar.getInstance(); c.clear(); c.set(2027, Calendar.JANUARY, d); return c; }

    static View find(View v, String text) {
        if (v.getVisibility() != View.VISIBLE) return null;
        CharSequence t = v instanceof TextView ? ((TextView) v).getText() : null;
        if (t != null && t.toString().contains(text)) return v;
        if (v.getContentDescription() != null && v.getContentDescription().toString().contains(text)) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { View r = find(g.getChildAt(i), text); if (r != null) return r; }
        }
        return null;
    }

    static boolean tap(View root, String text) {
        View v = find(root, text);
        while (v != null && !v.hasOnClickListeners()) v = v.getParent() instanceof View ? (View) v.getParent() : null;
        if (v == null) { System.out.println("NOTAP " + text); return false; }
        v.performClick();
        idle(2);
        return true;
    }

    static void lay(View v, int w, int h, int hm) {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, hm));
        v.layout(0, 0, w, hm == View.MeasureSpec.EXACTLY ? h : v.getMeasuredHeight());
    }

    static void scroll(View root, String text) {
        if (text == null) { ScrollView t = ShotTest.findScroll(root); if (t != null) t.scrollTo(0, 0); return; }
        View v = find(root, text);
        if (v == null) { System.out.println("NOSCROLL " + text); return; }
        View p = v;
        int y = 0;
        while (p.getParent() instanceof View) {
            y += p.getTop();
            p = (View) p.getParent();
            if (p instanceof ScrollView) { p.scrollTo(0, Math.max(0, y - p.getHeight() / 4)); return; }
        }
    }

    static void words(View v, int ox, int oy, int H, StringBuilder sb) {
        if (v.getVisibility() != View.VISIBLE) return;
        int x = ox + v.getLeft() - 0, y = oy + v.getTop();
        String s = v instanceof TextView ? ((TextView) v).getText().toString() : "";
        if (s.length() == 0 && v.getContentDescription() != null) s = v.getContentDescription().toString();
        if (s.length() == 0 && v instanceof EditText) s = "[field]";
        if (s.length() > 0 && y + v.getHeight() > 0 && y < H)
            sb.append(x).append('\t').append(y).append('\t').append(x + v.getWidth()).append('\t').append(y + v.getHeight())
                    .append('\t').append(s.replace('\n', ' ').replace('\t', ' ')).append('\n');
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) words(g.getChildAt(i), x - v.getScrollX(), y - v.getScrollY(), H, sb);
        }
    }

    static void save(Bitmap b, String name, StringBuilder sb) throws Exception {
        FileOutputStream o = new FileOutputStream(new File(ShotTest.outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(new File(ShotTest.outDir(), name + ".txt")), "UTF-8");
        w.write(b.getWidth() + "\t" + b.getHeight() + "\n" + sb);
        w.close();
        System.out.println("SHOT " + name);
    }

    static int W(MainActivity a) { return a.getResources().getDisplayMetrics().widthPixels; }
    static int H(MainActivity a) { return a.getResources().getDisplayMetrics().heightPixels; }

    static void page(MainActivity a, String name, String at) throws Exception {
        a.tabBar.setSelected(a.tab, false);
        a.render();
        idle(3);
        still(a.getWindow().getDecorView(), W(a), H(a), name, at);
    }

    static void still(View v, int w, int h, String name, String at) throws Exception {
        lay(v, w, h, View.MeasureSpec.EXACTLY);
        scroll(v, at);
        idle(1);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        StringBuilder sb = new StringBuilder();
        words(v, 0, 0, h, sb);
        save(b, name, sb);
    }

    static View top() { return ShadowDialog.getLatestDialog().getWindow().getDecorView(); }

    static void sheet(MainActivity a, String name, String at) throws Exception {
        idle(2);
        int w = W(a), h = H(a);
        View s = a.getWindow().getDecorView();
        lay(s, w, h, View.MeasureSpec.EXACTLY);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        s.draw(c);
        c.drawColor(0x99000000);
        Dialog dl = ShadowDialog.getLatestDialog();
        View d = dl.getWindow().getDecorView();
        boolean low = (dl.getWindow().getAttributes().gravity & Gravity.BOTTOM) == Gravity.BOTTOM;
        int dw = dl.getWindow().getAttributes().width;
        if (dw <= 0 || dw > w) dw = low ? w : (int) (w * 0.92f);
        lay(d, dw, h - a.dp(40), View.MeasureSpec.AT_MOST);
        scroll(d, at);
        int x = (w - dw) / 2, y = low || d.getMeasuredHeight() > h * 0.9 ? h - d.getMeasuredHeight() : (h - d.getMeasuredHeight()) / 2;
        c.translate(x, y);
        d.draw(c);
        StringBuilder sb = new StringBuilder();
        words(d, x, y, h, sb);
        save(b, name, sb);
    }

    // ---- first run ----
    @Test public void steps() throws Exception {
        MainActivity a = ShotTest.openLook("ar-rEG", 0, 1);
        a.sp.edit().putString("hids", "").commit();
        a.hidsC = null; a.tab = 0;
        page(a, "g01_steps", null);
    }
    static MainActivity setup(int step) throws Exception {
        MainActivity a = ShotTest.openLook("ar-rEG", 0, 1);
        a.sp.edit().putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, step)
                .putString("hids", "").remove("h0").remove("h1").remove("h2").remove("he0").remove("he1").remove("he2").commit();
        if (step > 1) a.sp.edit().putString("hids", "0").putString("h0", H0).putInt("htu_0", 12)
                .putInt("hc_0", MainActivity.PALETTE[0]).putString("hsl_0", "15/1").commit();
        a.hidsC = null;
        if (step == 2) {
            String[] m = new String[31];
            java.util.Arrays.fill(m, "");
            for (int i = 0; i + 1 < 14; i += 4) { m[i] = "D0"; m[i + 1] = "N0"; }
            fill(a, a.periodStart(), m, false);
        }
        a.setupPage = null; a.tab = 0;
        a.render(); idle(3);
        return a;
    }
    @Test public void setupHospital() throws Exception {
        MainActivity a = setup(1);
        View v = a.getWindow().getDecorView();
        List<EditText> f = FirstRunFlowTest.fields(v);
        if (f.size() > 0) f.get(0).setText(H0);
        if (f.size() > 1) f.get(f.size() - 1).setText("15");
        idle(1);
        still(v, W(a), H(a), "g02_hosp", null);
        still(v, W(a), H(a), "g02b_hosp", Loc.s(R.string.setup_add_hosp));
    }
    @Test public void setupRoster() throws Exception { MainActivity a = setup(2); still(a.getWindow().getDecorView(), W(a), H(a), "g03_roster", null); }
    @Test public void setupAlerts() throws Exception { MainActivity a = setup(3); still(a.getWindow().getDecorView(), W(a), H(a), "g04_alerts", null); }

    // ---- today ----
    @Test public void todayOne() throws Exception {
        MainActivity a = one(0, 1); a.tab = 0;
        page(a, "g05_today", null);
        page(a, "g05b_today", Loc.s(R.string.tools_quran));
        a.numberDetail(0);
        sheet(a, "g05c_detail", null);
    }
    @Test public void todayTwo() throws Exception { MainActivity a = two(); a.tab = 0; page(a, "g06_today2", null); }

    // ---- calendar ----
    @Test public void calendar() throws Exception {
        MainActivity a = one(0, 1); a.tab = 1;
        page(a, "g07_cal", null);
        MainActivity b = two(); b.tab = 1;
        page(b, "g07b_cal2", null);
    }
    @Test public void emptyMonthFilling() throws Exception {
        MainActivity a = one(0, 1); a.tab = 1;
        fill(a, a.periodStart(), new String[31], false, true);
        page(a, "g08_cal0", null);
        a.quickEntry(jan(1));
        sheet(a, "g08b_quick", null);
        String[] m = new String[31];
        java.util.Arrays.fill(m, "");
        String[] w = {"D0", "N0", "", "", "D0", "N0"};
        System.arraycopy(w, 0, m, 0, 2);
        Dlg.dismissAll();
        fill(a, a.periodStart(), m, false);
        page(a, "g08c_cal2", null);
        System.arraycopy(w, 0, m, 0, 6);
        fill(a, a.periodStart(), m, false);
        page(a, "g08d_cal6", null);
    }
    static void fill(MainActivity a, Calendar from, String[] m, boolean marks, boolean blank) {
        java.util.Arrays.fill(m, "");
        fill(a, from, m, marks);
    }
    @Test public void select() throws Exception {
        MainActivity a = one(0, 1); a.tab = 1;
        a.selMode = true;
        for (int d : new int[]{20, 21, 24, 25}) a.selected.add(MainActivity.key(jan(d)));
        page(a, "g09_select", null);
        a.bulkDialog();
        sheet(a, "g09b_bulk", null);
    }
    @Test public void copyPrev() throws Exception {
        MainActivity a = one(0, 1); a.tab = 1;
        String[] m = new String[31];
        fill(a, a.periodStart(), m, false, true);
        page(a, "g10_x", null);
        new CopyPrev(a).show();
        idle(3);
        page(a, "g10_copyprev", null);
        if (ShadowDialog.getLatestDialog() != null) sheet(a, "g10b_copyprev", null);
    }
    @Test public void pattern() throws Exception { MainActivity a = one(0, 1); a.tab = 3; a.render(); a.qk.patternDialog(); sheet(a, "g11_pattern", null); }
    @Test public void search() throws Exception {
        MainActivity a = one(0, 1); a.tab = 1; a.render(); idle(2);
        tap(a.getWindow().getDecorView(), Loc.s(R.string.search_title));
        List<EditText> f = FirstRunFlowTest.fields(top());
        if (f.size() > 0) f.get(0).setText("النور");
        for (int i = 0; i < 4; i++) { TestWait.settle(); idle(2); }
        sheet(a, "g12_search", null);
    }
    @Test public void photoRow() throws Exception { MainActivity a = one(0, 1); a.tab = 1; page(a, "g12b_photo", Loc.s(R.string.photo_short)); }

    // ---- a day ----
    @Test public void day() throws Exception {
        MainActivity a = one(0, 1); a.tab = 1; a.render();
        a.dayDialog(jan(18));
        sheet(a, "g13_day", null);
    }
    @Test public void leave() throws Exception {
        MainActivity a = one(0, 1); a.tab = 1; a.render();
        a.dayDialog(jan(13));
        sheet(a, "g14_leave", null);
        tap(top(), Loc.s(R.string.leave_deduct_target));
        sheet(a, "g14b_leave", null);
    }
    @Test public void clash() throws Exception {
        MainActivity a = two(); a.tab = 1;
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{0, 0, 0}); l.add(new int[]{6, 1, 0});
        a.saveShifts(MainActivity.key(jan(21)), l);
        page(a, "g15_clash", null);
        a.dayDialog(jan(21));
        sheet(a, "g15b_clash", null);
    }

    // ---- alerts ----
    @Test public void alerts() throws Exception {
        MainActivity a = one(0, 1);
        a.setLeadList(new int[]{720, 60});
        a.sp.edit().putBoolean("remind", true).commit();
        a.openSettings(); a.settings.page = SettingsScreen.PAGE_ALERTS;
        page(a, "g16_alerts", null);
        page(a, "g16b_alerts", Loc.s(R.string.try_alert));
        a.settings.showLeadPicker(() -> { });
        sheet(a, "g16c_picker", null);
    }
    @Test public void alarm() throws Exception {
        one(0, 1);
        android.app.Activity r = Robolectric.buildActivity(AlarmActivity.class, AlarmActivity.ring(RuntimeEnvironment.getApplication(), 1,
                "الشيفت بعد ساعة", "داي · " + H0 + " · ٨ صباحًا")).setup().get();
        idle(2);
        still(r.getWindow().getDecorView(), 1233, 2673, "g17_alarm", null);
    }
    @Test public void nap() throws Exception {
        TestClock.pin(TestClock.local(2027, Calendar.JANUARY, 18, 20, 40));
        MainActivity a = one(0, 1); a.tab = 0;
        ShotTest.nightToday(a, -1);
        page(a, "g18_nap", null);
        ShotTest.nightToday(a, 0);
        page(a, "g18b_nap", null);
    }

    // ---- wishes ----
    static void wishes(MainActivity a) {
        int[][] w = {{2, 0}, {3, 1}, {6, 0}, {7, 1}, {18, 0}, {19, 1}, {22, 0}, {23, 1}, {27, 0}, {28, 1}};
        for (int[] x : w) { List<int[]> l = new ArrayList<>(); l.add(new int[]{x[1], 0, 0, 0}); a.db().putRaw("r_" + MainActivity.key(jan(x[0])), ShiftStore.encode(l)); }
    }
    @Test public void wishesPage() throws Exception {
        MainActivity a = one(0, 1); a.tab = 1; wishes(a); a.reqMode = true;
        page(a, "g19_wish", null);
        a.reqMode = false; a.tab = 3; a.render();
        a.ex.compareDialog();
        sheet(a, "g19b_compare", null);
    }

    // ---- statistics and tools ----
    @Test public void stats() throws Exception {
        MainActivity a = one(0, 1); a.tab = 2;
        page(a, "g20_stats", null);
        page(a, "g20b_stats", Loc.s(R.string.stat_rest));
        page(a, "g20c_stats", Loc.s(R.string.s212));
    }
    @Test public void tools() throws Exception {
        MainActivity a = one(0, 1); a.tab = 3;
        page(a, "g21_tools", null);
        page(a, "g21b_tools", Loc.s(R.string.tools_g_app));
    }
    @Test public void copy() throws Exception { MainActivity a = one(0, 1); a.tab = 3; a.render(); a.ex.copyDialog(); sheet(a, "g22_copy", null); }
    @Test public void swaps() throws Exception {
        MainActivity a = one(0, 1); a.tab = 3;
        a.sp.edit().putString("swaps", "[[0,\"" + MainActivity.key(jan(9)) + "\",\"أحمد\",\"نايت\"],[1,\"" + MainActivity.key(jan(14)) + "\",\"سارة\",\"\"]]").commit();
        a.render(); a.ex.swapsDialog(); sheet(a, "g23_swaps", null);
    }
    @Test public void earnings() throws Exception {
        MainActivity a = one(0, 1); a.tab = 3;
        a.sp.edit().putString("htype_0", DataLayer.PAY_SHIFT).putString("rate", "400").putString("rate_0", "400").commit();
        a.render(); a.ex.earningsDialog(); sheet(a, "g24_earn", null);
    }
    @Test public void leaveTotal() throws Exception {
        MainActivity a = one(0, 1); a.tab = 3; a.sp.edit().putInt("leaveTotal", 21).commit();
        a.render(); a.ex.leaveDialog(); sheet(a, "g25_leave", null);
    }
    @Test public void review() throws Exception { MainActivity a = one(0, 1); a.tab = 3; a.render(); a.monthReview(); sheet(a, "g26_review", null); }
    @Test public void export() throws Exception {
        MainActivity a = one(0, 1); a.tab = 3; a.render(); a.resetPick(); a.exportDialog(); sheet(a, "g27_export", null);
        Bitmap bm = Bitmap.createBitmap(1754, 1240, Bitmap.Config.ARGB_8888);
        a.drawRoster(new Canvas(bm), 1754, 1240, true);
        save(bm, "g27b_page", new StringBuilder());
    }
    @Test public void story() throws Exception { MainActivity a = one(0, 1); a.tab = 3; a.render(); a.ex.storyDialog(); sheet(a, "g28_story", null); }
    @Test public void check() throws Exception { MainActivity a = one(0, 1); a.tab = 3; a.render(); a.dataCheck(); sheet(a, "g29_check", null); }
    @Test public void share() throws Exception { MainActivity a = one(0, 1); a.tab = 3; a.render(); new ShareApp(a).open(); sheet(a, "g30_share", null); }

    // ---- settings ----
    @Test public void settings() throws Exception {
        MainActivity a = one(0, 1);
        a.openSettings(); a.settings.page = SettingsScreen.PAGE_BOARD;
        page(a, "g31_board", null);
        page(a, "g31b_board", Loc.s(R.string.report_title));
        a.settings.page = SettingsScreen.PAGE_ROSTER;
        page(a, "g32_roster", null);
        page(a, "g32b_cycle", Loc.s(R.string.sb_cycle));
        page(a, "g32c_times", Loc.s(R.string.shift_times));
        a.settings.page = SettingsScreen.PAGE_LOOK;
        page(a, "g33_look", null);
        a.settings.page = SettingsScreen.PAGE_BACKUP;
        page(a, "g34_backup", null);
        page(a, "g34b_lock", Loc.s(R.string.lock_row));
    }
    @Test public void hospitalSheet() throws Exception {
        MainActivity a = one(0, 1);
        a.openSettings(); a.settings.page = SettingsScreen.PAGE_ROSTER; a.render();
        a.settings.editHospital(0);
        sheet(a, "g35_edit", null);
        sheet(a, "g35b_edit", Loc.s(R.string.track_two_tracks));
    }
    @Test public void rosters() throws Exception {
        MainActivity a = two(); a.tab = 1; a.render();
        a.rosterMenu(); sheet(a, "g36_rosters", null);
        Dlg.dismissAll();
        a.newRoster(); sheet(a, "g36b_new", null);
    }
    @Test public void fourHospitals() throws Exception {
        MainActivity a = two();
        a.sp.edit().putString("hids", "0,1,2,3").putString("h2", "مستشفى الأمل").putString("h3", "مستشفى الحياة")
                .putString("he2", "").putString("he3", "").putInt("htu_2", 12).putInt("htu_3", 12)
                .putString("hsl_2", "6/1").putString("hsl_3", "4/1").commit();
        a.hidsC = null;
        a.openSettings(); a.settings.page = SettingsScreen.PAGE_ROSTER;
        page(a, "g42_four", null);
    }
    @Test public void looks() throws Exception {
        for (int f = 0; f < 6; f++) { MainActivity a = one(f, f == 4 || f == 1 ? 2 : 1); a.tab = 0; page(a, "g37_theme" + f, null); }
        MainActivity d = one(0, 2); d.tab = 0; page(d, "g37_dark", null);
    }
    @Test public void faith() throws Exception {
        MainActivity a = one(0, 1); new QuranReader(a).open(); sheet(a, "g38_quran", null);
        MainActivity b = one(0, 1); AzkarReader r = new AzkarReader(b);
        b.sp.edit().putString(Azkar.POS_KEY, Azkar.store(1, 0)).commit(); r.open(); sheet(b, "g38b_azkar", null);
        MainActivity c = one(0, 1); c.render(); new Tasbih(c).open(); sheet(c, "g38c_tasbih", null);
    }
    @Test public void lock() throws Exception {
        MainActivity c = one(0, 1);
        java.lang.reflect.Method gate = AppLock.class.getDeclaredMethod("buildGate");
        gate.setAccessible(true); gate.invoke(c.lock); idle(2);
        still(c.getWindow().getDecorView(), W(c), H(c), "g39_lock", null);
    }
    @Test public void update() throws Exception {
        MainActivity a = one(0, 1); a.tab = 0; a.render();
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v5.1.0").commit();
        Dlg.dismissAll(); UpdateDialog.maybeShow(a); sheet(a, "g40_update", null);
    }
    @Test public void widget() throws Exception {
        MainActivity a = one(0, 1);
        int w = a.dp(330), h = a.dp(185);
        android.widget.FrameLayout host = new android.widget.FrameLayout(a);
        View v = ShiftWidget.render(a, ShiftWidget.load(a), R.layout.widget_m).apply(a, host);
        WidgetFaithfulShotTest.typeface(v);
        lay(v, w, h, View.MeasureSpec.EXACTLY);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        save(b, "g41_widget", new StringBuilder());
    }
}
