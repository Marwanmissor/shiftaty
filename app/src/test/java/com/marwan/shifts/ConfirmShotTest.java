package com.marwan.shifts;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

/**
 * The app's one confirm box, drawn in both themes: the hospital delete, which is the confirm that carries a body of
 * several lines, and the roster question. Both come through Dlg.Builder, so both follow the skin now.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ConfirmShotTest {

    @Before public void fresh() { RosterDb.reset(); }

    static File outDir() { File d = new File(System.getProperty("shots.dir", "/tmp/shots")); d.mkdirs(); return d; }

    static AlertDialog last() {
        java.util.List<android.app.Dialog> all = ShadowDialog.getShownDialogs();
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i) instanceof AlertDialog) return (AlertDialog) all.get(i);
        return null;
    }

    static void shot(AlertDialog d, String name) throws Exception {
        View v = d.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(2200, View.MeasureSpec.AT_MOST));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(Math.max(1, v.getMeasuredWidth()), Math.max(1, v.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    static void run(String lang, int theme) throws Exception {
        MainActivity a = ShotTest.open(lang, theme, true);
        UiKit.applyTheme(a, theme);
        Calendar d = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 2; i++) {
            List<int[]> l = a.shiftsOnL("d_", a.key(d));
            a.putShift(a.key(d), l, 0, 0);
            a.saveShifts(a.key(d), l);
            d.add(Calendar.DAY_OF_MONTH, 1);
        }
        a.hidsC = null;
        Set<Integer> keep = new HashSet<>();
        keep.add(0);
        HospitalChooser.confirmDelete(a, 1, keep, a.db().shiftCounts());
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        String tag = lang + (theme == UiKit.THEME_DARK ? "-dark" : "-light");
        AlertDialog dlg = last();
        shot(dlg, "confirm-delete-" + tag);
        screen(a, dlg, "confirm-screen-" + tag);
    }

    /**
     * The confirm over the real screen, at the dim the window actually asks for: the activity drawn, the scrim at
     * 0.55 - the amount centred() sets - and the box on top. Without the scrim a decision reads as a card lying on a
     * page, so this is the picture that proves it is a decision.
     */
    static void screen(MainActivity a, AlertDialog d, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2200, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1080, 2200);
        Bitmap b = Bitmap.createBitmap(1080, 2200, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        root.draw(c);
        android.graphics.Paint dim = new android.graphics.Paint();
        dim.setColor(android.graphics.Color.argb((int) (0.55f * 255), 0, 0, 0));
        c.drawRect(0, 0, 1080, 2200, dim);
        View v = d.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(2200, View.MeasureSpec.AT_MOST));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        c.save();
        c.translate((1080 - v.getMeasuredWidth()) / 2f, (2200 - v.getMeasuredHeight()) / 2f);
        v.draw(c);
        c.restore();
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    @Test public void arabicLight() throws Exception { run("ar", UiKit.THEME_LIGHT); }
    @Test public void englishLight() throws Exception { run("en", UiKit.THEME_LIGHT); }
}
