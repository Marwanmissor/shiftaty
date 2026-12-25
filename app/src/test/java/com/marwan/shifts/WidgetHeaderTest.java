package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RemoteViews;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.LinkedHashMap;

/**
 * The widget's header is one line (the beta5 work order, phase 5, item 1): the app name at the starting edge and the
 * next prayer at the other edge of the same line, so the rows get the vertical room the second line was taking.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetHeaderTest {

    private static final int W_DP = 250;
    private static final int H_DP = 130;

    private static SharedPreferences sp() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("shifts", Context.MODE_PRIVATE);
    }

    /**
     * The times the widget reads: one still ahead of the clock today, and the first of tomorrow for the minute when
     * there is none left.
     *
     * This used to start thirty minutes from now and step twenty at a time, which ran past midnight after 22:40: the
     * widget found no prayer left today, looked for tomorrow's day, found none, and hid the line - so the test passed
     * all evening and failed late at night, which is exactly how it failed on CI at 23:38 with the app unchanged.
     * The clock cannot be pinned here (the render reads it), so the times are built around it instead, and the day
     * after is always seeded.
     */
    private static void putPrayers() {
        Calendar now = Calendar.getInstance(Reminder.CAIRO);
        int min = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        Calendar tm = (Calendar) now.clone();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        String month = PrayerCache.key(now).substring(0, 7);
        String nextMonth = PrayerCache.key(tm).substring(0, 7);
        LinkedHashMap<String, String[]> days = new LinkedHashMap<String, String[]>();
        days.put(PrayerCache.key(now), times(min));
        if (month.equals(nextMonth)) {
            days.put(PrayerCache.key(tm), TOMORROW);
            PrayerCache.save(sp(), month, days);
        } else {
            PrayerCache.save(sp(), month, days);
            LinkedHashMap<String, String[]> nx = new LinkedHashMap<String, String[]>();
            nx.put(PrayerCache.key(tm), TOMORROW);
            PrayerCache.save(sp(), nextMonth, nx);
        }
        if (PrayerCache.day(sp(), PrayerCache.key(now)) == null) throw new AssertionError("the day did not land in the cache");
    }

    /** Tomorrow's first prayer, and the rest of a day that is only there to be a day. */
    private static final String[] TOMORROW = {"05:00", "13:00", "15:30", "18:00", "19:30"};

    /** The first of these is still ahead of the clock; past 23:54 the rest are just valid readings of the day. */
    private static String[] times(int min) {
        String[] t = new String[5];
        for (int i = 0; i < t.length; i++) {
            int m = min + 1 + i;
            if (m > 1439) m = i * 60;   // nothing is left after the clock: the widget goes to tomorrow's first
            t[i] = String.format(java.util.Locale.US, "%02d:%02d", m / 60, m % 60);
        }
        return t;
    }

    private static View draw(int layout) {
        Context ctx = RuntimeEnvironment.getApplication();
        SharedPreferences sp = sp();
        sp.edit().clear().putInt("theme", UiKit.THEME_CALM_GLASS).commit();
        putPrayers();
        ShiftWidget.Data d = new ShiftWidget.Data(false, new ShiftWidget.Day[]{null, null, null});
        RemoteViews rv = ShiftWidget.render(ctx, d, layout);
        View root = android.view.LayoutInflater.from(ctx).inflate(layout, null);
        rv.reapply(ctx, root);
        root.measure(View.MeasureSpec.makeMeasureSpec(dp(ctx, W_DP), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(dp(ctx, H_DP), View.MeasureSpec.EXACTLY));
        root.layout(0, 0, dp(ctx, W_DP), dp(ctx, H_DP));
        return root;
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    @Test public void theAppNameAndTheNextPrayerShareOneLine() {
        View root = draw(R.layout.widget);
        TextView title = (TextView) root.findViewById(R.id.w_title);
        TextView prayer = (TextView) root.findViewById(R.id.w_prayer);
        assertEquals("the prayer line is drawn", View.VISIBLE, prayer.getVisibility());
        assertTrue("the prayer line has text", prayer.getText().length() > 0);
        int[] t = new int[2];
        int[] p = new int[2];
        title.getLocationInWindow(t);
        prayer.getLocationInWindow(p);
        assertEquals("both sit on the same line", t[1], p[1]);
        assertEquals("and on the same baseline", title.getBaseline() + t[1], prayer.getBaseline() + p[1]);
    }

    @Test public void thePrayerFollowsTheAppNameSoTheEdgesDoTheRest() {
        // the launcher owns the widget's direction, not the widget: the header puts the app name first and the prayer
        // second, so in the launcher's own direction they land on the two edges of the line
        View root = draw(R.layout.widget);
        ViewGroup head = (ViewGroup) root.findViewById(R.id.w_head);
        assertNotNull("the header is one row", head);
        assertEquals("the app name is the first view of the row", R.id.w_title, head.getChildAt(0).getId());
        assertEquals("the next prayer is the second", R.id.w_prayer, head.getChildAt(1).getId());
        assertEquals("nothing else is on that line", 2, head.getChildCount());
        TextView title = (TextView) root.findViewById(R.id.w_title);
        TextView prayer = (TextView) root.findViewById(R.id.w_prayer);
        assertTrue("the app name takes the free width", title.getWidth() > prayer.getWidth());
    }

    @Test public void theHeaderIsNoTallerThanOneLine() {
        View root = draw(R.layout.widget);
        View head = root.findViewById(R.id.w_head);
        TextView title = (TextView) root.findViewById(R.id.w_title);
        assertTrue("the header holds one line of text", head.getHeight() <= title.getHeight() + 2);
    }

    @Test public void everySizeWithAHeaderUsesTheOneLineShape() {
        for (int layout : new int[]{R.layout.widget, R.layout.widget_m, R.layout.widget_l}) {
            View root = draw(layout);
            View head = root.findViewById(R.id.w_head);
            assertNotNull("layout " + layout + " has the one-line header", head);
            TextView title = (TextView) root.findViewById(R.id.w_title);
            TextView prayer = (TextView) root.findViewById(R.id.w_prayer);
            assertEquals("layout " + layout + " puts them on one line", title.getTop(), prayer.getTop());
        }
    }
}
