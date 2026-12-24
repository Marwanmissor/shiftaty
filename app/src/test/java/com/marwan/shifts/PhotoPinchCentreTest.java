package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * A picture smaller than the window sits in the middle (reviewer low list).
 *
 * The clamp pinned every edge to the window, in both directions: a photo narrower than the window after a pinch was
 * pushed to the corner instead of being left centred.
 */
public class PhotoPinchCentreTest {

    private static final float E = 0.001f;

    @Test public void aPictureNarrowerThanTheWindowIsCentred() {
        // 200 wide in a 400 window, sitting at the left edge after the pinch: it moves to the middle
        assertEquals("centred", 100f, PhotoViewer.keepInside(0f, 200f, 400), E);
        // the same 200 wide picture sitting 50 in: it moves the 50 it has to move to be centred, no more
        assertEquals("and from anywhere else too", 50f, PhotoViewer.keepInside(50f, 250f, 400), E);
    }

    @Test public void aPictureWiderThanTheWindowStaysPinnedAtItsEdges() {
        // 800 wide in a 400 window, pulled 30 to the right: it comes back so its left edge is the window's
        assertEquals("pinned left", -30f, PhotoViewer.keepInside(30f, 830f, 400), E);
        // and pulled 30 past the right: it comes back so its right edge is the window's
        assertEquals("pinned right", 30f, PhotoViewer.keepInside(-430f, 370f, 400), E);
        assertEquals("already inside: nothing moves", 0f, PhotoViewer.keepInside(-100f, 700f, 400), E);
    }

    @Test public void aPictureExactlyTheWindowStaysWhereItIs() {
        assertEquals("no move", 0f, PhotoViewer.keepInside(0f, 400f, 400), E);
    }
}
