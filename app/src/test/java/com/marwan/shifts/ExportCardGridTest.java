package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The card and the grid under it are the same page: whatever the card says a hospital has, the grid must print that
 * many shift cells for it, and a hospital with nothing in the roster says it once.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ExportCardGridTest {

    @Before public void fresh() { RosterDb.reset(); }

    /** Every card's roster figure, in the hospital's own units, against the cells the grid prints for it. */
    @Test public void everyCardCountsTheCellsItsGridPrints() {
        MainActivity a = ExportRosterSwitchTest.twoRosters();
        for (int r = 1; r <= 2; r++) {
            a.expRoster = r;
            a.resetPick();
            RosterPaint.Model m = RosterPaint.of(a, a.expPick);
            List<Integer> hs = new ArrayList<>(a.expPick);
            Collections.sort(hs);
            assertEquals("one card per ticked hospital", hs.size(), m.cards.size());
            for (int i = 0; i < hs.size(); i++) {
                int h = hs.get(i);
                double cells = 0;
                for (RosterPaint.Day d : m.days) {
                    for (int[] s : d.shifts) {
                        if (ShiftStore.off(s[0]) || s[1] != h) continue;
                        cells += DataLayer.unitsOf(MainActivity.KIND_HOURS[s[0]], a.unitOf(h));
                    }
                }
                assertEquals("roster " + r + ", " + m.cards.get(i).name + ": the card and its cells",
                        cells, m.cards.get(i).at.roster, 1e-6);
            }
        }
    }

    /** A hospital with no shifts on the page carries one line, the attended-of-total one, not two saying the same. */
    @Test public void aHospitalWithNoShiftsSaysItOnce() {
        MainActivity a = ExportRosterSwitchTest.twoRosters();
        a.expRoster = 1;
        a.resetPick();
        RosterPaint.Model m = RosterPaint.of(a, a.expPick);
        Attendance empty = null;
        for (RosterPaint.Card c : m.cards) if (!c.at.hasRoster()) empty = c.at;
        assertTrue("the fixture leaves one hospital with nothing in the roster", empty != null);
        assertNull("no second line above the divider", DataLayer.coverageLineOnPage(empty));
        assertEquals("and the attended line keeps its own zero form",
                Loc.f(R.string.att_line, DataLayer.unitNum(0), DataLayer.shiftsCount(0)),
                DataLayer.attendedLineOnPage(empty));
        // a hospital that does have shifts keeps both lines
        for (RosterPaint.Card c : m.cards) {
            if (!c.at.hasRoster()) continue;
            assertTrue(DataLayer.coverageLineOnPage(c.at) != null);
        }
    }
}
