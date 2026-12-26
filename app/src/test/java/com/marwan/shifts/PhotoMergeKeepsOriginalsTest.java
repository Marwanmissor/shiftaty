package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.util.HashSet;
import java.util.Set;

/**
 * Merging a file's photos keeps the ones already on the phone where they are.
 *
 * mergeIn moved the other hospitals' photos into the staging tree, and that tree is deleted when a restore fails: the
 * rollback put back a photos folder the moved files had already left (Gemini on 03c92bb, 26 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PhotoMergeKeepsOriginalsTest {

    private static void write(File f) throws Exception {
        f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(new byte[]{1, 2, 3}); }
    }

    /**
     * A merge copies. The swap that follows can fail - the restore path deletes the staging tree and puts the old one
     * back - and when mergeIn moved the files there was nothing left to put back.
     *
     * The failure is forced here rather than hoped for: the staging tree is thrown away, which is exactly what a
     * failed swap does, and the originals must still be on the phone with their bytes intact.
     */
    @Test public void theOriginalsSurviveAMergeAndAFailedSwap() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        RosterPhoto.deleteTree(RosterPhoto.photos(c));
        RosterPhoto.deleteTree(RosterPhoto.staging(c));
        File mine = RosterPhoto.file(c, 0, "2026-12");
        write(mine);
        byte[] before = bytes(mine);
        File staged = new File(RosterPhoto.staging(c), "placeholder.jpg");
        write(staged);

        Set<Integer> keep = new HashSet<>();
        keep.add(0);
        RosterPhoto.mergeIn(c, keep);

        assertTrue("the photo that was already on the phone is still there", mine.isFile());
        File copy = new File(RosterPhoto.staging(c), mine.getName());
        assertTrue("and it is in the staging tree too, ready for the swap", copy.isFile());
        assertTrue("with the same bytes", java.util.Arrays.equals(before, bytes(copy)));

        // the failed swap: the staging tree goes, and nothing the phone already had goes with it
        RosterPhoto.deleteTree(RosterPhoto.staging(c));
        assertTrue("after a failed swap the original is still on disk", mine.isFile());
        assertTrue("and unchanged", java.util.Arrays.equals(before, bytes(mine)));
    }

    private static byte[] bytes(File f) throws Exception {
        try (java.io.InputStream in = new java.io.FileInputStream(f)) {
            byte[] b = new byte[(int) f.length()];
            int n = in.read(b);
            return n == b.length ? b : java.util.Arrays.copyOf(b, Math.max(0, n));
        }
    }
}
