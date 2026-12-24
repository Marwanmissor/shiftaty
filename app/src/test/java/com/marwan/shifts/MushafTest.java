package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Where a page comes from, and the one thing that must never happen: a half-downloaded pack read as a page.
 *
 * No images are in the tree - the set is not bundled and nothing is fetched until the size question is settled - so
 * these tests stand in for them with a folder of their own, which is the same path the downloaded set takes.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MushafTest {

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    static void page(File dir, int n, int bytes) throws Exception {
        File f = new File(dir, Mushaf.name(n));
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(new byte[bytes]); }
    }

    @Test public void thePagesAreNamedTheWayTheSetPublishesThem() {
        assertEquals("001.webp", Mushaf.name(1));
        assertEquals("042.webp", Mushaf.name(42));
        assertEquals("604.webp", Mushaf.name(604));
        assertEquals("the published page is 654 x 960", 654, Mushaf.W);
        assertEquals(960, Mushaf.H);
        assertEquals("604 pages", 604, Mushaf.PAGES);
    }

    @Test public void aFolderWithoutItsMarkerOffersNoPagesAtAll() throws Exception {
        File dir = tmp.newFolder("hafs");
        // a download that got halfway: 300 whole pages, no marker
        for (int p = 1; p <= 300; p++) page(dir, p, 4096);
        Mushaf.Pages pages = Mushaf.folder(dir);
        assertFalse("a half-downloaded pack is not a book with holes", pages.ready(1));
        assertFalse(pages.ready(300));
        assertFalse("and it is not complete", pages.complete());
        assertEquals(0, pages.have());
    }

    @Test public void aFinishedFolderOffersItsPages() throws Exception {
        File dir = tmp.newFolder("hafs-done");
        for (int p = 1; p <= Mushaf.PAGES; p++) page(dir, p, 4096);
        new File(dir, Mushaf.DONE).createNewFile();
        Mushaf.Pages pages = Mushaf.folder(dir);
        assertTrue("the first page", pages.ready(1));
        assertTrue("and the last", pages.ready(604));
        assertTrue("the set is complete", pages.complete());
        assertEquals(Mushaf.PAGES, pages.have());
        assertFalse("a page past the book is not a page", pages.ready(605));
        assertFalse(pages.ready(0));
    }

    @Test public void anEmptyOrShortFileIsNotAPage() throws Exception {
        File dir = tmp.newFolder("hafs-short");
        for (int p = 1; p <= Mushaf.PAGES; p++) page(dir, p, 4096);
        new File(dir, Mushaf.DONE).createNewFile();
        page(dir, 7, 0);
        Mushaf.Pages pages = Mushaf.folder(dir);
        assertFalse("a page written with nothing in it is not a page", pages.ready(7));
        assertFalse("and the set is no longer whole", pages.complete());
        assertTrue("its neighbours are still readable", pages.ready(6) && pages.ready(8));
    }

    @Test public void nothingIsBundledYetSoTheAssetSourceHasNoPages() {
        Mushaf.Pages bundled = Mushaf.bundled(RuntimeEnvironment.getApplication().getAssets());
        assertFalse("the set is not in the APK", bundled.ready(1));
        assertFalse(bundled.complete());
        assertEquals(0, bundled.have());
    }
}
