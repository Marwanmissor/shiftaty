package com.marwan.shifts;

import android.content.res.Configuration;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertTrue;

/**
 * The calendar cell grows with the phone's text scale. It used to be a fixed 56 dp, which held the day number and
 * the code at the default size only; the reviewers asked whether it still clips at a large font.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class CellScaleTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
    }

    private int cellHeight(float scale) {
        Configuration c = new Configuration(a.getResources().getConfiguration());
        c.fontScale = scale;
        a.getResources().updateConfiguration(c, a.getResources().getDisplayMetrics());
        return new CalendarScreen(a).cellLp().height;
    }

    @Test public void theCellGrowsWithTheTextScale() {
        int atOne = cellHeight(1f);
        int atLarge = cellHeight(1.3f);
        assertTrue("the default cell is at least 56dp", atOne >= a.dp(56));
        assertTrue("and a 1.3 scale makes it taller, not the same: " + atOne + " -> " + atLarge, atLarge > atOne);
        assertTrue("roughly in proportion", atLarge >= Math.round(atOne * 1.25f));
    }
}
