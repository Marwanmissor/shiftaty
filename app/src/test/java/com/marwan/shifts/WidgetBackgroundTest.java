package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.widget.RemoteViews;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;


/**
 * The widget's card is painted before it can return early (the third review, item 7).
 *
 * A locked widget and a widget that could not read its days both returned before the background was coloured, and
 * widget_bg is white: on an AMOLED phone that was a white block on a black screen.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
public class WidgetBackgroundTest {

    /**
     * Applies the widget's RemoteViews to a real view and reads the background's colour filter: a painted card is a
     * filter on it, and the white widget_bg is what an unpainted one shows.
     */
    private static boolean paintsBackground(Context ctx, RemoteViews rv) {
        android.view.View root = android.view.LayoutInflater.from(ctx).inflate(R.layout.widget, null);
        rv.reapply(ctx, root);
        android.view.View bg = root.findViewById(R.id.w_bg);
        if (!(bg instanceof android.widget.ImageView)) return false;
        return ((android.widget.ImageView) bg).getColorFilter() != null;
    }

    @Test public void aLockedWidgetStillPaintsItsCard() throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putBoolean("lock_on", true).commit();
        ShiftWidget.Data d = new ShiftWidget.Data(false, new ShiftWidget.Day[0]);
        RemoteViews rv = ShiftWidget.render(ctx, d, R.layout.widget);
        assertTrue("the locked widget paints its card", paintsBackground(ctx, rv));
    }

    @Test public void aWidgetThatCouldNotReadStillPaintsItsCard() throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear().commit();
        ShiftWidget.Data d = new ShiftWidget.Data(true, new ShiftWidget.Day[0]);
        RemoteViews rv = ShiftWidget.render(ctx, d, R.layout.widget);
        assertTrue("the broken widget paints its card", paintsBackground(ctx, rv));
    }
}
