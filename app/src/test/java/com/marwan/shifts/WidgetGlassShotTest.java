package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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

/**
 * The widget drawn on a wallpaper instead of on a flat colour: a translucent surface proves nothing against grey. The
 * wallpaper has a bright highlight and a dark band in it, so the two failure modes show - the row card's edge
 * vanishing into the surface, and the text failing over what is behind it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetGlassShotTest {

    private static void shoot(int family, int mode, boolean locked, int layout, String wall, String name) throws Exception {
        MainActivity a = WidgetShotTest.seeded("ar");
        a.sp.edit().putBoolean("themeSel", true).putBoolean("themeFam6", true)
                .putInt("themeFam", family).putInt("themeMode", mode)
                .putBoolean("lock_on", locked).commit();
        android.widget.RemoteViews rv = ShiftWidget.render(a, ShiftWidget.load(a), layout);
        View v = rv.apply(a, new FrameLayout(a));
        boolean xs = layout == R.layout.widget_xs;
        int w = a.dp(xs ? 150 : 320), h = a.dp(xs ? 70 : 130);
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap wallBmp = BitmapFactory.decodeFile(wall);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawBitmap(wallBmp, new android.graphics.Rect(0, 0, wallBmp.getWidth(), wallBmp.getHeight()),
                new android.graphics.Rect(0, 0, w, h), null);
        v.draw(c);
        File out = new File(ThemeShotsTest.outDir(), name + ".png");
        FileOutputStream o = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name);
    }

    @Test public void dayGlassOnAWallpaper() throws Exception {
        shoot(0, Selection.DAY, false, R.layout.widget, "/tmp/wallpaper-day.png", "glass-day");
    }

    @Test public void amoledNightOnAWallpaper() throws Exception {
        shoot(4, Selection.NIGHT, false, R.layout.widget, "/tmp/wallpaper-night.png", "glass-amoled");
    }

    @Test public void lockedOnAWallpaper() throws Exception {
        shoot(0, Selection.DAY, true, R.layout.widget, "/tmp/wallpaper-day.png", "glass-locked");
    }

    @Test public void smallestOnAWallpaper() throws Exception {
        shoot(0, Selection.DAY, false, R.layout.widget_xs, "/tmp/wallpaper-day.png", "glass-xs");
    }
}
