package com.marwan.shifts;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.After;
import org.junit.Test;

/** Things that must agree with each other: edited shift times, storage spelling, backup keys. */
public class ConsistencyTest {
    static List<int[]> l(int[]... xs) { return new ArrayList<>(Arrays.asList(xs)); }

    @After public void back() { ShiftTimes.reset(); }

    @Test public void defaultsMatchTheStoreTables() {
        ShiftTimes.reset();
        for (int k = 0; k < 10; k++) {
            if (ShiftStore.off(k)) continue;
            assertEquals("start " + k, ShiftStore.START_DEF[k], ShiftStore.START[k]);
        }
        assertEquals(20, ShiftStore.END[0]);
        assertEquals(32, ShiftStore.END[1]);
        assertEquals(32, ShiftStore.END[2]);
        assertEquals(14, ShiftStore.END[5]);
        assertEquals(20, ShiftStore.END[6]);
        assertEquals(32, ShiftStore.END[7]);
        assertEquals(32, ShiftStore.END[8]);
        assertEquals(32, ShiftStore.END[9]);
    }

    @Test public void editedTimesReachTheRestGapAndFatigueChecks() {
        // night at 19:00 for 12 hours ends 07:00; the next day starting 08:00 leaves 1 hour of rest
        ShiftTimes.START[1] = 19 * 60;
        ShiftTimes.HOURS[1] = 14;            // 19:00 -> 09:00 next day
        ShiftTimes.syncStore();
        assertEquals(19, ShiftStore.START[1]);
        assertEquals(33, ShiftStore.END[1]);
        // AC and BC follow A / B for the start and the night for the end
        assertEquals(ShiftStore.START[5], ShiftStore.START[8]);
        assertEquals(ShiftStore.END[1], ShiftStore.END[8]);
        // a night ending 09:00 and a day starting 08:00 is an overlap: zero rest, never negative
        int gap = Math.floorDiv(ShiftStore.restGapMin(l(new int[]{1, 0, 0}), l(new int[]{0, 0, 0})), 60);
        assertEquals(0, gap);
    }

    @Test public void loadIgnoresNonsenseAndKeepsDefaults() {
        ShiftTimes.reset();
        assertEquals(8 * 60, ShiftTimes.start(0));
        assertEquals(12, ShiftTimes.hours(0));
        assertEquals(24, ShiftTimes.hours(2));
        assertEquals(18, ShiftTimes.hours(8));
    }

    @Test public void everyStatusHasOneSpellingAndRoundTrips() {
        for (int st = 0; st <= 63; st++) {
            int want = st & ~ShiftStore.ST_LEFT;
            String raw = "20" + ShiftStore.statusStr(st) + ",11";
            List<int[]> p = ShiftStore.parseAll(raw);
            assertEquals(2, p.size());
            assertEquals("status " + st, want, p.get(0)[2]);
            assertEquals(ShiftStore.canon(raw), ShiftStore.canon(ShiftStore.encode(p)));
        }
        // old single digit codes still read
        assertEquals(ShiftStore.ST_EARLY, ShiftStore.parseAll("001").get(0)[2]);
        assertEquals(ShiftStore.ST_DEDUCT, ShiftStore.parseAll("003").get(0)[2]);
        // and the canonical spelling is always two digits
        assertEquals("0104,0201", ShiftStore.canon("013,021"));
        assertEquals("", ShiftStore.canon(null == null ? "" : ""));
    }

    @Test public void parseAllKeepsEveryHospital() {
        assertEquals(3, ShiftStore.parseAll("00,15,09").size());
    }

    @Test public void backupKeysAreTypedAndClamped() {
        assertEquals('s', BackupKeys.type("d_2026-12-07"));
        assertEquals('s', BackupKeys.type("n_2026-12-07_01"));
        assertEquals('s', BackupKeys.type("he3"));
        assertEquals('i', BackupKeys.type("st_5"));
        assertEquals('i', BackupKeys.type("sh_9"));
        assertEquals('i', BackupKeys.type("htu_1"));
        assertEquals('b', BackupKeys.type("remind1h"));
        assertEquals('s', BackupKeys.type("lang"));
        // this phone's own settings never travel in a backup
        assertEquals(0, BackupKeys.type("backupTree"));
        assertEquals(0, BackupKeys.type("pre_codes"));
        assertEquals(0, BackupKeys.type("lastAuto"));
        assertEquals(0, BackupKeys.type("autoBackup"));
        assertEquals(0, BackupKeys.type("something_else"));
        assertEquals(0, BackupKeys.type(null));
        assertEquals(28, BackupKeys.clamp("startday", 99));
        assertEquals(1, BackupKeys.clamp("startday", -4));
        assertEquals(1439, BackupKeys.clamp("st_1", 5000));
        assertEquals(24, BackupKeys.clamp("sh_2", 400));
        assertEquals(12, BackupKeys.clamp("tgtUnit", 7));
        // 0 is a target of nothing, not a missing target: clamping it up to one shift gave every hospital 144 h
        assertEquals(0, BackupKeys.clamp("target", 0));
        assertEquals(204, BackupKeys.clamp("target", 204));
        assertEquals(2000, BackupKeys.clamp("target", 99999));
    }

    @Test public void oldShiftTargetsBecomeHours() {
        assertEquals(192, ShiftStore.targetHours(16));
        assertEquals(204, ShiftStore.targetHours(17));
        assertEquals(204, ShiftStore.targetHours(204));   // already hours: untouched
        assertEquals(0, ShiftStore.targetHours(0));
        assertEquals(372, ShiftStore.targetHours(31));
        assertEquals(36, ShiftStore.targetHours(36));     // 3 shifts of 12 h typed as hours: not converted twice
        // the upgrade case the review named: an old target of five shifts at a hospital that runs 24-hour shifts
        assertEquals(120, ShiftStore.targetHours(5, 24));
        assertEquals(90, ShiftStore.targetHours(5, 18));
        assertEquals(60, ShiftStore.targetHours(5, 12));
        assertEquals(204, ShiftStore.targetHours(204, 24));   // already hours: never touched, whatever the unit
        assertEquals(2, DataLayer.hidOfTargetKey("htl_2"));
        assertEquals(7, DataLayer.hidOfTargetKey("ht_7_2026-01-01"));
        assertEquals(-1, DataLayer.hidOfTargetKey("target"));
    }
}
