package com.marwan.shifts;

import android.content.Context;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** A shift's status has to come back exactly as it was saved: the card re-reads it on every render. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class StatusTest {

    static final boolean[] ALL = {true, true, true, true, true, true, true, true, true, true};

    @Test public void everyStatusSurvivesTheDatabase() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb db = RosterDb.get(c);
        for (int st = 1; st <= 63; st++) {
            int want = st & 63 & ~ShiftStore.ST_LEFT;      // ST_LEFT was dropped in 4.2.2 on purpose
            String raw = "20" + (want == 0 ? "" : want < 10 ? "0" + want : String.valueOf(want)) + ",11";
            db.putDay("d_", "2026-12-07", raw);
            String back = db.getDay("d_", "2026-12-07");
            assertEquals("status " + st + " came back as " + back, raw, back);
            List<int[]> l = ShiftStore.parse(back, ALL);
            assertEquals(2, l.size());
            assertEquals("status " + st, st & 63 & ~ShiftStore.ST_LEFT, l.get(0)[2]);
            assertEquals(0, l.get(1)[2]);
        }
    }

    @Test public void statusStaysOnItsOwnShift() {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb db = RosterDb.get(c);
        db.putDay("d_", "2026-12-08", "2001,11");
        List<int[]> l = ShiftStore.parse(db.getDay("d_", "2026-12-08"), ALL);
        assertEquals(2, l.size());
        assertEquals(ShiftStore.ST_EARLY, l.get(0)[2]);
        assertEquals(0, l.get(1)[2]);
        db.putDay("d_", "2026-12-08", "20" + String.format("%02d", l.get(0)[2]) + ",11" + String.format("%02d", ShiftStore.ST_LATE));
        List<int[]> m = ShiftStore.parse(db.getDay("d_", "2026-12-08"), ALL);
        assertEquals(ShiftStore.ST_EARLY, m.get(0)[2]);
        assertEquals(ShiftStore.ST_LATE, m.get(1)[2]);
    }
}
