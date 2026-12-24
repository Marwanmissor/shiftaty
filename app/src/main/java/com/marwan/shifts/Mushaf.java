package com.marwan.shifts;

import android.content.res.AssetManager;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * The mushaf's page images: where a page comes from, and whether the page that is there can be trusted.
 *
 * The pages are the King Fahd Complex's Madinah mushaf as published, one WebP per page, 654 x 960, page 1 to 604.
 * They can arrive two ways and the reader does not care which: shipped inside the APK, or downloaded once onto the
 * phone. Both are the same 604 files under the same names, so the page, the turning and the page number are written
 * once and the difference stays here.
 *
 * The rule this class exists for: a half-downloaded pack must never be read as a page. A page counts only when the
 * set it belongs to is complete - the download writes a marker when the last page is written and verified, and until
 * that marker exists no page of that folder is offered. A page that is missing, empty or short of its header is not
 * a page either.
 */
final class Mushaf {

    /** The images inside the APK, under this folder. */
    static final String ASSET_DIR = "images/hafs";
    /** Written into a downloaded folder when the last page is in place and checked. */
    static final String DONE = ".complete";
    /** The published size of a page: the reader lays the page out at this ratio and never stretches it. */
    static final int W = 654, H = 960;
    static final int PAGES = 604;

    private Mushaf() {}

    /** The file name of a page: 001.webp to 604.webp, zero padded to three digits, as the set publishes them. */
    static String name(int page) {
        String n = String.valueOf(page);
        while (n.length() < 3) n = "0" + n;
        return n + ".webp";
    }

    /** Where the pages are coming from, and whether a page can be read right now. */
    interface Pages {
        /** True when this page can be opened and is a whole page. */
        boolean ready(int page);
        /** The page's bytes. Throws when the page is not there: callers ask {@link #ready} first. */
        InputStream open(int page) throws IOException;
        /** How many pages this source has in hand, for the progress the reader shows. */
        int have();
        /** One line for the screen when something is missing, in the app's own words. */
        boolean complete();
    }

    /** Pages shipped inside the APK. */
    static Pages bundled(final AssetManager am) {
        return new Pages() {
            @Override public boolean ready(int page) {
                if (page < 1 || page > PAGES) return false;
                try (InputStream in = am.open(ASSET_DIR + "/" + name(page))) {
                    return in.read() >= 0;
                } catch (IOException e) {
                    return false;
                }
            }
            @Override public InputStream open(int page) throws IOException { return am.open(ASSET_DIR + "/" + name(page)); }
            @Override public int have() {
                int n = 0;
                for (int p = 1; p <= PAGES; p++) if (ready(p)) n++;
                return n;
            }
            @Override public boolean complete() { return have() == PAGES; }
        };
    }

    /**
     * Pages downloaded onto the phone. Nothing is offered until the set is finished: the marker is written after the
     * last page is verified, so an interrupted download reads as no pages at all rather than as a book with holes.
     */
    static Pages folder(final File dir) {
        return new Pages() {
            @Override public boolean ready(int page) {
                if (page < 1 || page > PAGES) return false;
                if (!new File(dir, DONE).isFile()) return false;
                File f = new File(dir, name(page));
                return f.isFile() && f.length() > 1024;
            }
            @Override public InputStream open(int page) throws IOException { return new FileInputStream(new File(dir, name(page))); }
            @Override public int have() {
                int n = 0;
                for (int p = 1; p <= PAGES; p++) if (ready(p)) n++;
                return n;
            }
            @Override public boolean complete() { return new File(dir, DONE).isFile() && have() == PAGES; }
        };
    }
}
