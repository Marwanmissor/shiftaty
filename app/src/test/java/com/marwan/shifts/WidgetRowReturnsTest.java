package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RemoteViews;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;

/**
 * A row that disappears comes back. The widget reuses the views it already has, so a row this code hides on one
 * update stays hidden on the next unless the update says otherwise - the fault the review found on the head that had
 * just hidden the empty rows.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetRowReturnsTest {

    private static ShiftWidget.Day day(int plusDays) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, plusDays);
        return new ShiftWidget.Day(c, new ArrayList<int[]>(Arrays.asList(new int[]{0, 0, 0, 0})));
    }

    @Test public void aRowThatVanishedComesBackWhenItHasADay() {
        Context ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putInt("theme", UiKit.THEME_CALM_GLASS).putString("hids", "0").putString("h0", "مستشفى").commit();
        // the same host, applied twice: this is what the launcher does when the widget updates
        View root = android.view.LayoutInflater.from(ctx).inflate(R.layout.widget, null);
        FrameLayout host = new FrameLayout(ctx);
        host.addView(root);

        RemoteViews empty = ShiftWidget.render(ctx, new ShiftWidget.Data(false,
                new ShiftWidget.Day[]{day(0), null, null}), R.layout.widget);
        empty.reapply(ctx, root);
        assertEquals("with nothing tomorrow the row is gone", View.GONE, root.findViewById(R.id.w_r1).getVisibility());

        RemoteViews full = ShiftWidget.render(ctx, new ShiftWidget.Data(false,
                new ShiftWidget.Day[]{day(0), day(1), day(2)}), R.layout.widget);
        full.reapply(ctx, root);
        assertEquals("and it comes back when there is a day on it", View.VISIBLE,
                root.findViewById(R.id.w_r1).getVisibility());
        assertEquals("and so does the third", View.VISIBLE, root.findViewById(R.id.w_r2).getVisibility());
    }
}
