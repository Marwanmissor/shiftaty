package com.marwan.shifts;

import static org.junit.Assert.*;

import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * 4.4.2 dropped two shift types: C, because it is the night shift under another name, and leave, because leave
 * is an attendance status. Every day, backup and pattern that was saved with them must still read correctly,
 * and neither may be offered as a choice any more.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RetiredKindsTest {

    @Test public void cBecomesTheNightShift() {
        assertEquals(1, ShiftStore.normKind(7));
        List<int[]> p = ShiftStore.parseAll("70");
        assertEquals(1, p.size());
        assertEquals(1, p.get(0)[0]);            // the night shift
        assertEquals(0, p.get(0)[1]);
        assertEquals("10", ShiftStore.canon("70"));
        // an old C written next to a night at the same hospital was the same shift: it stays one entry
        assertEquals("11", ShiftStore.canon("71,11"));
    }

    @Test public void leaveBecomesAnOffDayThatKeepsTheLeaveMark() {
        List<int[]> p = ShiftStore.parseAll("40");
        assertEquals(1, p.size());
        assertEquals(3, p.get(0)[0]);            // off
        assertTrue("the leave must not be lost", ShiftStore.isLeave(p.get(0)[2]));
        assertEquals("3016", ShiftStore.canon("40"));
        // a leave day that already carried another mark keeps it
        assertTrue(ShiftStore.isLeave(ShiftStore.parseAll("4001").get(0)[2]));
        assertTrue(ShiftStore.has(ShiftStore.parseAll("4001").get(0)[2], ShiftStore.ST_EARLY));
        // and it still counts toward the month: one shift at the hospital it names, which is that hospital's unit
        assertEquals(12, ExportLayer.hoursOf(ShiftStore.parseAll("40").get(0), 12));
        assertEquals(18, ExportLayer.hoursOf(ShiftStore.parseAll("40").get(0), 18));
    }

    @Test public void neitherTypeCanBePickedAnyMore() {
        for (int k : UiKit.ORDER) assertFalse("picker still offers " + k, ShiftStore.retired(k));
        for (int k : PatternStore.CYCLE) assertFalse("pattern still cycles to " + k, ShiftStore.retired(k));
        assertFalse(PatternStore.valid(7));
        assertFalse(PatternStore.valid(4));
    }

    @Test public void anOldSavedPatternStillOpens() {
        int[][] p = PatternStore.decode("7:0,4:1,0:0");
        assertNotNull("a pattern saved with C or leave must not be thrown away", p);
        assertEquals(1, p[0][0]);
        assertEquals(3, p[0][1]);
        assertEquals(0, p[0][2]);
    }

    @Test public void everyStoredDayStillRoundTrips() {
        for (int k = 0; k < 10; k++) {
            String raw = k + "0";
            assertEquals("kind " + k, ShiftStore.canon(raw), ShiftStore.canon(ShiftStore.encode(ShiftStore.parseAll(raw))));
        }
        assertEquals("", ShiftStore.canon(""));
        assertEquals("", ShiftStore.canon(null));
    }
}
