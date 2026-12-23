package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The answers under a shift that has begun, on Android 5 to 7.
 *
 * Those chips were built with setAutoSizeTextTypeUniformWithConfiguration, which arrived in API 26, and the chips are
 * only added once the shift has started: on 21 to 25 the first shift to begin threw NoSuchMethodError and took the
 * Today screen with it. The screen was fine all morning and died at the start of a shift, which is the worst moment
 * for it to go. The call is now behind the version check the rest of the app already uses.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 21, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TodayOldAndroidTest {

    private MainActivity app() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        return a;
    }

    /** The chip the screen draws for an answer: it must build on a phone that has no autosize at all. */
    @Test public void anAnswerChipBuildsOnAndroid5() {
        MainActivity a = app();
        TodayScreen t = new TodayScreen(a);
        LinearLayout row = new LinearLayout(a);
        t.chipBtn(row, Loc.s(R.string.st_early), 0, ShiftStore.ST_EARLY, a.skin().green, () -> { });
        assertEquals("one chip in the row", 1, row.getChildCount());
        View chip = row.getChildAt(0);
        assertTrue("and it is a label", chip instanceof TextView);
        assertEquals("it keeps its one line", 1, ((TextView) chip).getMaxLines());
        assertNotNull("and its own words", ((TextView) chip).getText());
    }

    /** The whole answer block: two rows of chips, built the way the screen builds it once a shift has begun. */
    @Test public void theAnswersUnderAStartedShiftBuildOnAndroid5() {
        MainActivity a = app();
        TodayScreen t = new TodayScreen(a);
        Calendar day = a.today();
        List<int[]> day0 = new ArrayList<int[]>();
        day0.add(new int[]{0, 0});
        View chips = t.focusChips(day0.get(0), day);
        assertTrue("the block is a column of chip rows", chips instanceof LinearLayout);
        LinearLayout col = (LinearLayout) chips;
        assertTrue("with the five answers in it: " + col.getChildCount(), col.getChildCount() >= 2);
    }
}
