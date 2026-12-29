package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * What a backup file carries and what it refuses: the azkar switch travels, and a travel gap that came from a file
 * is held to the range the app itself writes.
 *
 * The azkar switch was never in the file's key list, so a restore on a new phone left the reminders on whatever that
 * phone held - the same trap the shift question's switch had. And the travel gap is clamped when he sets it and was
 * trusted when a file carried it.
 */
public class BackupKeyTypesTest {

    @Test public void theAzkarSwitchIsPartOfABackup() {
        assertEquals("azOn is a boolean setting, not bookkeeping", 'b', BackupKeys.type("azOn"));
        assertEquals("the shift question's switch is too", 'b', BackupKeys.type("askShift"));
    }

    @Test public void theTravelGapFromAFileIsHeldToItsRange() {
        assertEquals("a gap of 900 minutes is not a gap", 240, BackupKeys.clamp("travelgap", 900));
        assertEquals("and neither is a negative one", 0, BackupKeys.clamp("travelgap", -5));
        assertEquals("a real gap is kept", 45, BackupKeys.clamp("travelgap", 45));
    }
}
