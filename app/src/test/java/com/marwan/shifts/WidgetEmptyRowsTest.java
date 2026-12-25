package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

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
 * A row with no day on it is not drawn (the beta5 work order, phase 5: hide the empty rows instead of leaving empty
 * cards). When none of the three days has a record, the first row keeps the one sentence that says so.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetEmptyRowsTest {

    private static View draw(ShiftWidget.Data d) {
        Context ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putInt("theme", UiKit.THEME_CALM_GLASS).putString("hids", "0").putString("h0", "مستشفى").commit();
        RemoteViews rv = ShiftWidget.render(ctx, d, R.layout.widget);
        View root = android.view.LayoutInflater.from(ctx).inflate(R.layout.widget, null);
        rv.reapply(ctx, root);
        return root;
    }

    private static ShiftWidget.Day today() {
        Calendar c = Calendar.getInstance();
        return new ShiftWidget.Day(c, new ArrayList<int[]>(Arrays.asList(new int[]{0, 0, 0, 0})));
    }

    @Test public void aRowWithNoDayIsTakenOut() {
        View root = draw(new ShiftWidget.Data(false, new ShiftWidget.Day[]{today(), null, null}));
        assertEquals("today is drawn", View.VISIBLE, root.findViewById(R.id.w_r0).getVisibility());
        assertEquals("the empty second row is taken out", View.GONE, root.findViewById(R.id.w_r1).getVisibility());
        assertEquals("and so is the third", View.GONE, root.findViewById(R.id.w_r2).getVisibility());
    }

    @Test public void aDayWithAShiftKeepsItsRow() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, 1);
        ShiftWidget.Day tomorrow = new ShiftWidget.Day(c, new ArrayList<int[]>(Arrays.asList(new int[]{1, 0, 0, 0})));
        View root = draw(new ShiftWidget.Data(false, new ShiftWidget.Day[]{today(), tomorrow, null}));
        assertEquals("tomorrow keeps its row", View.VISIBLE, root.findViewById(R.id.w_r1).getVisibility());
        assertEquals("the third has nothing and is taken out", View.GONE, root.findViewById(R.id.w_r2).getVisibility());
    }

    @Test public void withNoDayAtAllTheFirstRowStillSaysSo() {
        View root = draw(new ShiftWidget.Data(false, new ShiftWidget.Day[]{null, null, null}));
        assertEquals("the first row stays", View.VISIBLE, root.findViewById(R.id.w_r0).getVisibility());
        TextView info = (TextView) root.findViewById(R.id.w_info0);
        assertNotNull(info);
        assertEquals("and carries the one sentence", Loc.s(R.string.widget_none), String.valueOf(info.getText()));
        assertEquals("the second row is taken out", View.GONE, root.findViewById(R.id.w_r1).getVisibility());
        assertEquals("and the third", View.GONE, root.findViewById(R.id.w_r2).getVisibility());
    }
}
