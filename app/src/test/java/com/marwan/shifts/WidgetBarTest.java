package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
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
 * The hospital's mark on a widget row is a thin bar and a light letter beside it, not a filled square (the beta5
 * work order, phase 5): the square took a third of the row's height and read as a block of colour.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetBarTest {

    private static View draw(int layout) {
        Context ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putInt("theme", UiKit.THEME_CALM_GLASS).putString("hids", "0").putString("h0", "مستشفى").commit();
        Calendar c = Calendar.getInstance();
        ShiftWidget.Day day = new ShiftWidget.Day(c, new ArrayList<int[]>(Arrays.asList(new int[]{0, 0, 0, 0})));
        RemoteViews rv = ShiftWidget.render(ctx, new ShiftWidget.Data(false,
                new ShiftWidget.Day[]{day, null, null}), layout);
        View root = android.view.LayoutInflater.from(ctx).inflate(layout, null);
        rv.reapply(ctx, root);
        root.measure(View.MeasureSpec.makeMeasureSpec(dp(ctx, 250), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(dp(ctx, 130), View.MeasureSpec.EXACTLY));
        root.layout(0, 0, dp(ctx, 250), dp(ctx, 130));
        return root;
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    @Test public void theMarkIsABarWithTheLetterBesideIt() {
        for (int layout : new int[]{R.layout.widget, R.layout.widget_m, R.layout.widget_l}) {
            Context ctx = RuntimeEnvironment.getApplication();
            View root = draw(layout);
            View bar = root.findViewById(R.id.w_badge0);
            TextView code = (TextView) root.findViewById(R.id.w_code0);
            assertNotNull("layout " + layout + " has the bar", bar);
            assertNotNull("layout " + layout + " has the letter", code);
            assertEquals("the bar is a thin bar, not a square: " + bar.getWidth() + "x" + bar.getHeight(),
                    dp(ctx, 4), bar.getWidth());
            assertTrue("and it is taller than it is wide", bar.getHeight() > bar.getWidth());
            assertTrue("the letter is outside the bar",
                    ((ViewGroup) code.getParent()).getId() != R.id.w_badge0);
            // the reading side: in Arabic the letter is to the left of the bar, in English to its right
            boolean rtl = root.findViewById(R.id.w_root).getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
            if (rtl)
                assertTrue("and stands on the reading side of it: bar starts at " + bar.getLeft()
                        + ", letter ends at " + code.getRight(), code.getRight() <= bar.getLeft());
            else
                assertTrue("and stands after it: bar ends at " + bar.getRight() + ", letter starts at " + code.getLeft(),
                        code.getLeft() >= bar.getRight());
            assertTrue("the letter carries its text", String.valueOf(code.getText()).length() > 0);
            // one visible row does not stretch into the room the hidden rows left: the row keeps its own height and
            // the widget's own background shows under it
            assertTrue("the row keeps its height: " + root.findViewById(R.id.w_r0).getHeight(),
                    root.findViewById(R.id.w_r0).getHeight() < dp(ctx, 90));
        }
    }
}
