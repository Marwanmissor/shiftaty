package com.marwan.shifts;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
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

    static MainActivity open(String locale, int theme) { return open(locale, theme, false); }

    static MainActivity open(String locale, int theme, boolean names) {
        RuntimeEnvironment.setQualifiers(locale + "-w411dp-h891dp-xxhdpi");
        Context app = RuntimeEnvironment.getApplication();
        android.content.SharedPreferences.Editor ed = app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit()
                .putInt("theme", theme).putBoolean("sbg", true);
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
        return a;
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

    static void shot(MainActivity a, String name) throws Exception {
        a.tabBar.setSelected(a.tab, false);
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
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

    /** Today has an off day in the seeded cycle; give it a worked shift so the attendance row shows. */
    static void workToday(MainActivity a) {
        String tk = a.key(a.today());
        List<int[]> tl = a.shiftsOnL("d_", tk);
        tl.clear();
        tl.add(new int[]{0, 0, ShiftStore.ST_EARLY});
        a.saveShifts(tk, tl);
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

    /** The settings sheet, where the hospital names are edited (Arabic name + English name). */
    @Test public void renderSettings() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            for (int th : new int[]{0, 1}) {
                String mode = th == 1 ? "light" : "dark";
                MainActivity a = open(loc, th);
                seed(a);
                DialogLayer.openAll = th == 1;   // light shots show every section open
                a.settingsDialog();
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
                int dw = (int) (w * 0.94);
                dv.measure(View.MeasureSpec.makeMeasureSpec(dw, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
                int dh = dv.getMeasuredHeight();
                dv.layout(0, 0, dw, dh);
                c.save();
                c.translate((w - dw) / 2f, (h - dh) / 2f);
                dv.draw(c);
                c.restore();
                DialogLayer.openAll = false;
                FileOutputStream o = new FileOutputStream(new File(outDir(), "settings-" + lang + "-" + mode + ".png"));
                b.compress(Bitmap.CompressFormat.PNG, 100, o);
                o.close();
                {
                    dv.measure(View.MeasureSpec.makeMeasureSpec(dw, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(20000, View.MeasureSpec.AT_MOST));
                    int fh = Math.max(dh, dv.getMeasuredHeight());
                    dv.layout(0, 0, dw, fh);
                    Bitmap full = Bitmap.createBitmap(dw, fh, Bitmap.Config.ARGB_8888);
                    Canvas fc = new Canvas(full);
                    fc.drawColor(UiKit.CARD);
                    dv.draw(fc);
                    FileOutputStream fo = new FileOutputStream(new File(outDir(), "sheet-" + lang + "-" + mode + ".png"));
                    full.compress(Bitmap.CompressFormat.PNG, 100, fo);
                    fo.close();
                }
                if (th == 1) {
                    android.widget.ScrollView sv = findScroll(dv);
                    if (sv != null) {
                        Bitmap b2 = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                        Canvas c2 = new Canvas(b2);
                        screen.draw(c2);
                        c2.drawColor(0x88000000);
                        sv.scrollTo(0, 100000);
                        dv.layout(0, 0, dw, dh);
                        c2.save();
                        c2.translate((w - dw) / 2f, (h - dh) / 2f);
                        dv.draw(c2);
                        c2.restore();
                        FileOutputStream o2 = new FileOutputStream(new File(outDir(), "settings2-" + lang + "-" + mode + ".png"));
                        b2.compress(Bitmap.CompressFormat.PNG, 100, o2);
                        o2.close();
                    }
                }
                System.out.println("SHOT settings-" + lang + "-" + mode + " h=" + dh);
            }
        }
    }

    /** The shifts calculator. */
    @Test public void renderCalc() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 1);
            seed(a);
            a.ex.calcDialog();
            dialogShot(a, "calc-" + lang + "-light");
        }
    }

    /** The calendar tab, so the schedule grid can be checked by eye. */
    @Test public void renderCalendar() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            for (int th : new int[]{0, 1}) {
                MainActivity a = open(loc, th);
                seed(a);
                a.tab = 1;
                shot(a, "calendar-" + lang + "-" + (th == 1 ? "light" : "dark"));
            }
        }
    }

    @Test public void renderAll() throws Exception {
        String[] locales = {"ar-rEG", "en-rUS"};
        int[] themes = {0, 1};                     // matte dark, matte light
        int[] tabs = {0, 3};                       // Today, Tools
        String[] tabName = {"today", "tools"};
        for (String loc : locales) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            for (int th : themes) {
                MainActivity a = open(loc, th);
                seed(a);
                for (int t = 0; t < tabs.length; t++) {
                    a.tab = tabs[t];
                    shot(a, tabName[t] + "-" + lang + "-" + (th == 1 ? "light" : "dark"));
                }
            }
        }
    }

    /**
     * The two screens the "no totals, one target per hospital" change rewrote: Today and Stats, with the two real
     * targets set (15 at Sednaoui, 17 at the Air Force). Every number must belong to one hospital.
     */
    @Test public void renderPerHospital() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 1, true);
            seed(a);
            a.sp.edit().putInt("htl_0", 180).putInt("htl_1", 204).commit();
            a.tab = 0;
            shot(a, "today-targets-" + lang + "-light");
            a.tab = 2;
            shot(a, "stats-" + lang + "-light");
            a.render();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            a.sv.scrollTo(0, 100000);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
            shot(a, "stats-bottom-" + lang + "-light");
        }
    }

    /** The roster sheet the PDF and the PNG share: one footer card per hospital, no total card, and the legend. */
    @Test public void renderRosterSheet() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 1, true);
            seed(a);
            a.sp.edit().putInt("htl_0", 180).putInt("htl_1", 204).commit();
            // a leave day as 4.4.1 stored it (the leave type) must still print as leave
            Calendar d = (Calendar) a.today().clone();
            d.add(Calendar.DAY_OF_MONTH, 1);
            List<int[]> l = new java.util.ArrayList<>();
            l.add(new int[]{4, 0, 0});
            a.saveShifts(a.key(d), l);
            Bitmap bm = Bitmap.createBitmap(1754, 1240, Bitmap.Config.ARGB_8888);
            a.drawRoster(new Canvas(bm), 1754, 1240);
            FileOutputStream o = new FileOutputStream(new File(outDir(), "sheet-roster-" + lang + ".png"));
            bm.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            System.out.println("SHOT sheet-roster-" + lang);
        }
    }

    /** Draws the newest dialog over a dimmed screen and saves it. */
    static void dialogShot(MainActivity a, String name) throws Exception {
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
        int dw = (int) (w * 0.94);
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

    /** The English names come from the Arabic he typed: two real ones and one he made up. */
    @Test public void renderNames() throws Exception {
        MainActivity a = open("en-rUS", 1, true);
        seed(a);
        a.settingsDialog();
        dialogShot(a, "names-settings-en-light");
        System.out.println("NAME0 " + a.hospName(0) + " | NAME1 " + a.hospName(1) + " | NAME2 " + a.hospName(2));

        MainActivity b = open("en-rUS", 1, true);
        seed(b);
        Calendar d = (Calendar) b.today().clone();
        d.add(Calendar.DAY_OF_MONTH, -2);
        List<int[]> l = new java.util.ArrayList<>();
        l.add(new int[]{1, 1, 0});
        b.saveShifts(b.key(d), l);
        b.dayDialog(d);
        dialogShot(b, "names-daydialog-en-light");

        MainActivity c = open("en-rUS", 0, true);
        seed(c);
        Calendar d2 = (Calendar) c.today().clone();
        d2.add(Calendar.DAY_OF_MONTH, -2);
        List<int[]> l2 = new java.util.ArrayList<>();
        l2.add(new int[]{0, 2, 0});
        c.saveShifts(c.key(d2), l2);
        c.dayDialog(d2);
        dialogShot(c, "names-daydialog-invented-en-dark");
    }

    /** First text view whose label starts with the given prefix, inside the newest dialog. */
    static android.widget.TextView findButton(View v, String prefix) {
        if (v instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) v).getText();
            if (t != null && t.toString().startsWith(prefix)) return (android.widget.TextView) v;
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.TextView r = findButton(g.getChildAt(i), prefix);
                if (r != null) return r;
            }
        }
        return null;
    }

    /** A day that already has an Air Force night shift. */
    static String airForceNight(MainActivity a) {
        Calendar d = (Calendar) a.today().clone();
        d.add(Calendar.DAY_OF_MONTH, -3);
        String k = a.key(d);
        List<int[]> l = new java.util.ArrayList<>();
        l.add(new int[]{1, 1, 0});                      // night at hospital 1 (Air Force)
        a.saveShifts(k, l);
        return k;
    }

    static void dayOf(MainActivity a) {
        Calendar d = (Calendar) a.today().clone();
        d.add(Calendar.DAY_OF_MONTH, -3);
        a.dayDialog(d);
    }

    /** One Save button, it writes what is selected, and opening a day then saving changes nothing. */
    @Test public void dayOpensOnExistingShift() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 1, true);
            seed(a);
            airForceNight(a);
            dayOf(a);
            assertEquals(1, a.selKind);
            assertEquals(1, a.selHosp);
            dialogShot(a, "day-existing-" + lang + "-light");
        }
        MainActivity a = open("en-rUS", 1, true);
        seed(a);
        String k = airForceNight(a);
        dayOf(a);
        android.app.Dialog dl = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertNull("the long save-day button must be gone", findButton(dl.getWindow().getDecorView(), Loc.s(R.string.s36)));
        android.widget.TextView save = findButton(dl.getWindow().getDecorView(), Loc.s(R.string.saveonly));
        assertNotNull(save);
        System.out.println("SAVE LABEL " + save.getText());
        save.performClick();
        List<int[]> after = a.shiftsOn(k);
        assertEquals(1, after.size());
        assertEquals(1, after.get(0)[0]);
        assertEquals(1, after.get(0)[1]);
        // pick the other hospital and save: that is what gets written, nothing else
        dayOf(a);
        android.app.Dialog dl2 = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        android.widget.TextView chip = findButton(dl2.getWindow().getDecorView(), "Sednawy");
        assertNotNull(chip);
        chip.performClick();
        android.widget.TextView save2 = findButton(dl2.getWindow().getDecorView(), Loc.s(R.string.saveonly));
        assertNotNull(save2);
        save2.performClick();
        // a day holds one shift per hospital, so the second one is added next to the first
        List<int[]> moved = a.shiftsOn(k);
        assertEquals(2, moved.size());
        boolean added = false;
        for (int[] x : moved) if (x[0] == 1 && x[1] == 0) added = true;
        assertTrue("the chosen hospital is what got written", added);
    }

    /** A day with two shifts that overlap in real time, and one that only touches. */
    @Test public void renderClash() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 1, true);
            seed(a);
            Calendar d = (Calendar) a.today().clone();
            d.add(Calendar.DAY_OF_MONTH, -2);
            List<int[]> l = new java.util.ArrayList<>();
            l.add(new int[]{2, 0, 0});          // X 24h at hospital 0
            l.add(new int[]{1, 1, 0});          // night at hospital 1
            a.saveShifts(a.key(d), l);
            a.dayDialog(d);
            dialogShot(a, "clash-" + lang + "-light");

            MainActivity b = open(loc, 1, true);
            seed(b);
            List<int[]> l2 = new java.util.ArrayList<>();
            l2.add(new int[]{0, 0, 0});         // day 08:00-20:00 at hospital 0
            l2.add(new int[]{1, 1, 0});         // night 20:00-08:00 at hospital 1: touching
            b.saveShifts(b.key(d), l2);
            b.dayDialog(d);
            dialogShot(b, "clean-" + lang + "-light");
        }
        // the shift times section, opened
        MainActivity c = open("ar-rEG", 1, true);
        seed(c);
        c.settingsDialog();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        android.app.Dialog dl = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        android.widget.TextView head = findButton(dl.getWindow().getDecorView(), Loc.s(R.string.shift_times));
        assertNotNull(head);
        head.performClick();
        dialogShot(c, "shifttimes-ar-light");
    }

    /** The target is entered in shifts, with the hour equivalent under it. */
    @Test public void renderTarget() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            String lang = loc.startsWith("ar") ? "ar" : "en";
            MainActivity a = open(loc, 1, true);
            seed(a);
            a.targetDialog(1);
            dialogShot(a, "target-" + lang + "-light");

            MainActivity b = open(loc, 1, true);
            seed(b);
            b.settingsDialog();
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            android.app.Dialog dl = org.robolectric.shadows.ShadowDialog.getLatestDialog();
            android.widget.TextView head = findButton(dl.getWindow().getDecorView(), Loc.s(R.string.k7));
            assertNotNull(head);
            head.performClick();
            dialogShot(b, "cycle-" + lang + "-light");
        }
    }

    static void edits(View v, java.util.List<android.widget.EditText> out) {
        if (v instanceof android.widget.EditText) { out.add((android.widget.EditText) v); return; }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) edits(g.getChildAt(i), out);
        }
    }

    /** Shifts, hours and the 12/18/24 multiplier are linked: the last one he touches wins, halves allowed. */
    @Test public void targetFieldsAreLinked() throws Exception {
        MainActivity a = open("en-rUS", 1, true);
        seed(a);
        a.targetDialog(0);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        android.app.Dialog dl = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        View root = dl.getWindow().getDecorView();
        java.util.List<android.widget.EditText> eds = new java.util.ArrayList<>();
        edits(root, eds);
        assertEquals(2, eds.size());
        android.widget.EditText shifts = eds.get(0), hours = eds.get(1);
        hours.setText("204");
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200));
        assertEquals("17", shifts.getText().toString());
        android.widget.TextView p24 = findButton(root, "24");
        assertNotNull(p24);
        p24.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200));
        assertEquals("8.5", shifts.getText().toString());     // 204 / 24, halves kept
        assertEquals("204", hours.getText().toString());
        android.widget.TextView p12 = findButton(root, "12");
        assertNotNull(p12);
        p12.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200));
        assertEquals("17", shifts.getText().toString());
        // typing shifts drives the hours the other way
        shifts.setText("10");
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200));
        assertEquals("120", hours.getText().toString());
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
}
