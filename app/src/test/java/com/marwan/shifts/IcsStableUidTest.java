package com.marwan.shifts;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The calendar file's identity. A UID was built from the slot and from how many events the export had already put in
 * that slot, so adding one shift renumbered every later event: his calendar kept the old ones and added the new ones.
 */
public class IcsStableUidTest {

    /** The UID of the event whose summary is `summary`, as it appears in the file. */
    private static String uidOf(String ics, String summary) {
        String[] lines = ics.split("\r\n");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].equals("SUMMARY:" + summary)) {
                for (int j = i; j >= 0; j--) if (lines[j].startsWith("UID:")) return lines[j];
            }
        }
        return "";
    }

    @Test public void addingAShiftDoesNotRenumberTheOthers() {
        Ics.Builder one = new Ics.Builder("Roster", "20261222T090000");
        one.timed("2026-12-22", 480, 1200, "D", null, "0-0");
        String before = one.build();

        Ics.Builder two = new Ics.Builder("Roster", "20261222T090500");
        two.timed("2026-12-22", 60, 300, "N", null, "1-0");      // a shift added earlier the same day
        two.timed("2026-12-22", 480, 1200, "D", null, "0-0");
        String after = two.build();

        assertTrue("both files carry the day shift", uidOf(before, "D").length() > 0);
        assertEquals("the day shift keeps its identity", uidOf(before, "D"), uidOf(after, "D"));
    }

    @Test public void twoShiftsAtTheSameMinuteAreStillTwoEvents() {
        Ics.Builder b = new Ics.Builder("Roster", "20261222T090000");
        b.timed("2026-12-22", 480, 1200, "D", null, "0-0");
        b.timed("2026-12-22", 480, 1200, "D", null, "0-1");
        assertTrue("two hospitals at one time are two UIDs",
                !uidOf(b.build(), "D").equals(""));
        String ics = b.build();
        int n = 0;
        for (String line : ics.split("\r\n")) if (line.startsWith("UID:")) n++;
        assertEquals(2, n);
    }
}
