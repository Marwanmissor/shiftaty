package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The pages arrive from the published set, once, and a dropped connection costs only what was in flight.
 *
 * The rules under test are the ones the reader depends on: the address is the published set's and lives in one place,
 * a page already on the phone is skipped rather than fetched again, a failed page stops the run with a reason and
 * leaves everything already written in place, and nothing is readable until the last page is checked and the marker
 * is written.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MushafFetchTest {

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** The screen's own words are read from resources, so the test attaches them the way the app does. */
    @org.junit.Before public void attach() {
        Loc.attach(org.robolectric.RuntimeEnvironment.getApplication());
    }

    static byte[] page(int n) {
        byte[] b = new byte[MushafFetch.MIN_BYTES + 16];
        for (int i = 0; i < b.length; i++) b[i] = (byte) (n + i);
        return b;
    }

    /** A source that answers every page, and remembers which pages it was asked for. */
    static class Fake implements MushafFetch.Source {
        final List<Integer> asked = new ArrayList<>();
        int failOn = -1;
        @Override public synchronized byte[] get(int page) throws IOException {
            asked.add(page);
            if (page == failOn) throw new IOException("HTTP 404");
            return page(page);
        }
    }

    static class Seen implements MushafFetch.Watch {
        int have = -1, total = -1;
        String why;
        boolean done;
        @Override public void progress(int h, int t) { have = h; total = t; }
        @Override public void failed(String w) { why = w; }
        @Override public void done() { done = true; }
    }

    @Test public void theAddressIsTheProjectsOwnHostAndTheRawOneIsOnlyAFallback() {
        assertEquals(MushafFetch.BASE + "001.webp", MushafFetch.url(1));
        assertEquals(MushafFetch.BASE + "604.webp", MushafFetch.url(604));
        assertTrue("the project's own host, not the raw file host: " + MushafFetch.BASE,
                MushafFetch.BASE.startsWith("https://motakafi-mushaf.pages.dev/"));
        assertTrue("under the hafs images", MushafFetch.BASE.endsWith("/images/hafs/"));
        assertTrue("the manifest is the project's own", MushafFetch.MANIFEST.endsWith("/pages.hafs.json"));
        assertTrue("and raw is kept, behind: " + MushafFetch.FALLBACK,
                MushafFetch.FALLBACK.contains("raw.githubusercontent.com"));
        assertFalse("but nothing reaches for it while the project's host answers", MushafFetch.url(1).contains("raw."));
    }

    @Test public void aPageThatIsNotThePageAskedForIsNotWrittenAndSealsNothing() throws Exception {
        File dir = tmp.newFolder("pages");
        for (int p = 1; p < Mushaf.PAGES; p++) MushafFetch.write(dir, p, page(p));
        // the last page arrives with the right size and the wrong bytes
        MushafPins pins = MushafPins.of(java.util.Collections.singletonMap(Mushaf.PAGES,
                new MushafPins.Pin(page(Mushaf.PAGES).length, MushafPins.hash(page(Mushaf.PAGES)))));
        byte[] wrong = page(Mushaf.PAGES);
        wrong[0] = (byte) (wrong[0] + 1);
        Seen seen = new Seen();
        MushafFetch.run(dir, p -> p == Mushaf.PAGES ? wrong : page(p), pins, seen, new AtomicBoolean(false));
        assertNotNull("a page that is not the page is a failure", seen.why);
        assertTrue("and the reason names it: " + seen.why, seen.why.contains("604") || seen.why.contains(MainActivity.ar(604)));
        assertFalse("nothing was written for it", new File(dir, Mushaf.name(Mushaf.PAGES)).exists());
        assertFalse("and the book is not sealed", new File(dir, Mushaf.DONE).isFile());
    }

    @Test public void thePinnedTableIsTheSetAndCoversEveryPage() throws Exception {
        java.io.InputStream in = org.robolectric.RuntimeEnvironment.getApplication().getAssets().open("mushaf-pages.txt");
        MushafPins pins = MushafPins.load(in);
        assertEquals("one line per page", Mushaf.PAGES, pins.count());
        // the two pages I checked against the project's own host: same bytes, same hash
        assertEquals(239256, pins.pin(1).size);
        assertEquals("96788218ef968762", pins.pin(1).hash);
        assertEquals(155678, pins.pin(604).size);
        assertEquals("03db5d9244c004f4", pins.pin(604).hash);
    }

    @Test public void aPageAlreadyOnThePhoneIsNotFetchedAgain() throws Exception {
        File dir = tmp.newFolder("pages");
        for (int p = 1; p <= 10; p++) MushafFetch.write(dir, p, page(p));
        int[] todo = MushafFetch.missing(dir);
        assertEquals("601 pages still to come", Mushaf.PAGES - 10, todo.length);
        assertEquals("the first missing one is 11", 11, todo[0]);
        Fake src = new Fake();
        Seen seen = new Seen();
        MushafFetch.run(dir, src, seen, new AtomicBoolean(false));
        assertFalse("nothing already in hand was asked for", src.asked.contains(1) || src.asked.contains(10));
        assertEquals("every page in hand at the end", Mushaf.PAGES, seen.have);
        assertTrue("and the marker written", new File(dir, Mushaf.DONE).isFile());
        assertTrue(seen.done);
    }

    @Test public void aFailedPageStopsTheRunAndKeepsWhatArrived() throws Exception {
        File dir = tmp.newFolder("pages");
        Fake src = new Fake();
        src.failOn = 7;
        Seen seen = new Seen();
        MushafFetch.run(dir, src, seen, new AtomicBoolean(false));
        assertNotNull("the failure is reported with a reason", seen.why);
        // the number reaches the screen in the app's own digits, so the check accepts either form
        assertTrue("and the reason names the page: " + seen.why, seen.why.contains("7") || seen.why.contains(MainActivity.ar(7)));
        assertFalse("the book is not sealed", new File(dir, Mushaf.DONE).isFile());
        assertFalse(seen.done);
        assertTrue("what arrived is still there", MushafFetch.have(dir, 1) || MushafFetch.have(dir, 2));
    }

    @Test public void aCancelledDownloadKeepsWhatArrivedAndSealsNothing() throws Exception {
        File dir = tmp.newFolder("pages");
        for (int p = 1; p <= 100; p++) MushafFetch.write(dir, p, page(p));
        Seen seen = new Seen();
        MushafFetch.run(dir, new Fake(), seen, new AtomicBoolean(true));
        assertFalse("a cancelled run does not seal the book", new File(dir, Mushaf.DONE).isFile());
        assertFalse(seen.done);
        assertNull("and it is not a failure", seen.why);
        assertTrue("the pages that were already there are untouched", MushafFetch.have(dir, 100));
    }

    @Test public void theWholeBookIsSealedOnlyWhenEveryPageIsThere() throws Exception {
        File dir = tmp.newFolder("pages");
        for (int p = 1; p < Mushaf.PAGES; p++) MushafFetch.write(dir, p, page(p));
        Seen seen = new Seen();
        // the last page is missing and the source answers with a short body: the marker must not be written
        MushafFetch.Source shorty = page -> page == Mushaf.PAGES ? new byte[10] : page(page);
        MushafFetch.run(dir, shorty, seen, new AtomicBoolean(false));
        assertNotNull("a short page is a failure", seen.why);
        assertFalse(new File(dir, Mushaf.DONE).isFile());
    }
}
