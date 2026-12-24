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

    @Test public void theLastRosterIsNeverDeleted() {
        MainActivity a = open();
        a.deleteRoster(2);
        int left = a.rosters().size();
        assertEquals("one roster is left", 1, left);
        a.deleteRoster(1);
        assertEquals("and it stays", 1, a.rosters().size());
        assertTrue("its hospital is still on the phone", a.allHids().contains(0));
    }

    @Test public void theConfirmationNamesWhatIsInsideAndSaysWhatGoes() {
        MainActivity a = open();
        String k = a.key(a.today());
        List<int[]> l = new ArrayList<>(a.shiftsOn(k));
        a.putShift(k, l, 1, 1);   // a shift on الجوي, the hospital that is in both rosters
        a.saveShifts(k, l);
        String body = a.rosterDeleteBody(2);
        assertTrue("it names the hospital inside: " + body, body.contains("الجوي"));
        assertTrue("it counts the shifts on it, in the screen's own digits: " + body, body.contains("\u0661 \u0634\u064a\u0641\u062a"));
        assertTrue("it says the roster and its name are what goes: " + body, body.contains("اللي بيروح"));
        assertTrue("and that the hospitals and their days stay: " + body, body.contains("بتفضل على الموبايل"));
        assertFalse("it does not claim the data is erased", body.contains("هتتمسح"));
        assertTrue("the hospital that stays elsewhere is said so: " + body, body.contains("لسه في"));
    }

    @Test public void aHospitalOnlyInThisRosterIsToldWhereItGoes() {
        MainActivity a = open();
        // صيدناوي (0) is only in roster 1; give roster 1 a hospital that is only there, then delete roster 1's twin
        a.sp.edit().putString("hrs0", "1,2").commit();
        a.hidsC = null;
        a.sp.edit().putString("hrs0", "2").commit();   // now 0 lives only in roster 2
        a.hidsC = null;
        String body = a.rosterDeleteBody(2);
        assertTrue("the hospital that is only here is named: " + body, body.contains("صيدناوي"));
        assertTrue("and it is told where it lands: " + body, body.contains("فهينزل في"));
    }
}
