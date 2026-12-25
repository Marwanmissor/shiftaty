package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The rules behind the photo viewer's gestures, as arithmetic: a double tap steps between the whole page and the
 * small print and never lands in between, a pull closes only when it has gone far enough, and the fit rule that keeps
 * the page on the glass is one function shared with the viewer.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class PhotoGesturesTest {

    @Test public void aDoubleTapGoesToTheSmallPrintAndBack() {
        assertEquals("from the whole page", PhotoGestures.DOUBLE_ZOOM, PhotoGestures.nextZoom(1f), 0.001f);
        assertEquals("and back from the small print", 1f, PhotoGestures.nextZoom(PhotoGestures.DOUBLE_ZOOM), 0.001f);
        assertEquals("from any zoom above the page it comes back", 1f, PhotoGestures.nextZoom(3.4f), 0.001f);
        assertEquals("and at the page it goes out", PhotoGestures.DOUBLE_ZOOM, PhotoGestures.nextZoom(1.01f), 0.001f);
    }

    @Test public void aPullClosesOnlyPastTheThreshold() {
        float threshold = 300f;   // 110dp on a dense screen
        assertFalse("a small pull springs back", PhotoGestures.swipeCloses(120f, threshold));
        assertFalse("exactly at the threshold is not past it", PhotoGestures.swipeCloses(300f, threshold));
        assertTrue("past it, it closes", PhotoGestures.swipeCloses(301f, threshold));
    }

    @Test public void theFitRuleIsOneFunction() {
        // the viewer's own name delegates to the engine, so the two cannot drift apart
        assertEquals(PhotoGestures.keepInside(0f, 200f, 400), PhotoViewer.keepInside(0f, 200f, 400), 0.001f);
        assertEquals(PhotoGestures.keepInside(30f, 830f, 400), PhotoViewer.keepInside(30f, 830f, 400), 0.001f);
    }
}
