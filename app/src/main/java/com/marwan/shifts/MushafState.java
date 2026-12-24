package com.marwan.shifts;

import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * What the reader remembers between one sitting and the next: the page he stopped on, how large he set the page, the
 * colour of the paper he reads on, and the pages he marked.
 *
 * Everything is kept as a string under the four x_ keys the app already backs up, so a restore on a new phone carries
 * the reading place, the size, the paper and the marks with it. The place in x_quran is now "page|surah|ayah": the
 * page is what the reader opens, and the surah and ayah are what the index and the search speak in. A file from
 * before the pages existed holds "surah|ayah", which is still read and turned into a page, so nobody loses his place.
 */
final class MushafState {

    static final String KEY = "x_quran", SIZE = "x_quran_size", PAPER = "x_quran_paper", MARKS = "x_quran_marks",
            CREDIT = "x_quran_credit";

    /** The reading size the page is set at, in sp, and the range the reader offers. */
    static final int SIZE_MIN = 18, SIZE_MAX = 30, SIZE_DEFAULT = 22;
    /** The paper colours, in the order the reader shows them. */
    static final int PAPER_APP = 0, PAPER_WARM = 1, PAPER_NIGHT = 2, PAPER_AMOLED = 3;

    private final SharedPreferences sp;
    private final List<Quran.Mark> pages;

    MushafState(SharedPreferences sp, List<Quran.Mark> pages) { this.sp = sp; this.pages = pages; }

    /** The page the reader opens on. */
    int page() {
        int[] at = place();
        return Quran.pageOf(pages, at[0], at[1]);
    }

    /** Where he is: the page, and the surah and ayah at its head. */
    void page(int page) {
        int p = Math.max(1, Math.min(Mushaf.PAGES, page));
        int[] at = Quran.pageStart(pages, p);
        sp.edit().putString(KEY, p + "|" + at[0] + "|" + at[1]).apply();
    }

    /** The surah and ayah he is reading, which is what the index and the search speak in. */
    int[] place() {
        String raw = sp.getString(KEY, null);
        if (raw != null) {
            String[] p = raw.split("\\|");
            // a file from before the pages: "surah|ayah", still his place, now found on its page
            if (p.length == 2) return Quran.position(raw);
            if (p.length == 3) {
                try {
                    int page = Integer.parseInt(p[0].trim());
                    if (page >= 1 && page <= Mushaf.PAGES) return Quran.pageStart(pages, page);
                } catch (NumberFormatException ignored) {}
            }
        }
        return new int[]{1, 1};
    }

    /** The reading size, kept inside what the reader offers whatever a file or an old version holds. */
    int size() { return clamp(number(SIZE, SIZE_DEFAULT), SIZE_MIN, SIZE_MAX); }
    void size(int sp) { this.sp.edit().putString(SIZE, String.valueOf(clamp(sp, SIZE_MIN, SIZE_MAX))).apply(); }

    /**
     * Which paper he reads on. It opens on warm paper rather than on the app's own glass: the page is a printed page,
     * and a printed page on a black background reads as a broken image rather than as a mushaf (my call).
     */
    int paper() { return clamp(number(PAPER, PAPER_WARM), PAPER_APP, PAPER_AMOLED); }
    void paper(int paper) { sp.edit().putString(PAPER, String.valueOf(clamp(paper, PAPER_APP, PAPER_AMOLED))).apply(); }

    /**
     * Whether the reader has shown him, once, where the pages and the text come from. It is a line, not a dialog, and
     * it is said once: the credit stays in the index and in About for good.
     */
    boolean creditSeen() { return "1".equals(sp.getString(CREDIT, "0")); }
    void creditSeen(boolean seen) { sp.edit().putString(CREDIT, seen ? "1" : "0").apply(); }

    /** The pages he marked, in page order, each once. */
    List<Integer> marks() {
        TreeSet<Integer> out = new TreeSet<>();
        String raw = sp.getString(MARKS, "");
        if (raw != null) for (String part : raw.split(",")) {
            String t = part.trim();
            if (t.length() == 0) continue;
            try {
                int p = Integer.parseInt(t);
                if (p >= 1 && p <= Mushaf.PAGES) out.add(p);
            } catch (NumberFormatException ignored) {}
        }
        return new ArrayList<>(out);
    }

    boolean marked(int page) { return marks().contains(page); }

    /** Marks the page, or takes the mark off it when it already has one. Returns true when the page is now marked. */
    boolean toggleMark(int page) {
        List<Integer> now = marks();
        boolean on = !now.contains(page);
        if (on) now.add(page); else now.remove(Integer.valueOf(page));
        saveMarks(now);
        return on;
    }

    private void saveMarks(List<Integer> pages) {
        TreeSet<Integer> sorted = new TreeSet<>(pages);
        StringBuilder b = new StringBuilder();
        for (Integer p : sorted) {
            if (b.length() > 0) b.append(',');
            b.append(p);
        }
        sp.edit().putString(MARKS, b.toString()).apply();
    }

    private int number(String key, int fallback) {
        try { return Integer.parseInt(sp.getString(key, String.valueOf(fallback)).trim()); }
        catch (Exception e) { return fallback; }
    }

    static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
