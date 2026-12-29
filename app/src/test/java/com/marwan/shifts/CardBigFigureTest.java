package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The printed card and the text he shares both say the roster against the target, and both used the plain roster while
 * the coverage line under them decided with the effective one. A leave he has to make up comes off the roster that is
 * compared with the target, so both have to print that same figure: fifteen of fifteen above a line that calls the
 * roster one short is the contradiction he ruled against on the Insights line, one surface over.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CardBigFigureTest {

    /** A roster of 15 with one leave he has to make up, against a target of 15. */
    private Attendance deducted() { return new Attendance(10, 15, TargetCount.of(15, 1), 1); }

    @Test public void theBigFigureIsTheRosterTheLineCompares() {
        Loc.attach(org.robolectric.RuntimeEnvironment.getApplication());
        Attendance at = deducted();
        String big = DataLayer.bigFigure(at);
        assertEquals("the card's big figure is the effective roster, 14 of 15: " + big,
                Loc.f(R.string.stat_of, DataLayer.unitNum(at.effectiveRoster()), DataLayer.unitNum(15)), big);
    }

    @Test public void theSharedTextCarriesTheSameFigureAsTheCard() {
        MainActivity a = HospitalsMatrixTest.open(1, "ar", 0);
        Loc.attach(org.robolectric.RuntimeEnvironment.getApplication());
        Attendance at = deducted();
        RosterPaint.Card c = new RosterPaint.Card();
        c.name = "مستشفى";
        c.at = at;
        String text = a.cardsText(java.util.Collections.singletonList(c));
        assertTrue("the shared line prints the effective roster first, 14: " + text,
                text.contains(": " + DataLayer.shiftsCount(at.effectiveRoster()) + " / "));
    }
}
