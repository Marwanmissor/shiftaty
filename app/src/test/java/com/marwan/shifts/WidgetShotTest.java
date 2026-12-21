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
        Fonts.load(a);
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
        // the height each layout is actually used at: the launcher picks by the widget's own size class
        int w = a.dp(320), h = a.dp(layout == R.layout.widget_l ? 240 : layout == R.layout.widget_m ? 180 : 110);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        // the launcher inflates the widget in its own context, so the row's direction follows the phone, not the app
        v.setLayoutDirection(Loc.en ? View.LAYOUT_DIRECTION_LTR : View.LAYOUT_DIRECTION_RTL);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        dump(v, "");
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

    /** The text and the bounds of every label, so a check can read what the picture should show. */
    static void dump(View v, String pad) {
        String t = v instanceof android.widget.TextView ? (" text='" + ((android.widget.TextView) v).getText() + "' color=" + Integer.toHexString(((android.widget.TextView) v).getCurrentTextColor())) : "";
        System.out.println("W " + pad + v.getClass().getSimpleName() + " " + v.getLeft() + "," + v.getTop() + " " + v.getWidth() + "x" + v.getHeight() + " vis=" + v.getVisibility() + t);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) dump(g.getChildAt(i), pad + "  ");
        }
    }

    /** The smallest cell a launcher offers: two cells wide, one tall. */
    static void drawMini(MainActivity a, String name) throws Exception {
        ShiftWidget.Data d = ShiftWidget.load(a);
        android.widget.RemoteViews rv = ShiftWidget.render(a, d, R.layout.widget_xs);
        View v = rv.apply(a, new FrameLayout(a));
        int w = a.dp(150), h = a.dp(70);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        // the launcher inflates the widget in its own context, so the row's direction follows the phone, not the app
        v.setLayoutDirection(Loc.en ? View.LAYOUT_DIRECTION_LTR : View.LAYOUT_DIRECTION_RTL);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        dump(v, "");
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

    @Test public void miniAr() throws Exception { drawMini(seeded("ar"), "widget-xs-ar"); }

    @Test public void miniEn() throws Exception { drawMini(seeded("en"), "widget-xs-en"); }

    @Test public void small() throws Exception { draw(seeded("ar"), R.layout.widget, "widget-ar-small"); }

    @Test public void medium() throws Exception { draw(seeded("ar"), R.layout.widget_m, "widget-ar-mid"); }

    @Test public void large() throws Exception { draw(seeded("ar"), R.layout.widget_l, "widget-ar-large"); }
}
