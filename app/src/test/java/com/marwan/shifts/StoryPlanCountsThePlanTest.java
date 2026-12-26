package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

/**
 * A story headed «وضع الخطة» carries the plan's figures.
 *
 * The week line under the story aggregated the actual roster whichever story was drawn, so the plan picture printed
 * the plan's rows above a summary of the roster he is living: two rosters on one page (Gemini, 90).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class StoryPlanCountsThePlanTest {

    @Test public void thePlanStoryCountsThePlan() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);                       // the roster he is living, on the actual layer
        Calendar ws = a.ex.weekStart(0);
        // the plan for that week: one day shift every day, a week the actual roster does not hold
        a.reqMode = true;
        for (int i = 0; i < 7; i++) {
            Calendar c = (Calendar) ws.clone();
            c.add(Calendar.DAY_OF_MONTH, i);
            String k = a.key(c);
            List<int[]> l = a.shiftsOnL("r_", k);
            a.putShift(k, l, 0, 0);
            a.saveShifts(k, l);
        }
        a.reqMode = false;

        double perDay = DataLayer.unitsOf(MainActivity.KIND_HOURS[0], a.unitOf(0));
        String planShifts = DataLayer.shiftsCount(7 * perDay);
        String plan = a.ex.storyWeekLine(0, true);
        String actual = a.ex.storyWeekLine(0, false);
        System.out.println("STORY plan=[" + plan + "] actual=[" + actual + "] want=" + planShifts);
        assertTrue("the plan story counts the plan's " + planShifts, plan.contains(planShifts));
        assertFalse("and not the actual week's own figures", plan.equals(actual));
    }
}
