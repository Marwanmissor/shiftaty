package com.marwan.shifts;

import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** The statistics screen after «تفاصيل الدورة» came out, in both languages, so the gap can be looked at. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StatsShotTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();

    /**
     * The clock the counts are read against, pinned to the last minute of today.
     *
     * Left to the real clock, a run between midnight and the start of his shift counted that shift as not begun, so
     * the screen printed one shift fewer than the period holds - on the 1st of a month, every time. The screen and the
     * model were both right and both smaller; the fixture is what changed with the hour.
     */
    @org.junit.Before public void pinTheClock() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(java.util.Calendar.HOUR_OF_DAY, 23); c.set(java.util.Calendar.MINUTE, 59);
        c.set(java.util.Calendar.SECOND, 0); c.set(java.util.Calendar.MILLISECOND, 0);
        PeriodAgg.NOW = c.getTimeInMillis();
    }

    @org.junit.After public void unpinTheClock() {
        PeriodAgg.NOW = 0;
    }

    /** The block is gone, and the four counts it alone carried are in the attendance card instead. */
    @Test public void theCycleDetailsBlockIsGoneAndItsShiftCountsMoved() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        ShotTest.seedTargets(a);
        a.tab = 2;
        a.render();
        StringBuilder all = new StringBuilder();
        collect(a.getWindow().getDecorView(), all);
        String screen = all.toString();
        assertFalse("«تفاصيل الدورة» is gone", screen.contains("تفاصيل الدورة"));
        assertFalse("the summed type line is gone", screen.contains("AC / BC"));
        boolean perHospital = false;
        for (String line : screen.split("\n"))
            if (line.contains(":") && (line.contains(" N ") || line.contains(" D ") || line.contains(" X "))) perHospital = true;
        assertTrue("the counts are one line per hospital now: " + screen, perHospital);
        assertFalse("the weekend line went with it", screen.contains("ويكند"));
        assertFalse("and the longest chain went with it", screen.contains("أطول سلسلة"));
    }

    /**
     * The counts the screen prints are the counts the period holds, per hospital and per kind, compared as numbers
     * rather than as words: each hospital's line has to be its name, a colon and exactly the kinds line the model
     * builds for it. A grep for " D " only proved that some letter stood somewhere in a line.
     */
    @Test public void theCountsOnTheScreenAreTheCountsInThePeriod() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        ShotTest.seedTargets(a);
        a.tab = 2;
        a.render();
        StringBuilder all = new StringBuilder();
        collect(a.getWindow().getDecorView(), all);
        String screen = all.toString();
        Extras.St s = a.ex.stats();
        int lines = 0;
        for (int h : a.hids()) {
            String kinds = a.ex.kindsLine(s, h);
            if (kinds.length() == 0) continue;
            String want = a.hospName(h) + ": " + kinds;
            assertTrue("the hospital's line prints its own kinds and counts: " + want, screen.contains(want));
            lines++;
        }
        assertTrue("the fixture has at least one hospital with shifts", lines > 0);
    }

    static void collect(android.view.View v, StringBuilder out) {
        if (v instanceof android.widget.TextView) out.append(((android.widget.TextView) v).getText()).append('\n');
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    @Test public void theStatisticsScreen() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            MainActivity a = ShotTest.open(loc, UiKit.THEME_LIGHT, true);
            ShotTest.seed(a);
            ShotTest.seedPrev(a);
            ShotTest.seedTargets(a);
            a.tab = 2;
            a.render();
            ShotTest.shot(a, "stats-" + (loc.startsWith("ar") ? "ar" : "en"));
        }
    }
}
