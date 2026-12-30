package com.marwan.shifts;

/**
 * The one place a test waits for the app to settle.
 *
 * The roster is written on a background queue, and a class that renders or syncs can still have work in that queue
 * when its last assertion passes. Four red runs in a row came from exactly that shape: a test left work in flight or
 * read the leftovers of the class before it in the same JVM, and the failure always named the innocent class that
 * came next. Every test that writes or renders calls this before it wipes, and ShotTest.openQ calls it before it
 * starts, so the rule lives here rather than in four copies that can drift.
 */
final class TestWait {

    private TestWait() {}

    /** Waits for the app's background queue to drain, then for the main looper to run what it posted. */
    static void settle() {
        try { DataLayer.WORK.submit(() -> { }).get(10, java.util.concurrent.TimeUnit.SECONDS); }
        catch (Throwable ignored) {}
        try { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); }
        catch (Throwable ignored) {}
    }

    /** Settles the app, then wipes the roster file and every cache over it, so the next class starts from nothing. */
    static void wipe() {
        settle();
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
    }
}
