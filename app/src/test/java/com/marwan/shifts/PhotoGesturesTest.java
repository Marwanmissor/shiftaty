package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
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

    /**
     * The way back to the whole page is a slide, not a jump. Every frame used to be handed the finished fit, so the
     * picture snapped back on the first frame while only the badge counted down (Gemini on b4f665b, 25 December).
     *
     * The frame rule is checked here as arithmetic. The animator itself cannot be sampled frame by frame under
     * Robolectric - it runs to its end on the first frame - so the wiring is covered by the viewer's own state after
     * the way in and the way out, and the frames by this.
     */
    @Test public void theWayBackToThePageIsASlideNotAJump() {
        float[] zoomed = {3.75f, 0f, -300f, 0f, 3.75f, -520f, 0f, 0f, 1f};
        float[] page = {1.5f, 0f, 50f, 0f, 1.5f, 0f, 0f, 0f, 1f};
        float[] out = new float[9];

        PhotoGestures.backToPage(zoomed, page, 0f, out);
        assertEquals("the first frame is where the picture is", 3.75f, out[0], 0.001f);
        PhotoGestures.backToPage(zoomed, page, 0.5f, out);
        assertEquals("half way it is between the two sizes", 2.625f, out[0], 0.001f);
        assertEquals("and half way across", -260f, out[5], 0.001f);
        PhotoGestures.backToPage(zoomed, page, 1f, out);
        assertEquals("the last frame is the whole page", 1.5f, out[0], 0.001f);
        assertEquals("at the page's own offset", 50f, out[2], 0.001f);
        assertTrue("no frame is already the page before the last", 2.625f > 1.5f);
    }

    /** And the viewer really goes there: in to the small print and back to the whole page, on one path. */
    @Test public void aDoubleTapTakesTheViewerInAndBack() {
        android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(200, 400,
                android.graphics.Bitmap.Config.ARGB_8888);
        android.widget.ImageView iv = new android.widget.ImageView(org.robolectric.RuntimeEnvironment.getApplication());
        iv.setScaleType(android.widget.ImageView.ScaleType.MATRIX);
        iv.setImageBitmap(bm);
        iv.measure(android.view.View.MeasureSpec.makeMeasureSpec(400, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(600, android.view.View.MeasureSpec.EXACTLY));
        iv.layout(0, 0, 400, 600);
        PhotoGestures g = new PhotoGestures(iv, bm, new PhotoGestures.Host() {
            @Override public void onZoom(float z) { }
            @Override public void onSwipe(float dy) { }
            @Override public void onTap() { }
            @Override public void onDismiss() { }
        });
        g.fit();
        float page = scale(iv);
        assertEquals("the page fits the glass", 1.5f, page, 0.001f);

        g.doubleTap(200f, 300f);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
        assertEquals("the double tap lands on the small print", PhotoGestures.DOUBLE_ZOOM, g.zoom(), 0.01f);
        assertEquals("and the picture is bigger than the glass", 3.75f, scale(iv), 0.001f);

        g.doubleTap(200f, 300f);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
        assertEquals("and it settles back on the whole page", page, scale(iv), 0.001f);
        assertEquals("with the zoom at one", 1f, g.zoom(), 0.001f);
    }

    static float scale(android.widget.ImageView iv) {
        float[] v = new float[9];
        iv.getImageMatrix().getValues(v);
        return v[android.graphics.Matrix.MSCALE_X];
    }

    @Test public void theFitRuleIsOneFunction() {
        // the viewer's own name delegates to the engine, so the two cannot drift apart
        assertEquals(PhotoGestures.keepInside(0f, 200f, 400), PhotoViewer.keepInside(0f, 200f, 400), 0.001f);
        assertEquals(PhotoGestures.keepInside(30f, 830f, 400), PhotoViewer.keepInside(30f, 830f, 400), 0.001f);
    }
}
