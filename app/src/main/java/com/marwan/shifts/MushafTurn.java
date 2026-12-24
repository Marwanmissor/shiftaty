package com.marwan.shifts;

/**
 * Turning the page: which page a drag lands on, and which page the bottom bar's arrows land on.
 *
 * The direction is the one he asked for: a drag from right to left is the next page, a drag from left to right is the
 * one before it, and a drag too short to mean anything leaves the page where it is. The book's own ends are the ends
 * of it: there is no page before the first and none after the last.
 */
final class MushafTurn {

    /** How far a drag has to travel, as a share of the page's width, before it counts as a turn. */
    static final float THRESHOLD = 0.18f;

    private MushafTurn() {}

    /** The page a drag lands on. dx is how far the finger moved: negative to the left, positive to the right. */
    static int afterSwipe(int page, float dx, int width) {
        if (width <= 0) return page;
        float travel = dx / width;
        if (travel <= -THRESHOLD) return clamp(page + 1);
        if (travel >= THRESHOLD) return clamp(page - 1);
        return clamp(page);
    }

    /** The next page, and the one before it, for the bar's two arrows. */
    static int next(int page) { return clamp(page + 1); }
    static int previous(int page) { return clamp(page - 1); }

    static int clamp(int page) { return Math.max(1, Math.min(Mushaf.PAGES, page)); }

    /** True when there is a page that way, so the bar can show an arrow as spent rather than dead. */
    static boolean hasNext(int page) { return page < Mushaf.PAGES; }
    static boolean hasPrevious(int page) { return page > 1; }
}
