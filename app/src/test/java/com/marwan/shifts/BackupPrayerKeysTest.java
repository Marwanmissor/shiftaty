package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * A backup to a new phone used to arrive without a single prayer setting: the key table had no prayer key at all,
 * so prayOn and the per-prayer choices were dropped and the alerts came back off. This holds every key the app
 * reads for the prayer alerts to the table.
 */
public class BackupPrayerKeysTest {

    @Test public void thePrayerSettingsAreCarriedByABackup() {
        assertEquals("alerts on or off", 'b', BackupKeys.type("prayOn"));
        assertEquals("the pre-adhan alert", 'b', BackupKeys.type("prayPre"));
        for (int i = 0; i < 5; i++) {
            assertEquals("prayer " + i + " on", 'b', BackupKeys.type("prayOn" + i));
            assertEquals("prayer " + i + " pre", 'b', BackupKeys.type("prayPre" + i));
        }
        // no city key: nothing in the app writes one, so a backup must not carry a value nothing reads
        assertEquals("a city key is not part of a backup", 0, BackupKeys.type("prayCity"));
        assertTrue("and none of them is refused", BackupKeys.allowed("prayOn") && BackupKeys.allowed("prayPre3"));
    }

    @Test public void aKeyNothingReadsIsStillRefused() {
        assertEquals("a key the app does not read is not part of a backup", 0, BackupKeys.type("prayNothing"));
        assertEquals("and neither is the alarm bookkeeping", 0, BackupKeys.type("pray_codes"));
    }
}
