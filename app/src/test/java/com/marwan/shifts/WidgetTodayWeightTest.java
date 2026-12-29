package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.View;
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
 * Today carries the row's own ink instead of the label colour, and no extra size. It used to stand one step larger
 * than the days under it (the beta5 work order, phase 5); he read that as the day word outweighing his shift, so the
 * three day labels now share one size and the shift is what reads first.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetTodayWeightTest {

    private static View draw() {
        Context ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putInt("theme", UiKit.THEME_CALM_GLASS).putString("hids", "0").putString("h0", "مستشفى").commit();
        Calendar c0 = Calendar.getInstance();
        Calendar c1 = (Calendar) c0.clone();
        c1.add(Calendar.DAY_OF_MONTH, 1);
        Calendar c2 = (Calendar) c0.clone();
        c2.add(Calendar.DAY_OF_MONTH, 2);
        ShiftWidget.Day[] days = new ShiftWidget.Day[]{
                new ShiftWidget.Day(c0, new ArrayList<int[]>(Arrays.asList(new int[]{0, 0, 0, 0}))),
                new ShiftWidget.Day(c1, new ArrayList<int[]>(Arrays.asList(new int[]{1, 0, 0, 0}))),
                new ShiftWidget.Day(c2, new ArrayList<int[]>(Arrays.asList(new int[]{0, 0, 0, 0})))};
        RemoteViews rv = ShiftWidget.render(ctx, new ShiftWidget.Data(false, days), R.layout.widget);
        View root = android.view.LayoutInflater.from(ctx).inflate(R.layout.widget, null);
        rv.reapply(ctx, root);
        return root;
    }

    @Test public void todayCarriesItsOwnInkAndNoExtraSize() {
        View root = draw();
        TextView day0 = (TextView) root.findViewById(R.id.w_day0);
        TextView day1 = (TextView) root.findViewById(R.id.w_day1);
        TextView day2 = (TextView) root.findViewById(R.id.w_day2);
        float s0 = day0.getTextSize(), s1 = day1.getTextSize(), s2 = day2.getTextSize();
        assertEquals("every day label is the same size: the shift is what reads first", s1, s0, 0.01f);
        assertEquals("and the days after it are the same size", s1, s2, 0.01f);
        assertEquals("today is in the row's ink", day1.getCurrentTextColor(), day2.getCurrentTextColor());
        assertTrue("which is not the label colour the other days use",
                day0.getCurrentTextColor() != day1.getCurrentTextColor());
    }
}
