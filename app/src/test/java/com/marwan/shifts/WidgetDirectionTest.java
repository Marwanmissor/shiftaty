package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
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

/**
 * The widget states its own direction from the app's language. A launcher hands a widget the phone's direction, so an
 * app running in Arabic on an English phone drew the card backwards: the hospital first and today last.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetDirectionTest {

    private static View draw(String lang) {
        Context ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putInt("theme", UiKit.THEME_CALM_GLASS).putString("hids", "0").putString("h0", "مستشفى")
                .putString("lang", lang).commit();
        Loc.attach(ctx);
        Calendar c = Calendar.getInstance();
        ShiftWidget.Day day = new ShiftWidget.Day(c, new ArrayList<int[]>(Arrays.asList(new int[]{0, 0, 0, 0})));
        RemoteViews rv = ShiftWidget.render(ctx, new ShiftWidget.Data(false,
                new ShiftWidget.Day[]{day, null, null}), R.layout.widget);
        View root = android.view.LayoutInflater.from(ctx).inflate(R.layout.widget, null);
        rv.reapply(ctx, root);
        root.measure(View.MeasureSpec.makeMeasureSpec(dp(ctx, 320), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(dp(ctx, 130), View.MeasureSpec.EXACTLY));
        root.layout(0, 0, dp(ctx, 320), dp(ctx, 130));
        return root;
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    @Test public void theWidgetCarriesTheAppsLanguageNotThePhones() {
        View ar = draw("ar");
        assertEquals("Arabic lays the card out right to left", View.LAYOUT_DIRECTION_RTL,
                ar.findViewById(R.id.w_root).getLayoutDirection());
        TextView name = (TextView) ar.findViewById(R.id.w_title);
        TextView prayer = (TextView) ar.findViewById(R.id.w_prayer);
        assertNotNull(name);
        assertNotNull(prayer);
        // the direction reaches the views that do the laying out, not only the root: the header row is the one that
        // puts the name at the starting edge
        assertEquals("the header row inherits the card's direction", View.LAYOUT_DIRECTION_RTL,
                ar.findViewById(R.id.w_head).getLayoutDirection());

        View en = draw("en");
        assertEquals("English lays it out left to right", View.LAYOUT_DIRECTION_LTR,
                en.findViewById(R.id.w_root).getLayoutDirection());
        TextView nameEn = (TextView) en.findViewById(R.id.w_title);
        TextView prayerEn = (TextView) en.findViewById(R.id.w_prayer);
        assertEquals("and in English it inherits the other way", View.LAYOUT_DIRECTION_LTR,
                en.findViewById(R.id.w_head).getLayoutDirection());
        System.out.println("DIR ar root=" + ar.findViewById(R.id.w_root).getLayoutDirection()
                + " head=" + ar.findViewById(R.id.w_head).getLayoutDirection()
                + " | en root=" + en.findViewById(R.id.w_root).getLayoutDirection()
                + " head=" + en.findViewById(R.id.w_head).getLayoutDirection());
    }
}
