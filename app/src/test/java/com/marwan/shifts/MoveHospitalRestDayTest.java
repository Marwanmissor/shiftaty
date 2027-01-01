package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A rest day and a plain leave day are stored against record 0, and record 0 is also an id a second record can be
 * given: freeHid() hands out the lowest unused one, so a track created after the first hospital is deleted takes 0.
 * Closing that track moves its days into the hospital it sits under, and moving record 0 carried every rest day in
 * the file with it - which the next delete of that hospital then took with it, for good.
 *
 * removeHospital already keeps record 0's work rows only (D1). moveHospital is the same move and now the same rule.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MoveHospitalRestDayTest {

    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1").putString("h0", "مستشفى أ").putString("h1", "مستشفى ب")
                .putInt("htu_0", 12).putInt("htu_1", 12)
                .putString("hrs0", "1").putString("hrs1", "1").putInt("roster", 1).commit();
        a.hidsC = null;
    }

    @After public void real() { TestClock.real(); Sync.OFF = false; }

    @Test public void closingRecordZeroLeavesTheRestDaysWhereTheyAre() {
        a.db().putDay("d", "2026-05-01", "30");   // a rest day, stored against record 0
        a.db().putDay("d", "2026-05-02", "00");   // a day shift at record 0
        assertNull("nothing clashes", a.db().moveHospital(0, 1));
        assertEquals("the rest day is still the roster's, on record 0", "30", a.db().getDay("d", "2026-05-01"));
        assertEquals("and the work row moved into the hospital", "01", a.db().getDay("d", "2026-05-02"));
    }

    @Test public void aRestDayIsNotAClashForTheMove() {
        // record 0 holds a rest day, the hospital already holds a shift on that day: that is not a conflict, because
        // the rest day is not moving anywhere
        a.db().putDay("d", "2026-05-03", "30,01");   // the rest on record 0 and a shift at the hospital, one day
        assertNull("a rest day on the day does not refuse the move", a.db().moveHospital(0, 1));
        assertTrue("the rest day stays on the day: " + a.db().getDay("d", "2026-05-03"),
                a.db().getDay("d", "2026-05-03").contains("30"));
    }

    @Test public void aMoveSaysTheCachedDaysAreStale() {
        a.db().putDay("d", "2026-05-04", "00");
        int before = DataLayer.dataVer;
        assertNull(a.db().moveHospital(0, 1));
        assertTrue("the move invalidates what was cached from the roster", DataLayer.dataVer != before);
    }
}
