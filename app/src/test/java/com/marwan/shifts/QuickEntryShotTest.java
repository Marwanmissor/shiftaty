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

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

/** The quick entry sheet, drawn, so it can be looked at without a phone. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class QuickEntryShotTest {

    @Before public void fresh() { RosterDb.reset(); }

    static File outDir() { File d = new File(System.getProperty("shots.dir", "/tmp/shots")); d.mkdirs(); return d; }

    static View find(View v, String text) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().equals(text)) return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) { View r = find(g.getChildAt(i), text); if (r != null) return r; }
        }
        return null;
    }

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
        // four hospitals, which is the row that used to run off the sheet
        a.sp.edit().putString("hids", "0,1,2,3").putString("h3", lang.equals("ar") ? "مستشفى الحياة" : "El Hayat Hospital")
                .putInt("htu_0", 12).putInt("htu_1", 12).putInt("htu_2", 12).putInt("htu_3", 12)
                .putInt("lasthosp", 1).commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        a.quickEntry(d);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        String tag = lang + (theme == UiKit.THEME_DARK ? "-dark" : "-light");
        // as it opens: nothing chosen, so Save must look like it does nothing
        shot(last(), "quick-" + tag);
        AlertDialog dlg = last();
        View pick = find(dlg.getWindow().getDecorView(), a.KIND_NAME[1]);
        if (pick != null) pick.performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shot(last(), "quick-chosen-" + tag);
    }

    @Test public void arabicLight() throws Exception { run("ar", UiKit.THEME_LIGHT); }
    @Test public void englishLight() throws Exception { run("en", UiKit.THEME_LIGHT); }
}
