package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;

/**
 * The one word above today's shift row. Four states, and the day's own state wins: a shift taken as leave says
 * «إجازة» and an absent one says «غياب» whatever the clock says, so neither can fall back to «شيفت النهاردة».
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TodayBadgeTest {

    private MainActivity a;
    private TodayScreen t;

    private MainActivity fresh() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Beta1CountingTest.install("0");
        t = new TodayScreen(a);
        return a;
    }

    /** The start of a day shift on today, in milliseconds: the two clock states are read around it, never off it. */
    private long start() {
        Calendar day = a.today();
        return TodayScreen.at(day, ShiftStore.START_MIN[0]);
    }

    @Test public void aShiftHeIsInSaysHeIsInIt() {
        MainActivity a = fresh();
        assertEquals("أنا فيه دلوقتي", t.badgeWord(new int[]{0, 0, 0, 0}, a.today(), start() + 3600000L));
    }

    @Test public void aShiftStillAheadSaysItIsTodays() {
        MainActivity a = fresh();
        assertEquals("شيفت النهاردة", t.badgeWord(new int[]{0, 0, 0, 0}, a.today(), start() - 3600000L));
    }

    @Test public void aDayTakenAsLeaveSaysLeave() {
        MainActivity a = fresh();
        assertEquals("إجازة", t.badgeWord(new int[]{0, 0, ShiftStore.ST_LEAVE, 0}, a.today(), start() + 3600000L));
    }

    @Test public void anAbsentDaySaysAbsence() {
        MainActivity a = fresh();
        assertEquals("غياب", t.badgeWord(new int[]{0, 0, ShiftStore.ST_ABSENT, 0}, a.today(), start() + 3600000L));
    }
}
