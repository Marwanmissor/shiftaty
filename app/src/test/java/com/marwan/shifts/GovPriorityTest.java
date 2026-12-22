package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The governmental assignment: the one hospital whose shift is kept when two clash (his rule, 22 Dec). It is a mark
 * he sets, never a name in the code, and marking a second hospital moves the mark instead of adding one.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class GovPriorityTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "النور").putInt("htu_0", 12)
                .putString("h1", "الجوي").putInt("htu_1", 12)
                .putInt("travelgap", 45).commit();
        a.hidsC = null;
    }

    /** The same shift taken at two hospitals on one day: the times are identical, so the two overlap exactly. */
    private void twoHospitalsSameDay() {
        String k = a.key(a.today());
        java.util.List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        l = a.shiftsOn(k);
        a.putShift(k, l, 0, 1);
        a.saveShifts(k, l);
    }

    @Test public void theSameShiftAtTwoHospitalsIsAWarningThatNamesBoth() {
        a.setGovHid(-1);
        twoHospitalsSameDay();
        List<DataLayer.Clash> c = a.clashesOn(a.key(a.today()));
        assertEquals("one clash on the day", 1, c.size());
        assertEquals("and it names both hospitals", -1, c.get(0).winner);
        assertTrue("with no side kept", c.get(0).loser() == -1);
    }

    @Test public void theMarkedShiftIsKeptAndTheOtherIsNamed() {
        twoHospitalsSameDay();
        a.setGovHid(0);
        List<DataLayer.Clash> c = a.clashesOn(a.key(a.today()));
        assertEquals("the pair is still reported", 1, c.size());
        assertEquals("the marked hospital is the one kept", 0, c.get(0).winner);
        assertEquals("and the warning names the one that gives way", 1, c.get(0).loser());
        a.setGovHid(1);
        c = a.clashesOn(a.key(a.today()));
        assertEquals("moving the mark moves the winner", 1, c.get(0).winner);
        assertEquals("and the loser with it", 0, c.get(0).loser());
    }

    @Test public void nothingMarkedSettlesNothing() {
        a.setGovHid(-1);
        assertFalse("no mark, no rule", a.settledByPriority(0, 1));
    }

    @Test public void theMarkedHospitalSettlesThePairWhicheverSideItIsOn() {
        a.setGovHid(1);
        assertTrue("the pair is settled, not reported", a.settledByPriority(0, 1));
        a.setGovHid(0);
        assertTrue("and it is the mark that decides, not the hospital", a.settledByPriority(0, 1));
        assertFalse("a pair between two unmarked hospitals is still a warning", a.settledByPriority(1, 2));
    }

    @Test public void markingASecondHospitalMovesTheMark() {
        a.setGovHid(1);
        assertEquals(1, a.govHid());
        a.setGovHid(0);
        assertEquals("one mark, moved", 0, a.govHid());
        a.setGovHid(-1);
        assertEquals("and it can be taken off", -1, a.govHid());
    }

    @Test public void theMarkTravelsInTheBackup() {
        assertTrue("the key is part of a backup", BackupKeys.allowed("govhid"));
        assertEquals("nothing marked is a real value, and it survives", -1, BackupKeys.clamp("govhid", -1));
        assertEquals("a hospital id survives", 3, BackupKeys.clamp("govhid", 3));
        assertEquals("and a value past the last hospital is nothing marked", -1,
                BackupKeys.clamp("govhid", ShiftStore.MAX_IDS + 5));
    }
}
