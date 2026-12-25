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

    private static void putPrayers() {
        Calendar now = Calendar.getInstance(Reminder.CAIRO);
        int base = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE) + 30;
        String[] t = new String[5];
        for (int i = 0; i < t.length; i++) {
            int m = ((base + i * 20) % 1440 + 1440) % 1440;
            t[i] = String.format(java.util.Locale.US, "%02d:%02d", m / 60, m % 60);
        }
        LinkedHashMap<String, String[]> one = new LinkedHashMap<String, String[]>();
        String key = PrayerCache.key(now);
        one.put(key, t);
        PrayerCache.save(sp(), key.substring(0, 7), one);
        if (PrayerCache.day(sp(), key) == null) throw new AssertionError("the day did not land in the cache");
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
