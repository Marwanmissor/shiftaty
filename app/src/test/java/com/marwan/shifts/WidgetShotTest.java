package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/**
 * The widget, drawn from the same RemoteViews the home screen gets, so a change to it can be looked at instead of
 * imagined. Nothing here touches the launcher.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetShotTest {

    static MainActivity seeded(String lang) throws Exception {
        MainActivity a = PerHospitalShotTest.seeded(lang);
        UiKit.RTL = !"en".equals(lang);
        RosterDb.reset();
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        ToolsAndTodayShotTest.prayers(a);
        return a;
    }

    static void draw(MainActivity a, int layout, String name) throws Exception {
        ShiftWidget.Data d = ShiftWidget.load(a);
        android.widget.RemoteViews rv = ShiftWidget.render(a, d, layout);
        View v = rv.apply(a, new FrameLayout(a));
        int w = a.dp(320), h = a.dp(120);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFFE8EBF2);
        v.draw(c);
        File out = new File(ThemeShotsTest.outDir(), name + ".png");
        FileOutputStream o = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name);
    }

    @Test public void small() throws Exception { draw(seeded("ar"), R.layout.widget, "widget-ar-small"); }

    @Test public void medium() throws Exception { draw(seeded("ar"), R.layout.widget_m, "widget-ar-mid"); }

    @Test public void large() throws Exception { draw(seeded("ar"), R.layout.widget_l, "widget-ar-large"); }
}
