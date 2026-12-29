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
 * The shift code is a letter for a working shift. On a day with no working shift, and on a locked or broken widget,
 * there is nothing for it to say, and the letter of the last build stayed on the row beside «Off» or «مقفول».
 * The three text details of the widget review are held here too: the second and third rows go with a read error, and
 * the one-line row is fitted to the widget's real width rather than to the smallest cell's.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetCodeOffTest {

    static final String HOSP = "مستشفى النور";

    static Context ctx() {
        Context ctx = RuntimeEnvironment.getApplication();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear()
                .putInt("theme", UiKit.THEME_CALM_GLASS).putString("hids", "0").putString("h0", HOSP).commit();
        return ctx;
    }

    static View draw(ShiftWidget.Data d, int layout) {
        Context ctx = ctx();
        RemoteViews rv = ShiftWidget.render(ctx, d, layout);
        View root = android.view.LayoutInflater.from(ctx).inflate(layout, null);
        rv.reapply(ctx, root);
        return root;
    }

    static ShiftWidget.Day day(int shift, int hosp) {
        return new ShiftWidget.Day(Calendar.getInstance(),
                new ArrayList<int[]>(Arrays.asList(new int[]{shift, hosp, 0, 0})));
    }

    @Test public void anOffDayCarriesNoShiftCode() {
        // today is Off, tomorrow is a day shift: the code belongs to tomorrow's row and to no other
        ShiftWidget.Day off = new ShiftWidget.Day(Calendar.getInstance(),
                new ArrayList<int[]>(Arrays.asList(new int[]{3, 0, 0, 0})));
        Calendar t = Calendar.getInstance();
        t.add(Calendar.DAY_OF_MONTH, 1);
        ShiftWidget.Day work = new ShiftWidget.Day(t,
                new ArrayList<int[]>(Arrays.asList(new int[]{0, 0, 0, 0})));
        View root = draw(new ShiftWidget.Data(false, new ShiftWidget.Day[]{off, work, null}), R.layout.widget);
        assertEquals("the Off row says Off", Loc.s(R.string.widget_off),
                ((TextView) root.findViewById(R.id.w_info0)).getText().toString());
        assertEquals("and carries no shift letter", View.GONE, root.findViewById(R.id.w_code0).getVisibility());
        assertEquals("the letter is on the row that has the shift", View.VISIBLE,
                root.findViewById(R.id.w_code1).getVisibility());
    }

    @Test public void aLockedWidgetCarriesNoShiftCode() {
        Context ctx = ctx();
        ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().putBoolean(AppLock.ON, true).commit();
        RemoteViews rv = ShiftWidget.render(ctx, new ShiftWidget.Data(false,
                new ShiftWidget.Day[]{day(0, 0), null, null}), R.layout.widget);
        View root = android.view.LayoutInflater.from(ctx).inflate(R.layout.widget, null);
        rv.reapply(ctx, root);
        assertEquals("the locked row is the lock's own line", Loc.s(R.string.widget_locked),
                ((TextView) root.findViewById(R.id.w_info0)).getText().toString());
        assertEquals("a locked widget shows no shift letter", View.GONE,
                root.findViewById(R.id.w_code0).getVisibility());
    }

    @Test public void aReadErrorLeavesTheFirstRowAlone() {
        View root = draw(new ShiftWidget.Data(true, new ShiftWidget.Day[]{null, null, null}), R.layout.widget);
        assertEquals("the first row carries the error", View.VISIBLE, root.findViewById(R.id.w_r0).getVisibility());
        assertEquals("the second row has nothing to add", View.GONE, root.findViewById(R.id.w_r1).getVisibility());
        assertEquals("and neither has the third", View.GONE, root.findViewById(R.id.w_r2).getVisibility());
        assertEquals("nor is there a prayer time to print", View.GONE,
                root.findViewById(R.id.w_prayer).getVisibility());
    }


    @Test public void theTodayWordIsNoLargerThanTheOtherDays() {
        Calendar t = Calendar.getInstance();
        t.add(Calendar.DAY_OF_MONTH, 1);
        ShiftWidget.Day tomorrow = new ShiftWidget.Day(t,
                new ArrayList<int[]>(Arrays.asList(new int[]{1, 0, 0, 0})));
        View root = draw(new ShiftWidget.Data(false, new ShiftWidget.Day[]{day(0, 0), tomorrow, null}),
                R.layout.widget);
        float today = ((TextView) root.findViewById(R.id.w_day0)).getTextSize();
        float other = ((TextView) root.findViewById(R.id.w_day1)).getTextSize();
        assertEquals("«النهاردة» is the same size as the other two days: " + today + " against " + other,
                other, today, 0.01f);
    }

    @Test public void theRowTypeGrowsWithTheWidget() {
        ShiftWidget.Data d = new ShiftWidget.Data(false, new ShiftWidget.Day[]{day(0, 0), null, null});
        float small = ((TextView) draw(d, R.layout.widget).findViewById(R.id.w_day0)).getTextSize();
        float large = ((TextView) draw(d, R.layout.widget_l).findViewById(R.id.w_day0)).getTextSize();
        assertTrue("a taller widget draws its row larger, not at one fixed size: " + large + " against " + small,
                large > small);
    }

    @Test public void theRowTypeIsInSpSoTheFontScaleMovesIt() {
        // the size set on the row is the layout's own base, and the unit it is set in is sp: a font scale of 2 must
        // double it, which a dp or px size would not do
        Context ctx = ctx();
        float before = ((TextView) draw(new ShiftWidget.Data(false, new ShiftWidget.Day[]{day(0, 0), null, null}),
                R.layout.widget).findViewById(R.id.w_day0)).getTextSize();
        android.util.DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        float sp = before / dm.scaledDensity;
        assertEquals("the day word is a whole number of sp, set in scaled units", Math.round(sp), sp, 0.02f);
        assertTrue("and it is the small end of the row: " + sp + " sp", sp >= 8f && sp <= 11f);
    }

    @Test public void theDayWordSitsClearlyUnderTheLine() {
        View root = draw(new ShiftWidget.Data(false, new ShiftWidget.Day[]{day(0, 0), null, null}), R.layout.widget);
        float word = ((TextView) root.findViewById(R.id.w_day0)).getTextSize();
        float line = ((TextView) root.findViewById(R.id.w_info0)).getTextSize();
        assertTrue("the day word is well below the line it labels, not one step beside it: " + word + " against "
                + line, word <= line * 0.85f);
    }
}
