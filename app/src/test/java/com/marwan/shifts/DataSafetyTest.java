package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * Beta 1, item 5: data safety. A restore is all or nothing even when the process dies half way, an export that
 * finishes after its screen is gone does nothing, and an older install reads every number the same after the
 * upgrade. Synthetic hospitals and values only; every expectation is worked out by hand.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class DataSafetyTest {

    static void idle() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
    }

    /** A restore cut off between the roster and the settings is put back, both halves, on the next start. */
    @Test public void aRestoreCutOffHalfWayIsUndoneOnTheNextStart() throws Exception {
        MainActivity a = BackupRollbackTest.open();
        SharedPreferences sp = a.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().putInt("reqDay", 15).putString("h0", "مستشفى أ").commit();
        a.db().putDay("d", "2026-12-03", "00");
        Map<String, String> rosterBefore = a.db().exportAll();
        Map<String, ?> prefsBefore = new HashMap<>(sp.getAll());
        a.writeJournal(rosterBefore, prefsBefore);
        // the restore wrote the new roster and some of the settings, then the process was killed
        a.db().putDay("d", "2026-12-03", "20");
        a.db().putDay("d", "2026-12-04", "10");
        sp.edit().putInt("reqDay", 3).putString("h0", "مستشفى ج").putInt("junk", 1).commit();
        assertTrue(ExportLayer.journal(a).exists());

        MainActivity next = BackupRollbackTest.open();
        assertEquals("the roster is back", rosterBefore, next.db().exportAll());
        assertEquals(15, sp.getInt("reqDay", 0));
        assertEquals("مستشفى أ", sp.getString("h0", ""));
        assertFalse("a key the cut-off restore added is gone", sp.contains("junk"));
        assertFalse("the journal is gone once used", ExportLayer.journal(next).exists());
    }

    /** A restore that finishes leaves no journal, so the next start puts nothing back. */
    @Test public void aFinishedRestoreLeavesNoJournal() throws Exception {
        MainActivity a = BackupRollbackTest.open();
        a.db().putDay("d", "2026-12-05", "00");
        org.json.JSONObject d = new org.json.JSONObject(a.backupJson()).getJSONObject("data");
        a.applyBackup(d);
        idle();
        assertFalse(ExportLayer.journal(a).exists());
        assertEquals("00", a.db().exportAll().get("d_2026-12-05"));
    }

    /** An export that finishes after the screen was destroyed shows nothing and shares nothing. */
    @Test public void anExportFinishingAfterTheScreenIsGoneDoesNothing() throws Exception {
        Sync.OFF = true;
        ActivityController<MainActivity> ctl = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = ctl.get();
        idle();
        final CountDownLatch go = new CountDownLatch(1), finished = new CountDownLatch(1);
        final AtomicBoolean delivered = new AtomicBoolean(false);
        a.work(() -> { go.await(5, TimeUnit.SECONDS); finished.countDown(); return "file"; }, r -> delivered.set(true));
        ctl.pause().stop().destroy();
        go.countDown();
        assertTrue(finished.await(5, TimeUnit.SECONDS));
        Thread.sleep(100);
        idle();
        assertFalse("the result of a destroyed screen is dropped", delivered.get());
    }

    /** An older install: hour targets, an hours weekly limit and hourly rates all read as the same numbers. */
    @Test public void anOlderInstallReadsEveryNumberTheSame() {
        MainActivity a = Beta1CountingTest.install("0,1");
        a.sp.edit().putInt("htu_0", 12).putInt("htl_0", 204)
                .putInt("htu_1", 24).putInt("htl_1", 216)
                .putInt("weekLimit", 60)
                .putString("rate", "100").putString("rate_1", "20").remove("rateMode").commit();
        a.migrateRates();
        assertEquals("204 hours at 12 is 17 shifts", TargetCount.of(17, 1), a.target(0));
        assertEquals("216 hours at 24 is 9 shifts", TargetCount.of(9, 1), a.target(1));
        assertEquals("the weekly limit keeps its 60 hours at both", 60, a.weekLimitHours(0));
        assertEquals(60, a.weekLimitHours(1));
        // money: 36 hours at 100 an hour was 3600; 48 hours at 20 an hour was 960
        assertEquals(3600, a.ex.pay(36, 0), 1e-9);
        assertEquals(960, a.ex.pay(48, 1), 1e-9);
        a.migrateRates();
        assertEquals("running it twice changes nothing", 3600, a.ex.pay(36, 0), 1e-9);
    }
}
