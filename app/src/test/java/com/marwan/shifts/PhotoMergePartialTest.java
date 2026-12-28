package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

/**
 * A photo the restore could not finish copying is not left in the staging tree.
 *
 * mergeIn copies the photos of the hospitals a file never spoke about into photos.new before the swap. A copy that
 * failed halfway left the half-written jpg behind, and the swap installed it as that hospital's photo (Gemini, 90).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PhotoMergePartialTest {

    @Test public void aCopyThatFailsLeavesNothingBehind() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        File st = RosterPhoto.staging(c);
        assertTrue(st.isDirectory() || st.mkdirs());
        File to = new File(st, "1_2024-01.jpg");
        // a source that gives a few bytes and then fails, which is what a card pulled out mid-read looks like
        InputStream half = new InputStream() {
            int n;
            @Override public int read() throws IOException {
                if (n >= 100) throw new IOException("the source failed mid-copy");
                n++;
                return 'x';
            }
            @Override public int read(byte[] b, int off, int len) throws IOException {
                if (n >= 100) throw new IOException("the source failed mid-copy");
                int k = Math.min(len, 100 - n);
                for (int i = 0; i < k; i++) b[off + i] = 'x';
                n += k;
                return k;
            }
        };
        boolean threw = false;
        try { RosterPhoto.copyInto(half, to); } catch (IOException e) { threw = true; }
        assertTrue("the copy failed", threw);
        assertFalse("no half-written photo was left for the swap", to.exists());
    }

    @Test public void aCopyThatFinishesStays() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        File st = RosterPhoto.staging(c);
        assertTrue(st.isDirectory() || st.mkdirs());
        File to = new File(st, "2_2024-01.jpg");
        RosterPhoto.copyInto(new java.io.ByteArrayInputStream(new byte[]{1, 2, 3, 4}), to);
        assertTrue("the finished copy is there", to.isFile());
        assertTrue("with its bytes", to.length() == 4);
    }
}
