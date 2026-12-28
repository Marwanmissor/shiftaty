package com.marwan.shifts;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The four control languages, drawn on the real screens he judges a control on: the add-hospital sheet, which
 * carries the work-type toggle, the unit chips, the colour swatches, the target field and the switch at once; Today,
 * which carries the chips row and the cards; and the day sheet, the one screen where the committing action and a row
 * of chips are judged together.
 *
 * The only thing that changes between the pictures is {@link Ctrl#LANG}: same build, same fixture, same theme, same
 * language, same scale. Nothing is applied to the shipping tree - LANG is set here and nowhere else.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlLangShotTest {

    static File outDir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

    /** The app on his own two hospitals, the default light look, in the language asked for. */
    static MainActivity open(String locale) {
        RuntimeEnvironment.setQualifiers(locale + "-w411dp-h891dp-xxhdpi");
        Sync.OFF = true;
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("shifts", android.content.Context.MODE_PRIVATE).edit().clear()
                .putInt("theme", 1).putBoolean("sbg", true).putBoolean("themeIds", true)
                .putString("hids", "0,1")
                .putString("h0", "\u0645\u0633\u062a\u0634\u0641\u0649 \u0635\u064a\u062f\u0646\u0627\u0648\u064a").putString("he0", "")
                .putString("h1", "\u0627\u0644\u0645\u0633\u062a\u0634\u0641\u0649 \u0627\u0644\u062c\u0648\u064a \u0627\u0644\u062a\u062e\u0635\u0635\u064a").putString("he1", "")
                .putInt("htu_0", 12).putInt("htu_1", 18)
                .commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
        return a;
    }

    static void write(Bitmap b, String name) throws Exception {
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + b.getWidth() + "x" + b.getHeight());
    }

    static void save(View v, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(2600, View.MeasureSpec.AT_MOST));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(Math.max(1, v.getMeasuredWidth()), Math.max(1, v.getMeasuredHeight()),
                Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        write(b, name);
    }

    /** One language, one activity, three pictures: Today, the add-hospital sheet, the day sheet over Today. */
    void run(int lang) throws Exception {
        Ctrl.LANG = lang;
        String n = "ctrl-" + lang + "-" + (lang == Ctrl.SHIPPING ? "flat" : "squircle");
        MainActivity a = open("ar");
        ShotTest.seed(a);
        ShotTest.workToday(a);
        a.setTarget(0, TargetCount.parse("17"));
        a.tab = 0;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        save(a.getWindow().getDecorView(), n + "-today-ar");

        if (a.settings == null) a.openSettings();
        AlertDialog d = a.settings.editHospital(0);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        save(d.getWindow().getDecorView(), n + "-sheet-ar");
        d.dismiss();
        Shadows.shadowOf(Looper.getMainLooper()).idle();

        a.settingsOpen = false;
        a.tab = 0;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        a.dayDialog((Calendar) a.today().clone());
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(3));
        android.app.Dialog dl = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        View screen = a.getWindow().getDecorView();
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
        write(bm, n + "-daysheet-ar");
        Ctrl.LANG = Ctrl.SHIPPING;
    }

    // The four legacy control languages were removed with the flat identity: the shipping control is flat, and the
    // squircle is kept as the frame it replaced, so the two pictures that still mean something are these two.
    @Test public void flat() throws Exception { run(Ctrl.SHIPPING); }
    @Test public void squircle() throws Exception { run(Ctrl.SQUIRCLE); }
    /**
     * The Today screen he approves the look on before a build: his two hospitals, a month behind the figures, and a
     * shift that has begun. Two frames, because at one hour a begun shift is either answered or it is not: the first
     * has the day shift answered «حضرت بدري», the second has a day shift begun and nobody has answered it.
     */
    @Test public void renderApprovalToday() throws Exception {
        Ctrl.LANG = 1;   // solid
        frame("approval-today-ar", 0, 0, ShiftStore.ST_EARLY);   // D at Sednaoui, answered
        frame("approval-unanswered-ar", 0, 1, 0);                // D at the Air Force, begun, unanswered
    }

    /** The same two frames in the language the tree carries today, so the two can be put side by side. */
    @Test public void renderApprovalSquircle() throws Exception {
        Ctrl.LANG = Ctrl.SQUIRCLE;   // his pick, and what Ctrl.java holds for the shipping tree
        frame("approval-squircle-today-ar", 0, 0, ShiftStore.ST_EARLY);
        frame("approval-squircle-unanswered-ar", 0, 1, 0);
    }

    /**
     * One frame of the approval screen. The month is seeded in whole twelve-hour shifts only, so every count on it
     * reads as a whole number the way his own rosters do; today carries the one shift the frame is about.
     */
    private void frame(String name, int kind, int hosp, int status) throws Exception {
        MainActivity a = open("ar");
        a.setUnit(1, 12);            // one unit for both hospitals, so a count reads as a whole number
        ShotTest.seed(a);
        // the seed mixes half shifts and twenty-four hour ones in; this screen counts whole shifts
        Calendar c = (Calendar) a.periodStart().clone();
        int i = 0;
        while (!c.after(a.periodEnd())) {
            String k = a.key(c);
            java.util.List<int[]> l = a.shiftsOnL("d_", k);
            boolean changed = false;
            for (int j = 0; j < l.size(); j++) {
                int[] x = l.get(j);
                if (ShiftStore.off(x[0])) continue;
                int kk = x[0] == 0 || x[0] == 1 ? x[0] : (i % 2 == 0 ? 0 : 1);
                if (kk != x[0]) { l.set(j, new int[]{kk, x[1], x.length > 2 ? x[2] : 0, x.length > 3 ? x[3] : -1}); changed = true; }
            }
            if (changed) a.saveShifts(k, l);
            c.add(Calendar.DAY_OF_MONTH, 1);
            i++;
        }
        // today: the shift the frame is about, and tonight's night at the other hospital
        java.util.List<int[]> tl = a.shiftsOnL("d_", a.key(a.today()));
        tl.clear();
        tl.add(new int[]{kind, hosp, status});
        a.saveShifts(a.key(a.today()), tl);
        a.setTarget(0, TargetCount.parse("17"));
        a.setTarget(1, TargetCount.parse("15"));
        a.tab = 0;
        a.render();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        save(a.getWindow().getDecorView(), name);
    }
}
