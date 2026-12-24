package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Turning the page: right to left is the next page, left to right is the one before, a short drag turns nothing, and
 * the book's ends are its ends. Pure arithmetic, so it is tested without a screen.
 */
public class MushafTurnTest {

    private static final int W = 1080;

    @Test public void aDragFromRightToLeftGoesForward() {
        assertEquals("a full width to the left", 43, MushafTurn.afterSwipe(42, -W, W));
        assertEquals("and a fifth of it is enough", 43, MushafTurn.afterSwipe(42, -W * 0.2f, W));
    }

    @Test public void aDragFromLeftToRightGoesBack() {
        assertEquals(41, MushafTurn.afterSwipe(42, W, W));
        assertEquals(41, MushafTurn.afterSwipe(42, W * 0.2f, W));
    }

    @Test public void aShortDragTurnsNothing() {
        assertEquals("a tenth of the page is not a turn", 42, MushafTurn.afterSwipe(42, -W * 0.1f, W));
        assertEquals(42, MushafTurn.afterSwipe(42, W * 0.17f, W));
        assertEquals("a tap is not a turn", 42, MushafTurn.afterSwipe(42, 0, W));
    }

    @Test public void theBookEndsWhereTheBookEnds() {
        assertEquals("there is nothing before the first page", 1, MushafTurn.afterSwipe(1, W, W));
        assertEquals("and nothing after the last", Mushaf.PAGES, MushafTurn.afterSwipe(Mushaf.PAGES, -W, W));
        assertEquals(1, MushafTurn.previous(1));
        assertEquals(Mushaf.PAGES, MushafTurn.next(Mushaf.PAGES));
        assertFalse(MushafTurn.hasPrevious(1));
        assertTrue(MushafTurn.hasNext(1));
        assertFalse(MushafTurn.hasNext(Mushaf.PAGES));
        assertTrue(MushafTurn.hasPrevious(Mushaf.PAGES));
    }

    @Test public void aPageIsNeverOutsideTheBook() {
        assertEquals(1, MushafTurn.clamp(0));
        assertEquals(1, MushafTurn.clamp(-7));
        assertEquals(Mushaf.PAGES, MushafTurn.clamp(900));
    }
}
