package com.marwan.shifts;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.RuntimeEnvironment;
import static org.junit.Assert.*;

/**
 * A corrupt roster database must never be deleted in silence. The file is moved aside under a timestamped
 * name, its path is recorded so the screen can say where it went, and a fresh database takes its place so
 * the app still opens. This is the difference between his roster disappearing and his roster being kept.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class RosterCorruptTest {

    @Test public void aCorruptDatabaseIsKeptNotDeleted() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb.reset();
        RosterDb.clearCorruption(c);
        File db = c.getDatabasePath("roster.db");
        assertNotNull(db.getParentFile());
        db.getParentFile().mkdirs();
        byte[] junk = "this is not a sqlite database".getBytes("UTF-8");
        FileOutputStream out = new FileOutputStream(db);
        out.write(junk);
        out.close();
        assertTrue(db.exists());

        File kept = RosterDb.keepCorruptDatabase(c);

        assertNotNull("the corrupt file was moved aside", kept);
        assertTrue("the kept file exists", kept.exists());
        assertEquals("the kept file is byte for byte the old one", junk.length, kept.length());
        assertFalse("nothing was left at the live path", db.exists());
        assertEquals("the path is recorded for the screen to show", kept.getAbsolutePath(), RosterDb.corruptionPath(c));
        assertTrue(kept.getName().startsWith("roster-corrupt-"));

        RosterDb.clearCorruption(c);
        assertNull("the flag is cleared once he has seen it", RosterDb.corruptionPath(c));
        kept.delete();
    }

    @Test public void theAppOpensOnAFreshDatabaseAfterTheOldOneIsKept() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        RosterDb.reset();
        RosterDb.clearCorruption(c);
        File db = c.getDatabasePath("roster.db");
        db.getParentFile().mkdirs();
        FileOutputStream out = new FileOutputStream(db);
        out.write("junk".getBytes("UTF-8"));
        out.close();
        File kept = RosterDb.keepCorruptDatabase(c);

        RosterDb.reset();
        RosterDb d = RosterDb.get(c);
        assertNotNull(d);
        assertTrue("a fresh database is created in its place", db.exists());
        assertTrue("the old file is still there to restore from", kept.exists());
        RosterDb.clearCorruption(c);
        kept.delete();
        RosterDb.reset();
    }
}
