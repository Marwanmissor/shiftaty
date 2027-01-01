package com.marwan.shifts;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bringing the mushaf's pages onto the phone, once.
 *
 * The pages are the King Fahd Complex's Madinah mushaf as the published set carries them, one WebP per page. They are
 * fetched from the set's own published home and not from anything we host: the address lives in {@link #BASE} and
 * nowhere else, so if that set ever moves it moves in one line.
 *
 * Two rules decide everything here. A page is fetched only when it is not already on the phone and whole, so a
 * connection that drops costs the pages that were in flight and nothing else. And nothing is readable until the last
 * page is in place: the marker is written by {@link #finish} after every page has been checked, and the reader asks
 * {@link Mushaf#folder} which answers "no pages" until that marker exists.
 */
final class MushafFetch {

    /**
     * The published set. The pages are 001.webp to 604.webp, 654 x 960, Hafs by the Madinah mushaf. This is the only
     * place the address appears.
     */
    static final String BASE = "https://motakafi-mushaf.pages.dev/images/hafs/";

    /** The project's own manifest: it lists the pages and their addresses, and it is what says the set is 604 pages. */
    static final String MANIFEST = "https://motakafi-mushaf.pages.dev/pages.hafs.json";

    /**
     * The same set on the repository's raw host, kept as the fallback and not as the way in: raw.githubusercontent is
     * rate-limited and is not a content host, so a shared link that gets throttled is a download that fails. If the
     * project's own host ever stops serving the Hafs set the app expects, this is what it falls back to.
     */
    static final String FALLBACK =
            "https://raw.githubusercontent.com/AhmedMohamedGaber/motakafi-mushaf/main/images/hafs/";

    /** How many fetches run at once: a handful, because one at a time takes a quarter of an hour and 604 at once is
     *  a burst the host has every right to refuse. */
    static final int PARALLEL = 6;

    /** A page smaller than this is not a page: the same floor {@link Mushaf#folder} uses. */
    static final int MIN_BYTES = 1024;

    private MushafFetch() {}

    /** One page's address. */
    static String url(int page) { return BASE + Mushaf.name(page); }

    /** True when this page is already on the phone and whole, so a resumed download skips it. */
    static boolean have(File dir, int page) {
        File f = new File(dir, Mushaf.name(page));
        return f.isFile() && f.length() >= MIN_BYTES;
    }

    /**
     * Drops the `.part` files a stopped run leaves behind. Nothing reads them - a page counts only when the whole name
     * is there, and the writer renames a page into place only once it is complete - so this is housekeeping rather
     * than correctness: the disk should not carry a hundred megabytes of half pages after a cancel.
     */
    static int dropParts(File dir) {
        if (dir == null) return 0;
        File[] all = dir.listFiles();
        if (all == null) return 0;
        int n = 0;
        for (File f : all) {
            if (f.getName().endsWith(".part") && f.delete()) n++;
        }
        return n;
    }

    /** The pages still to fetch, in order. The whole plan is worked out before anything is asked for. */
    static int[] missing(File dir) {
        List<Integer> out = new ArrayList<>();
        for (int p = 1; p <= Mushaf.PAGES; p++) if (!have(dir, p)) out.add(p);
        return toArray(out);
    }

    static int[] toArray(List<Integer> l) {
        int[] a = new int[l.size()];
        for (int i = 0; i < a.length; i++) a[i] = l.get(i);
        return a;
    }

    /** Where a page's bytes come from. The app's own implementation is {@link #http}; tests hand in their own. */
    interface Source {
        /** The page's bytes, or a throw when it could not be fetched. */
        byte[] get(int page) throws IOException;
    }

    /** The same page on the fallback host. */
    static String fallbackUrl(int page) { return FALLBACK + Mushaf.name(page); }

    /**
     * The published set over the network, with a timeout so a dead connection cannot hold a worker for ever.
     *
     * The project's own host first, the repository's raw host second: {@link #FALLBACK} was declared and never asked,
     * so a host that stopped serving the set meant a download that failed with nothing behind it (Gemini, 90).
     */
    static Source http() {
        return page -> fetch(page,
                address -> {
                    HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
                    try {
                        c.setConnectTimeout(Net.TIMEOUT_MS);
                        c.setReadTimeout(Net.TIMEOUT_MS * 3);
                        c.setRequestProperty("Accept", "image/webp,image/*");
                        int code = c.getResponseCode();
                        if (code != 200) throw new IOException("HTTP " + code);
                        try (InputStream in = c.getInputStream()) { return readAll(in); }
                    } finally {
                        c.disconnect();
                    }
                });
    }

    /** One address, read whole. */
    interface Get { byte[] from(String address) throws IOException; }

    /** A page from the first address that answers: the fallback is asked only when the first one throws. */
    static byte[] fetch(int page, Get get) throws IOException {
        try { return get.from(url(page)); }
        catch (IOException first) { return get.from(fallbackUrl(page)); }
    }

    static final int PAGE_MAX = 4 * 1024 * 1024;

    static byte[] readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) {
            // no page is near this: an answer that large is not a page, and six of them at once is the whole memory
            if (out.size() + n > PAGE_MAX) throw new IOException("page too large");
            out.write(b, 0, n);
        }
        return out.toByteArray();
    }

    /** What the screen needs to say while the pages arrive. */
    interface Watch {
        /** How many pages are in hand now, out of the whole book. */
        void progress(int have, int total);
        /** The download stopped before the book was whole: the reason, in the app's own words. */
        void failed(String why);
        /** The book is whole and the marker is written. */
        void done();
    }

    /**
     * Fetch every page that is not already there, {@link #PARALLEL} at a time, and stop when the book is whole, when
     * a fetch fails, or when `stop` is raised. A page is written to a `.part` file and renamed into place only when it
     * has arrived whole, so a killed process cannot leave a short page that later looks finished.
     *
     * A failure stops the run instead of grinding through the remaining 500 pages: the screen offers a retry, and the
     * retry asks for what is still missing, which is the resume.
     */
    static void run(File dir, Source src, Watch watch, AtomicBoolean stop) {
        run(dir, src, null, watch, stop);
    }

    /**
     * The same run, with the pages pinned: a page whose bytes are not what the set says is not written, counts as a
     * failure naming the page, and leaves the book unsealed. A null `pins` skips the check, which only a test does.
     */
    static void run(File dir, Source src, final MushafPins pins, Watch watch, AtomicBoolean stop) {
        dir.mkdirs();
        final int[] todo = missing(dir);
        final int already = Mushaf.PAGES - todo.length;
        if (already == Mushaf.PAGES) { finish(dir, watch); return; }
        watch.progress(already, Mushaf.PAGES);
        final AtomicInteger at = new AtomicInteger(0);
        final AtomicInteger have = new AtomicInteger(already);
        final String[] error = new String[1];
        final Object lock = new Object();
        List<Thread> pool = new ArrayList<>();
        for (int t = 0; t < Math.min(PARALLEL, todo.length); t++) {
            Thread th = new Thread(() -> {
                while (true) {
                    if (stop.get()) return;
                    synchronized (lock) { if (error[0] != null) return; }
                    int i = at.getAndIncrement();
                    if (i >= todo.length) return;
                    int page = todo[i];
                    try {
                        byte[] bytes = src.get(page);
                        if (bytes == null || bytes.length < MIN_BYTES) throw new IOException("short page");
                        if (pins != null && !pins.ok(page, bytes)) throw new IOException(Loc.s(R.string.mushaf_bad_page));
                        write(dir, page, bytes);
                        watch.progress(have.incrementAndGet(), Mushaf.PAGES);
                    } catch (Throwable e) {
                        synchronized (lock) { if (error[0] == null) error[0] = reason(e, page); }
                        return;
                    }
                }
            }, "mushaf-" + t);
            th.setDaemon(true);
            pool.add(th);
            th.start();
        }
        for (Thread th : pool) {
            try { th.join(); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
        }
        // stopped: the writers are joined, so nothing is mid-write, and the half pages go here rather than from the
        // screen's thread while they were still writing them
        if (stop.get()) { dropParts(dir); return; }
        synchronized (lock) {
            if (error[0] != null) { watch.failed(error[0]); return; }
        }
        finish(dir, watch);
    }

    /** One line for the screen: what failed and which page, in words a person can act on. */
    static String reason(Throwable e, int page) {
        String m = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        return Loc.f(R.string.mushaf_fail_page, Mushaf.name(page), m);
    }

    /** The page onto the disk: a `.part` file, then a rename, so a page is either there or not there. */
    static void write(File dir, int page, byte[] bytes) throws IOException {
        File part = new File(dir, Mushaf.name(page) + ".part");
        try (OutputStream out = new FileOutputStream(part)) { out.write(bytes); }
        File whole = new File(dir, Mushaf.name(page));
        if (!part.renameTo(whole)) {
            // a rename that fails leaves the part behind: copy it into place and drop it, rather than lose the page
            try (InputStream in = new java.io.FileInputStream(part); OutputStream out = new FileOutputStream(whole)) {
                byte[] b = new byte[8192];
                int n;
                while ((n = in.read(b)) > 0) out.write(b, 0, n);
            }
            part.delete();
        }
    }

    /**
     * The last step: every page is checked once more, and only then is the marker written. The reader's rule is that a
     * folder without the marker has no pages at all, so the marker is the moment the book becomes readable.
     */
    static void finish(File dir, Watch watch) {
        int shortPages = 0;
        for (int p = 1; p <= Mushaf.PAGES; p++) if (!have(dir, p)) shortPages++;
        if (shortPages > 0) {
            watch.failed(Loc.f(R.string.mushaf_fail_short, MainActivity.ar(shortPages)));
            return;
        }
        try {
            new FileOutputStream(new File(dir, Mushaf.DONE)).close();
        } catch (IOException e) {
            watch.failed(Loc.s(R.string.mushaf_fail_marker));
            return;
        }
        watch.done();
    }
}
