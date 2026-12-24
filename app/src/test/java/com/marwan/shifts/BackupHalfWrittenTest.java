package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * A backup that fails part way through leaves nothing behind (reviewer M8).
 *
 * The folder keeps the last three backups by name, so a document that was created and then failed kept its place as
 * if it were a good one: three bad weeks and every good copy had been rotated out. The write is read back now, and a
 * copy that does not come back with the length that went into it is deleted and the run counts as failed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class BackupHalfWrittenTest {

    /** A folder that keeps whatever is written to it, and hands back only as much as it is told to. */
    static class FakeFolder implements ExportLayer.Folder {
        final ByteArrayOutputStream stored = new ByteArrayOutputStream();
        int handBack = -1;          // -1 means hand back everything that was written
        boolean deleted, rotated;
        String madeMime, madeName;
        int made;

        @Override public Uri create(String mime, String name) {
            madeMime = mime;
            madeName = name;
            made++;
            return Uri.parse("content://fake/document/" + made);
        }
        @Override public OutputStream write(Uri doc) { return stored; }
        @Override public InputStream read(Uri doc) {
            byte[] all = stored.toByteArray();
            int n = handBack < 0 ? all.length : Math.min(handBack, all.length);
            return new ByteArrayInputStream(all, 0, n);
        }
        @Override public void delete(Uri doc) { deleted = true; }
        @Override public void rotate() { rotated = true; }
    }

    private Context c;
    private SharedPreferences sp;

    @Before public void fresh() {
        RosterDb.reset();
        Sync.OFF = true;
        c = RuntimeEnvironment.getApplication();
        sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى النور").commit();
    }

    @Test public void aCopyThatComesBackWholeIsKeptAndCounts() {
        FakeFolder f = new FakeFolder();
        assertTrue("the copy reads back, so it is a good backup", ExportLayer.writeAutoBackup(c, sp, f));
        assertEquals("one document was made", 1, f.made);
        assertFalse("and nothing was deleted", f.deleted);
        assertTrue("the older copies are rotated", f.rotated);
        assertTrue("the run is recorded", sp.getLong("lastAuto", 0L) > 0L);
        assertTrue("the document has the backup in it", f.stored.size() > 0);
        assertNotNull("named as a backup", f.madeName);
        assertTrue("and typed as one: " + f.madeMime,
                f.madeMime.equals("application/json") || f.madeMime.equals("application/zip"));
    }

    @Test public void aCopyThatComesBackShortIsDeletedAndCountsAsNoBackup() {
        FakeFolder f = new FakeFolder();
        f.handBack = 10;            // the write said more than the folder kept: a copy cut off part way
        long before = sp.getLong("lastAuto", 0L);
        assertFalse("a short copy is a failed run", ExportLayer.writeAutoBackup(c, sp, f));
        assertTrue("and the document it made is deleted, not left for rotation to count", f.deleted);
        assertFalse("nothing is rotated over a copy that failed", f.rotated);
        assertEquals("no backup is recorded", before, sp.getLong("lastAuto", 0L));
    }

    @Test public void aCopyThatCannotBeReadBackAtAllIsDeleted() {
        FakeFolder f = new FakeFolder() {
            @Override public InputStream read(Uri doc) { return null; }
        };
        assertFalse("an unreadable copy is a failed run", ExportLayer.writeAutoBackup(c, sp, f));
        assertTrue("and it is deleted", f.deleted);
        assertEquals("no backup is recorded", 0L, sp.getLong("lastAuto", 0L));
    }

    @Test public void aWriteThatThrowsLeavesNoDocumentBehind() {
        FakeFolder f = new FakeFolder() {
            @Override public OutputStream write(Uri doc) { throw new IllegalStateException("the folder refused"); }
        };
        assertFalse("a write that throws is a failed run", ExportLayer.writeAutoBackup(c, sp, f));
        assertTrue("and the empty document it made is deleted", f.deleted);
        assertEquals("no backup is recorded", 0L, sp.getLong("lastAuto", 0L));
        assertFalse("and nothing is rotated", f.rotated);
    }
}
