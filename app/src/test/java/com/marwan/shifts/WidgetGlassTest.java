package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.ColorFilter;
import android.graphics.PorterDuffColorFilter;
import android.view.View;
import android.widget.ImageView;
import android.widget.RemoteViews;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The widget's surface is glass: the wallpaper shows through it on every theme, and it stays the phone's own black on
 * AMOLED, where a translucent card would grey the black he picked (the beta5 work order, phase 5).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetGlassTest {

    private static int tintAlpha(int family, int mode) {
        Context ctx = RuntimeEnvironment.getApplication();
        // the widget resolves its theme through the selection model, so the family and the side are what it reads
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putBoolean("themeSel", true).putBoolean("themeFam6", true)
                .putInt("themeFam", family).putInt("themeMode", mode).commit();
        RemoteViews rv = ShiftWidget.render(ctx, new ShiftWidget.Data(false,
                new ShiftWidget.Day[]{null, null, null}), R.layout.widget);
        View root = android.view.LayoutInflater.from(ctx).inflate(R.layout.widget, null);
        rv.reapply(ctx, root);
        ImageView bg = (ImageView) root.findViewById(R.id.w_bg);
        assertTrue("the surface is painted", bg.getColorFilter() instanceof PorterDuffColorFilter);
        // the surface's opacity is the view's own alpha: a tint that carries alpha still paints a solid card
        int alpha = Math.round(bg.getAlpha() * 255f);
        try {
            java.lang.reflect.Field c = PorterDuffColorFilter.class.getDeclaredField("mColor");
            c.setAccessible(true);
            int colour = ((Integer) c.get(bg.getColorFilter())).intValue();
            return (alpha << 24) | (colour & 0x00FFFFFF);
        } catch (Exception e) {
            throw new AssertionError("the tint could not be read: " + e);
        }
    }

    @Test public void theSurfaceLetsTheWallpaperThroughExceptOnAmoled() {
        int day = tintAlpha(0, Selection.DAY);
        int night = tintAlpha(0, Selection.NIGHT);
        int amoled = tintAlpha(4, Selection.NIGHT);   // the AMOLED family
        assertTrue("the day surface is translucent: " + Integer.toHexString(day), (day >>> 24) < 0xFF);
        assertTrue("the night surface is translucent: " + Integer.toHexString(night), (night >>> 24) < 0xFF);
        assertEquals("AMOLED is the phone's own black", 0xFF000000, amoled);
        System.out.println("GLASS day=" + Integer.toHexString(day) + " night=" + Integer.toHexString(night)
                + " amoled=" + Integer.toHexString(amoled));
    }
}
