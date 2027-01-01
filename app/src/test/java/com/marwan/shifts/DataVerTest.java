package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;

/**
 * The roster's version number, which is how a cached total knows it is stale.
 *
 * It is written from the receiver's background threads - an answer marked from a notification, a restore, a move -
 * and read on the screen's own thread. A plain int gives the screen no promise that it sees the new value, so a total
 * could be drawn from the days as they were before the answer landed. Volatile is the whole promise, and it is the
 * only thing about a memory-visibility fix that a test can observe without racing two threads to see it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class DataVerTest {

    @Test public void theCounterIsPublishedAcrossThreads() throws Exception {
        Field f = DataLayer.class.getDeclaredField("dataVer");
        assertTrue("volatile: a write from a background thread must be seen by the screen that reads it",
                Modifier.isVolatile(f.getModifiers()));
    }

    @Test public void aChangeMovesTheVersionAndDropsTheParsedDays() {
        int before = DataLayer.dataVer;
        DataLayer.parseCache.put("d2026-05-01", new ArrayList<>());
        DataLayer.clearCaches();
        assertTrue("the version moved", DataLayer.dataVer != before);
        assertTrue("and the parsed days went with it", DataLayer.parseCache.isEmpty());
    }
}
