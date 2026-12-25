package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.RemoteViews;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** The glass on an Android 11 phone: setAlpha has to be a remotable call there, or the card is solid. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetAlphaOldApiTest {

    @Test public void theSurfaceIsTranslucentOnAndroidEleven() {
        Context ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putBoolean("themeSel", true).putBoolean("themeFam6", true)
                .putInt("themeFam", 0).putInt("themeMode", Selection.DAY).commit();
        RemoteViews rv = ShiftWidget.render(ctx, new ShiftWidget.Data(false,
                new ShiftWidget.Day[]{null, null, null}), R.layout.widget);
        View root = android.view.LayoutInflater.from(ctx).inflate(R.layout.widget, null);
        rv.reapply(ctx, root);
        ImageView bg = (ImageView) root.findViewById(R.id.w_bg);
        // the surface's opacity is carried by the image alpha, which is a remotable call on every version this app
        // ships to; the view's own setAlpha is not, and the widget threw on API 30 with it
        int a = bg.getImageAlpha();
        assertTrue("the surface is translucent on API 30: imageAlpha=" + a, a < 255);
        assertEquals("and it is the 62% the widget asks for", Math.round(0.62f * 255f), a, 2);
    }
}
