package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * Deleting a roster (his voice note, 24 December): a long press on the name opens it, the confirmation names what is
 * inside and says the truth about what goes, and the last roster never goes.
 *
 * The truth in this data model: a shift belongs to a hospital, and a roster only selects hospitals. So deleting a
 * roster takes the roster and its name and nothing else - the hospitals, their units, their targets and every day
 * written on them stay, and a hospital that was only in the deleted roster moves to the one that is left.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterDeleteTest {

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0,1")
                .putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                .putString("h1", "الجوي").putInt("htu_1", 12).putString("hrs1", "1,2")
                .putInt("roster", 1).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void theRosterGoesAndTheHospitalsAndTheirDaysStay() {
        MainActivity a = open();
        Calendar day = a.today();
        String k = a.key(day);
        List<int[]> l = new ArrayList<>(a.shiftsOn(k));
        a.putShift(k, l, 1, 0);
        a.saveShifts(k, l);
        assertFalse("the day holds a shift before the delete", a.shiftsOn(k).isEmpty());
        assertTrue("roster 2 exists", a.rosters().contains(2));
        a.deleteRoster(2);
        assertFalse("roster 2 is gone", a.rosters().contains(2));
        assertTrue("the hospital that was only in it is still here", a.allHids().contains(0));
        assertTrue("the shared hospital is still here", a.allHids().contains(1));
        assertTrue("and it is still in roster 1", a.inRoster(1, 1));
        assertFalse("the day is untouched", a.shiftsOn(k).isEmpty());
        assertEquals("the shift still belongs to its hospital", 0, a.shiftsOn(k).get(0)[1]);
    }

    /**
     * The ticked box is the only path that can delete a hospital at all, and a hospital another roster still holds
     * is refused there: deleting a roster takes the roster, never a place that is on both.
     */
    @Test public void aTickedHospitalThatAnotherRosterHoldsSurvives() {
        MainActivity a = open();
        String k = a.key(a.today());
        List<int[]> l = new ArrayList<>(a.shiftsOn(k));
        a.putShift(k, l, 1, 1);   // a day on الجوي, the hospital that sits in both rosters
        a.saveShifts(k, l);
        int before = a.shiftsOn(k).size();
        assertTrue("the hospital is in both rosters", a.sharedHosp(1));
        a.deleteRosterWith(2, new ArrayList<>(Arrays.asList(1)));   // he ticks it on the way out
        assertFalse("roster 2 is gone", a.rosters().contains(2));
        assertTrue("the hospital another roster holds is still on the phone", a.allHids().contains(1));
        assertTrue("and still in roster 1", a.inRoster(1, 1));
        assertEquals("and its day is untouched", before, a.shiftsOn(k).size());
        assertFalse("its hospital is still on the phone", a.allHids().isEmpty());
    }

    @Test public void theLastRosterIsNeverDeleted() {
        MainActivity a = open();
        a.deleteRoster(2);
        int left = a.rosters().size();
        assertEquals("one roster is left", 1, left);
        a.deleteRoster(1);
        assertEquals("and it stays", 1, a.rosters().size());
        assertTrue("its hospital is still on the phone", a.allHids().contains(0));
    }

    @Test public void theConfirmationSaysItInHisOwnWordsInHisOwnOrder() {
        MainActivity a = open();
        String k = a.key(a.today());
        List<int[]> l = new ArrayList<>(a.shiftsOn(k));
        a.putShift(k, l, 1, 1);   // a shift on الجوي, the hospital that is in both rosters
        a.saveShifts(k, l);
        String body = a.rosterDeleteBody(2);
        String hospitals = Loc.f(R.string.roster_del_has, "").trim();
        assertTrue("it names the hospitals inside: " + body, body.contains("الجوي"));
        assertTrue("it counts the shifts it holds: " + body, body.contains("شيفت مسجّل"));
        assertTrue("it says what goes, and that the hospitals stay: " + body,
                body.contains(Loc.s(R.string.roster_del_gone)));
        assertFalse("it does not claim the data is lost: " + body, body.contains("هتطير"));
        assertTrue("and asks him once more: " + body, body.contains(Loc.s(R.string.roster_del_again)));
        int atHosp = body.indexOf("الجوي");
        int atShifts = body.indexOf("شيفت مسجّل");
        int atGone = body.indexOf(Loc.s(R.string.roster_del_gone));
        int atAgain = body.indexOf(Loc.s(R.string.roster_del_again));
        assertTrue("the hospitals come first", atHosp >= 0 && atHosp < atShifts);
        assertTrue("then the shifts", atShifts < atGone);
        assertTrue("then the two lines in his order", atGone < atAgain);
        assertFalse("nothing is said after his last line", body.substring(atAgain).contains("\n"));
        assertTrue("the title asks in his words", Loc.f(R.string.roster_del_title, "x").contains("متأكد عايز تحذف روستر"));
    }

    @Test public void aTapOutsideCancelsAndDeletesNothing() {
        MainActivity a = open();
        int before = a.rosters().size();
        a.confirmDeleteRoster(2);
        android.app.Dialog d = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertTrue("the sheet is showing", d.isShowing());
        // the safe answer: cancelling it, the way a tap outside or the back key does, deletes nothing
        d.cancel();
        assertEquals("no roster was deleted by dismissing it", before, a.rosters().size());
    }
}
