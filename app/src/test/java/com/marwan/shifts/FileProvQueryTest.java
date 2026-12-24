package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.database.Cursor;
import android.provider.OpenableColumns;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The export provider answers the columns it was asked for (the fourth review, item 7).
 *
 * It always returned the name and then the size, whatever the caller projected: an app that asked for SIZE alone read
 * the name as a number and failed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class FileProvQueryTest {

    private static FileProv provider() throws Exception {
        android.content.Context ctx = org.robolectric.RuntimeEnvironment.getApplication();
        FileProv p = new FileProv();
        android.content.pm.ProviderInfo info = new android.content.pm.ProviderInfo();
        info.authority = "com.marwan.shifts.fileprov";
        p.attachInfo(ctx, info);
        File dir = new File(ctx.getCacheDir(), "export");
        dir.mkdirs();
        File f = new File(dir, "shiftaty.apk");
        FileOutputStream o = new FileOutputStream(f);
        o.write(new byte[]{1, 2, 3, 4, 5});
        o.close();
        return p;
    }

    private static android.net.Uri uri() { return android.net.Uri.parse("content://com.marwan.shifts.fileprov/shiftaty.apk"); }

    @Test public void aSizeOnlyProjectionReadsASize() throws Exception {
        FileProv p = provider();
        Cursor c = p.query(uri(), new String[]{OpenableColumns.SIZE}, null, null, null);
        assertEquals("one column", 1, c.getColumnCount());
        assertEquals("named as asked", OpenableColumns.SIZE, c.getColumnName(0));
        assertTrue("and there is a row", c.moveToFirst());
        assertEquals("the first column is the size", 5L, c.getLong(0));
    }

    @Test public void noProjectionStillAnswersBoth() throws Exception {
        FileProv p = provider();
        Cursor c = p.query(uri(), null, null, null, null);
        assertEquals("two columns", 2, c.getColumnCount());
        assertTrue(c.moveToFirst());
        assertEquals("the name", "shiftaty.apk", c.getString(0));
        assertEquals("the size", 5L, c.getLong(1));
    }
}
