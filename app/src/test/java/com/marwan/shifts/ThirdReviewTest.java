package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The third review, held by the line that fixes each item: one count for the meter and the ring, a card edge wherever
 * the separation guard asks for one, and a hero step that comes from the look instead of a literal.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ThirdReviewTest {

    private static String src(String name) throws Exception {
        return new String(java.nio.file.Files.readAllBytes(
                new java.io.File("src/main/java/com/marwan/shifts/" + name).toPath()), "UTF-8");
    }

    @Test public void theMeterAndTheRingCountTheSameShifts() throws Exception {
        String s = src("TodayScreen.java");
        assertTrue("the bar counts what the ring counts",
                s.contains("new HospitalMeter.Bar(a, at.roster > 0 ? at.counted() / at.roster : 0"));
        assertTrue("and the strip",
                s.contains("new HospitalMeter.Strip(a, (int) Math.round(at.counted())"));
        assertTrue("and the gauge",
                s.contains("new HospitalMeter.Gauge(a, at.roster > 0 ? at.counted() / at.roster : 0"));
        assertTrue("and the words it says out loud",
                s.contains("DataLayer.numLoc(at.counted()) + \" / \" + DataLayer.numLoc(at.roster)"));
        assertFalse("no meter reads attended while the ring counts the leave",
                s.contains("at.attended / at.roster"));
    }

    @Test public void cardsKeepTheirEdgeWhereTheGuardAsksForOne() throws Exception {
        String t = src("TodayScreen.java");
        assertTrue("a stacked card takes the look's line when the guard asks for one",
                t.contains("a.box(sk().card, UiKit.guardBorderDp() > 0 ? sk().line : 0, sk().m.radius)"));
        assertTrue("and the panel takes the look's corner, line and guard",
                t.contains("Glass.solidBox(sk().m.radius, UiKit.al(0x0C, sk().txt), "
                        + "UiKit.guardBorderDp() > 0 ? sk().line : 0, UiKit.guardBorderDp())"));
        String u = src("UiKit.java");
        assertFalse("a card's edge no longer follows the look's bordered flag",
                u.contains("(M.bordered ? skin().line : 0)"));
        assertTrue("it follows the separation guard",
                u.contains("stroke != 0 ? stroke : (guardBorderDp() > 0 ? skin().line : 0)"));
    }

    @Test public void theHeroStepComesFromTheLook() throws Exception {
        assertTrue("applyTheme sets the hero from the layout with the rest of the scale",
                src("UiKit.java").contains("T_HERO = lay.display;"));
    }
}
