package com.marwan.shifts;

import android.content.Context;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * Every read path has to write the attendance status in the same two-digit form.
 * 4.3.1 wrote it as a raw int in the bulk paths, and a single digit is read back as the old
 * one-choice code: خصم (4) came back as إجازة (8) and 5..7 came back as nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class StatusBulkReadTest {

    static final boolean[] ALL = {true, true, true, true, true, true, true, true, true, true};
    static final String DAY = "2026-12-09";

    @Test public void everyStatusSurvivesGetDayGetDaysAndExport() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb db = RosterDb.get(c);
        for (int st = 1; st <= 63; st++) {
            int want = st & 63 & ~ShiftStore.ST_LEFT;          // ST_LEFT was dropped in 4.2.2 on purpose
            String raw = "20" + ShiftStore.statusStr(want) + ",11";
            db.putDay("d_", DAY, raw);
            assertEquals("getDay " + st, raw, db.getDay("d_", DAY));
            assertEquals("getDays " + st, raw, db.getDays("d", DAY, DAY).get(DAY));
            assertEquals("exportAll " + st, raw, db.exportAll().get("d_" + DAY));
            List<int[]> p = ShiftStore.parse(db.getDays("d", DAY, DAY).get(DAY), ALL);
            assertEquals("parse " + st, want, p.get(0)[2]);
            assertEquals("second shift " + st, 0, p.get(1)[2]);
        }
    }

    @Test public void deductionIsNoLongerReadBackAsLeave() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb db = RosterDb.get(c);
        for (int st = 1; st <= 7; st++) {
            db.putDay("d_", DAY, "20" + ShiftStore.statusStr(st));
            Map<String, String> days = db.getDays("d", DAY, DAY);
            List<int[]> p = ShiftStore.parse(days.get(DAY), ALL);
            assertEquals("status " + st + " through getDays", st & ~ShiftStore.ST_LEFT, p.get(0)[2]);
            List<int[]> e = ShiftStore.parse(db.exportAll().get("d_" + DAY), ALL);
            assertEquals("status " + st + " through exportAll", st & ~ShiftStore.ST_LEFT, e.get(0)[2]);
        }
        // the exact reported case: خصم (4) must not come back as إجازة (8)
        db.putDay("d_", DAY, "2004");
        int back = ShiftStore.parse(db.getDays("d", DAY, DAY).get(DAY), ALL).get(0)[2];
        assertEquals(ShiftStore.ST_DEDUCT, back);
        assertFalse(ShiftStore.isLeave(back));
    }

    @Test public void aWholePeriodExportsTheSameAsItReads() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb db = RosterDb.get(c);
        db.putDay("d_", "2026-12-01", "2004");
        db.putDay("d_", "2026-12-02", "2005,1132");
        db.putDay("d_", "2026-12-03", "2001");
        Map<String, String> range = db.getDays("d", "2026-12-01", "2026-12-31");
        Map<String, String> all = db.exportAll();
        assertEquals("2004", range.get("2026-12-01"));
        assertEquals("2005,1132", range.get("2026-12-02"));
        assertEquals("2001", range.get("2026-12-03"));
        assertEquals(range.get("2026-12-01"), all.get("d_2026-12-01"));
        assertEquals(range.get("2026-12-02"), all.get("d_2026-12-02"));
        assertEquals(range.get("2026-12-03"), all.get("d_2026-12-03"));
    }
}
