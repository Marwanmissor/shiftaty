package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.PorterDuffColorFilter;
import android.view.View;
import android.widget.ImageView;
import android.widget.RemoteViews;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * Four things the widget got wrong on a phone with a dark theme (the beta4 work order, item 3).
 *
 * A locked or unreadable widget returned before its row backgrounds were painted, and those backgrounds are white in
 * the layout: three white bars on a black card. The smallest layout was drawn with the two-line shape and pushed a
 * hospital line it has no room for. A second track's badge read the colour of its own record instead of its
 * hospital's. And the next prayer was chosen by the phone's clock over times written in Cairo.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-night-xxhdpi")
public class WidgetColoursTest {

    private static View apply(Context ctx, RemoteViews rv, int layout) {
        View root = android.view.LayoutInflater.from(ctx).inflate(layout, null);
        rv.reapply(ctx, root);
        return root;
    }

    private static int colourOf(View root, int id) {
        View v = root.findViewById(id);
        if (!(v instanceof ImageView)) return 0;
        android.graphics.ColorFilter f = ((ImageView) v).getColorFilter();
        if (!(f instanceof PorterDuffColorFilter)) return 0;
        // the colour a PorterDuffColorFilter carries is not readable through the public API on every version this
        // app ships to, and the test runs on the same code: the field is what the filter was built with
        try {
            java.lang.reflect.Field c = PorterDuffColorFilter.class.getDeclaredField("mColor");
            c.setAccessible(true);
            return c.getInt(f);
        } catch (Exception e) { return 0; }
    }

    private static Context ctx() { return RuntimeEnvironment.getApplication(); }

    @Test public void aLockedWidgetPaintsItsRowsToo() {
        Context ctx = ctx();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putBoolean("lock_on", true).putInt("theme", UiKit.THEME_AMOLED).commit();
        RemoteViews rv = ShiftWidget.render(ctx, new ShiftWidget.Data(false, new ShiftWidget.Day[0]), R.layout.widget);
        View root = apply(ctx, rv, R.layout.widget);
        assertTrue("the card is painted", colourOf(root, R.id.w_bg) != 0);
        for (int id : new int[]{R.id.w_rowbg0, R.id.w_rowbg1, R.id.w_rowbg2})
            assertTrue("and the row on " + id + " is not left white", colourOf(root, id) != 0);
    }

    @Test public void anUnreadableWidgetPaintsItsRowsToo() {
        Context ctx = ctx();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putInt("theme", UiKit.THEME_AMOLED).commit();
        RemoteViews rv = ShiftWidget.render(ctx, new ShiftWidget.Data(true, new ShiftWidget.Day[0]), R.layout.widget);
        View root = apply(ctx, rv, R.layout.widget);
        for (int id : new int[]{R.id.w_rowbg0, R.id.w_rowbg1, R.id.w_rowbg2})
            assertTrue("the row on " + id + " is painted", colourOf(root, id) != 0);
    }

    @Test public void theSmallestLayoutDoesNotCarryTheHospitalLine() {
        Context ctx = ctx();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putString("hids", "0").putString("h0", "مستشفى أ").commit();
        Calendar today = Calendar.getInstance();
        List<int[]> l = new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1}));
        ShiftWidget.Data d = new ShiftWidget.Data(false,
                new ShiftWidget.Day[]{new ShiftWidget.Day(today, l), null, null});
        View xs = apply(ctx, ShiftWidget.render(ctx, d, R.layout.widget_xs), R.layout.widget_xs);
        assertEquals("the small widget keeps the hospital line hidden", View.GONE, xs.findViewById(R.id.w_hosp0).getVisibility());
        View m = apply(ctx, ShiftWidget.render(ctx, d, R.layout.widget_m), R.layout.widget_m);
        assertNotEquals("the medium one has room for it", View.GONE, m.findViewById(R.id.w_hosp0).getVisibility());
    }

    @Test public void aTracksBadgeTakesItsHospitalsColour() {
        Context ctx = ctx();
        int palette = MainActivity.PALETTE[0];
        // hospital 0 with a second track on record 1, and the day's shift filed under the track
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putString("hids", "0,1").putString("h0", "مستشفى أ").putString("h1", "مستشفى أ")
                .putInt("hp1", 0).putInt("hc0", palette).putInt("hc1", MainActivity.PALETTE[7])
                .putInt("htu_0", 12).commit();
        Calendar today = Calendar.getInstance();
        List<int[]> l = new ArrayList<>(Arrays.asList(new int[]{0, 1, 0, -1}));
        ShiftWidget.Data d = new ShiftWidget.Data(false,
                new ShiftWidget.Day[]{new ShiftWidget.Day(today, l), null, null});
        View root = apply(ctx, ShiftWidget.render(ctx, d, R.layout.widget), R.layout.widget);
        int badge = colourOf(root, R.id.w_badgebg0);
        assertTrue("the badge is painted", badge != 0);
        assertEquals("with the hospital's colour, not the track record's",
                MainActivity.matte(palette), badge);
    }
}
