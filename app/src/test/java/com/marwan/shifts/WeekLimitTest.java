package com.marwan.shifts;

import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Beta 1: the weekly limit is typed and shown in shifts and kept in hours at each hospital's own unit. Every
 * expectation is worked out by hand. Synthetic hospitals only.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WeekLimitTest {

    static MainActivity twoHospitals(int unit0, int unit1) {
        MainActivity a = Beta1CountingTest.install("0,1");
        a.sp.edit().putInt("htu_0", unit0).putInt("htu_1", unit1).commit();
        return a;
    }

    /** Five shifts is 60 hours at a 12-hour hospital and 120 at a 24-hour one, never the other's figure. */
    @Test public void typedShiftsAreKeptAsEachHospitalsHours() {
        MainActivity a = twoHospitals(12, 24);
        a.setWeekLimit(5);
        assertEquals(60, a.weekLimitHours(0));
        assertEquals(120, a.weekLimitHours(1));
        assertEquals(5, a.weekLimitShifts(0), 1e-9);
        assertEquals(5, a.weekLimitShifts(1), 1e-9);
        assertFalse("the pre-Beta 1 key is gone once he types", a.sp.contains("weekLimit"));
        a.setWeekLimit(0);
        assertEquals(0, a.weekLimitHours(0));
        assertEquals(0, a.weekLimitHours(1));
    }

    /** A limit saved before Beta 1 keeps its exact hours: 60 reads as 5 shifts at 12 and 2.5 at 24. */
    @Test public void anOlderHoursLimitReadsTheSame() {
        MainActivity a = twoHospitals(12, 24);
        a.sp.edit().putInt("weekLimit", 60).commit();
        assertEquals(60, a.weekLimitHours(0));
        assertEquals(60, a.weekLimitHours(1));
        assertEquals(2.5, a.weekLimitShifts(1), 1e-9);
    }

    /** The count he typed survives a unit change, as the target does (rule 3). */
    @Test public void aUnitChangeKeepsTheTypedCount() {
        MainActivity a = twoHospitals(12, 12);
        a.setWeekLimit(5);
        a.setUnit(0, 24);
        assertEquals(5, a.weekLimitShifts(0), 1e-9);
        assertEquals(120, a.weekLimitHours(0));
    }

    /** A hospital added after the limit was typed gets the same count of shifts at its own unit. */
    @Test public void aNewHospitalTakesTheSameCount() {
        MainActivity a = twoHospitals(12, 24);
        a.sp.edit().putString("hids", "0").commit();
        a.hidsC = null;
        a.setWeekLimit(4);
        a.sp.edit().putString("hids", "0,1").commit();
        a.hidsC = null;
        assertEquals(96, a.weekLimitHours(1));
    }

    /**
     * The single hours figure an older install saved is read per hospital too: the warning names one hospital, so
     * another hospital's week may not decide it. 36 hours at one and 24 at the other is inside 60 at each of them,
     * though the two added up are exactly the figure; 72 hours at one is over that one.
     */
    @Test public void anOlderHoursLimitIsCheckedAtEachHospital() {
        MainActivity a = twoHospitals(12, 12);
        a.sp.edit().putInt("weekLimit", 60).commit();
        int[] h = new int[10];
        h[0] = 36; h[1] = 24;
        assertEquals("inside 60 at each hospital, though 60 in all", -1, Extras.overWeekLimit(a, h));
        h[1] = 36;
        assertEquals("72 in all is still inside 60 at each", -1, Extras.overWeekLimit(a, h));
        h[1] = 0; h[0] = 72;
        assertEquals("72 at one hospital is over that one", 0, Extras.overWeekLimit(a, h));
        h[0] = 24; h[1] = 84;
        assertEquals("over at the second hospital only", 1, Extras.overWeekLimit(a, h));
    }

    /**
     * His rule (option C, 16 December): a hospital warns only when its own week passes its own limit, and no
     * hospital's week is ever added to another's. The old check summed the two and warned at five shifts of four
     * when neither hospital was over its own.
     */
    @Test public void aSplitWeekIsNeverSummedAcrossHospitals() {
        MainActivity a = twoHospitals(12, 24);
        a.setWeekLimit(5);
        int[] h = new int[10];
        h[0] = 36; h[1] = 48;                       // 3 of 5 shifts at each
        assertEquals("three and two, neither hospital over", -1, Extras.overWeekLimit(a, h));
        h[1] = 120;                                 // 5 of 5 at the 24-hour hospital
        assertEquals("exactly its own five is inside", -1, Extras.overWeekLimit(a, h));
        h[1] = 144;                                 // 6 of 5
        assertEquals("the 24-hour hospital is over its own five", 1, Extras.overWeekLimit(a, h));
        h[1] = 48; h[0] = 72;                       // 6 of 5 at the 12-hour hospital, 2 at the other
        assertEquals("the 12-hour hospital is over its own five", 0, Extras.overWeekLimit(a, h));
        assertEquals("its warning reads the 24-hour hospital's five, not 2.5",
                5, a.weekLimitShifts(1), 1e-9);
    }

    /** A backup carries the per-hospital hours and clamps them to the hours a week has. */
    @Test public void backupCarriesTheLimit() {
        assertEquals('i', BackupKeys.type("wlh_3"));
        assertEquals(168, BackupKeys.clamp("wlh_0", 500));
        assertEquals(0, BackupKeys.clamp("wlh_0", -4));
    }
}
