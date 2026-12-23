package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Every shift on a day prints its clock range, not its length in hours (reviewer item 4).
 *
 * Only the first row of the day sheet was given the clock; the second and third printed «(٦ ساعة)», which is the one
 * thing this app never shows - a shift is a start and an end, and a length in hours is how two shifts of different
 * kinds get added together.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DaySheetShiftLineTest {

    /** The two shapes a length in hours used to take: the word, and the old «(٦ س)» abbreviation. */
    private static final String[] HOURS = {"ساعة", " س)"};

    @Test public void aSecondShiftPrintsItsClockRangeAndNoHours() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        String line = ((DialogLayer) a).shiftLine(new int[]{5, 0});
        assertTrue("the row carries the clock: " + line, line.contains(DialogLayer.span(5)));
        assertTrue("and the shift's own start on it", line.contains(TodayScreen.hhmm(ShiftStore.START_MIN[5])));
        for (String hours : HOURS) {
            assertFalse("never a length in hours, not «" + hours + "»: " + line, line.contains(hours));
        }
    }

    @Test public void theSpanIsTheShiftsOwnStartAndEnd() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        assertTrue("an X runs from its own start to its end",
                DialogLayer.span(5).contains(TodayScreen.hhmm(ShiftStore.START_MIN[5]))
                        && DialogLayer.span(5).contains(TodayScreen.hhmm(ShiftStore.END_MIN[5])));
        assertTrue("a night shift says it runs into tomorrow", DialogLayer.span(1).contains("+"));
    }

    @Test public void anOffDayIsStillNamedByItsOwnWord() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        String line = ((DialogLayer) a).shiftLine(new int[]{3, 0});
        assertTrue("an Off day is its name", line.contains(MainActivity.KIND_NAME[3]));
        assertFalse("and carries no clock", line.contains("–"));
    }
}
