package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A second track travels with the hospital it belongs to, in the cards as well as in the grid.
 *
 * The grid kept the track's shifts when the parent was ticked (it reads parentOf), but the card loop only walked the
 * ticked ids, so the track's shifts were in the calendar and in neither the cards, the colour key nor the summary
 * (Gemini on 03c92bb, 26 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PaintCardsFollowTracksTest {

    @Test public void aTickedHospitalBringsItsTrackIntoTheCards() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0,1").putString("h0", "مستشفى أ").putString("h1", "مستشفى أ")
                .putInt("htu_0", 12).putInt("htu_1", 12).putInt("hp1", 0).commit();
        a.hidsC = null;
        Calendar d = (Calendar) a.periodStart().clone();
        List<int[]> l = a.shiftsOn(a.key(d));
        a.putShift(a.key(d), l, 0, 1);      // a shift on the track, not on the parent
        a.saveShifts(a.key(d), l);

        Set<Integer> only = new HashSet<>();
        only.add(0);                        // he ticked the hospital, not the track
        RosterPaint.Model m = RosterPaint.of(a, only);

        assertNotNull("the page is built", m);
        // the hospital he ticked and the track that belongs to it: two cards, and the track's own shift on it
        assertEquals("a ticked hospital brings its track: " + names(a, m), 2, m.cards.size());
        double roster = 0;
        for (RosterPaint.Card c : m.cards) roster += c.at.roster;
        assertTrue("and the track's shift is counted on a card, not only in the grid: " + names(a, m), roster > 0.5);
    }

    private static String names(MainActivity a, RosterPaint.Model m) {
        StringBuilder b = new StringBuilder();
        for (RosterPaint.Card c : m.cards) b.append(c.name).append(" | ");
        return b.toString();
    }
}
