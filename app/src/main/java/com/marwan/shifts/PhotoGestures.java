package com.marwan.shifts;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.OverScroller;

/**
 * The gestures on one roster photo: pinch to zoom, drag and fling when it is bigger than the glass, double tap to
 * step between the whole page and the small print, one tap to put the bars away, and a drag down at full size to
 * close the viewer.
 *
 * It is one class with one matrix, so the picture cannot be in two states at once, and every rule it applies is a
 * pure function the tests can call without a finger: {@link #nextZoom}, {@link #swipeCloses}, {@link #keepInside}.
 */
final class PhotoGestures implements View.OnTouchListener {

    /** What the viewer does when the picture moves: the zoom badge, the fading surround, the bars, and closing. */
    interface Host {
        void onZoom(float zoom);        // 1 is the whole page; the badge shows it only above 1
        void onSwipe(float dy);         // how far down he has pulled at full size, for the surround and the scale
        void onTap();                   // one tap: the bars go away or come back
        void onDismiss();               // pulled down far enough to mean it
    }

    static final float MAX_ZOOM = 5f;
    /** What a double tap goes to, which is the size at which a roster's small print can be read. */
    static final float DOUBLE_ZOOM = 2.5f;
    /** How far down a drag has to go before it closes the viewer. */
    static final int DP_DISMISS = 110;
    static final long DOUBLE_MS = 260L;

    /** The zoom a double tap lands on: from the whole page to the small print, and back from anywhere above it. */
    static float nextZoom(float zoom) { return zoom > 1.02f ? 1f : DOUBLE_ZOOM; }

    /**
     * One frame of the way back to the whole page: {@code t} of the way from where the picture is to the fit.
     *
     * The picture used to be handed the finished fit on every frame, so the way out was a jump on the first frame
     * while only the zoom badge counted down (Gemini on b4f665b, 25 December). It is one function so the frames can
     * be checked without a finger, like the rest of the rules here.
     */
    static void backToPage(float[] from, float[] to, float t, float[] out) {
        for (int i = 0; i < out.length && i < from.length && i < to.length; i++) out[i] = from[i] + (to[i] - from[i]) * t;
    }

    /** Whether a drag of {@code dy} has gone far enough to close the viewer. */
    static boolean swipeCloses(float dy, float threshold) { return dy > threshold; }

    /**
     * How far to move one side of the picture so it sits right in a window of this size. Pinned at the edges when it
     * is bigger than the window, which is what stops a drag throwing it away; centred when it is smaller.
     */
    static float keepInside(float lo, float hi, int window) {
        float size = hi - lo;
        if (size <= window) return (window - size) / 2f - lo;
        if (lo > 0) return -lo;
        if (hi < window) return window - hi;
        return 0;
    }

    private final ImageView v;
    private final Bitmap bm;
    final Host host;
    private final Matrix fit = new Matrix(), m = new Matrix();
    private final ScaleGestureDetector sd;
    private final GestureDetector gd;
    private final OverScroller scroller;
    private final int dismissPx;
    private float zoom = 1f, lx, ly, downY;
    private boolean dragging, swiping, flinging;
    private int fx, fy;
    private ValueAnimator running;

    PhotoGestures(ImageView v, Bitmap bm, Host host) {
        this.v = v;
        this.bm = bm;
        this.host = host;
        this.scroller = new OverScroller(v.getContext());
        this.dismissPx = Math.round(DP_DISMISS * v.getResources().getDisplayMetrics().density);
        sd = new ScaleGestureDetector(v.getContext(), new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector det) {
                scale(det.getScaleFactor(), det.getFocusX(), det.getFocusY());
                return true;
            }
        });
        gd = new GestureDetector(v.getContext(), new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onSingleTapConfirmed(MotionEvent e) { host.onTap(); return true; }
            @Override public boolean onDoubleTap(MotionEvent e) { doubleTap(e.getX(), e.getY()); return true; }
            @Override public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                if (zoom <= 1f || a == null || b == null) return false;
                fling(vx, vy);
                return true;
            }
        });
        v.setOnTouchListener(this);
        // fit again on every layout change while he has not zoomed: the bars and the system insets both settle after
        // the first layout, and a fit taken before them left the page low with a band of surround above it
        v.addOnLayoutChangeListener((x, l, t, r, bo, ol, ot, or, ob) -> { if (zoom == 1f) fit(); });
    }

    float zoom() { return zoom; }

    /** Fits the whole page in the glass, centred. */
    void fit() {
        int vw = v.getWidth(), vh = v.getHeight();
        if (vw == 0 || vh == 0) return;
        float s = Math.min((float) vw / bm.getWidth(), (float) vh / bm.getHeight());
        fit.reset();
        fit.postScale(s, s);
        fit.postTranslate((vw - bm.getWidth() * s) / 2f, (vh - bm.getHeight() * s) / 2f);
        zoom = 1f;
        m.set(fit);
        v.setImageMatrix(m);
        host.onZoom(zoom);
    }

    /**
     * Puts the page back at a zoom he was at, after a rotation rebuilt the window. The fit is the new window's own,
     * and the scale is about its middle, so the part of the photo he was reading stays in the middle rather than the
     * page jumping to a corner at the same magnification.
     */
    void restore(final float z) {
        if (v.getWidth() == 0 || v.getHeight() == 0) { v.post(() -> restore(z)); return; }
        float nz = Math.max(1f, Math.min(MAX_ZOOM, z));
        fit();
        if (nz <= 1.02f) return;
        zoom = nz;
        m.postScale(nz, nz, v.getWidth() / 2f, v.getHeight() / 2f);
        clamp();
        host.onZoom(zoom);
    }

    private void scale(float factor, float fxp, float fyp) {
        float nz = Math.max(1f, Math.min(MAX_ZOOM, zoom * factor));
        float k = nz / zoom;
        zoom = nz;
        if (zoom == 1f) m.set(fit);
        else m.postScale(k, k, fxp, fyp);
        clamp();
        host.onZoom(zoom);
    }

    /** Steps between the whole page and the small print around the point he tapped, over a quarter of a second. */
    void doubleTap(float fxp, float fyp) {
        final float from = zoom, to = nextZoom(zoom);
        final Matrix start = new Matrix(m);
        final float k = to / from;
        // the page it is going back to, read before the animation: every frame used to be handed the whole page the
        // moment the double tap landed, so the way out was a jump and only the zoom badge animated (Gemini on
        // b4f665b, 25 December)
        final float[] a = new float[9], b = new float[9];
        start.getValues(a);
        fit.getValues(b);
        if (running != null) running.cancel();
        running = ValueAnimator.ofFloat(0f, 1f);
        running.setDuration(DOUBLE_MS);
        running.setInterpolator(new DecelerateInterpolator());
        running.addUpdateListener(an -> {
            float t = (float) an.getAnimatedValue();
            if (to == 1f) {
                // the whole page: the same 260ms slide the way in gets, between where the picture is and the fit
                float[] o = new float[9];
                backToPage(a, b, t, o);
                m.setValues(o);
            } else {
                m.set(start);
                m.postScale(1f + (k - 1f) * t, 1f + (k - 1f) * t, fxp, fyp);
            }
            zoom = from + (to - from) * t;
            clampQuiet();
            v.setImageMatrix(m);   // the matrix is the picture: without this the zoom was computed and never shown
            host.onZoom(zoom);
        });
        running.start();
    }

    /** The page keeps going the way the finger threw it: the scroller's distance is added to the page's own place. */
    void fling(float vx, float vy) {
        float[] pts = bounds();
        int vw = v.getWidth(), vh = v.getHeight();
        int overX = (int) Math.max(0, (pts[2] - pts[0]) - vw);
        int overY = (int) Math.max(0, (pts[3] - pts[1]) - vh);
        fx = 0; fy = 0;
        scroller.forceFinished(true);
        scroller.fling(0, 0, (int) vx, (int) vy, -overX, overX, -overY, overY);
        flinging = true;
        v.postOnAnimation(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!flinging) return;
            if (!scroller.computeScrollOffset()) { flinging = false; clamp(); return; }
            int x = scroller.getCurrX(), y = scroller.getCurrY();
            m.postTranslate(x - fx, y - fy);
            fx = x; fy = y;
            clamp();
            v.postOnAnimation(this);
        }
    };

    private float[] bounds() {
        float[] pts = {0, 0, bm.getWidth(), bm.getHeight()};
        m.mapPoints(pts);
        return pts;
    }

    private void clamp() { clampQuiet(); v.setImageMatrix(m); }

    private void clampQuiet() {
        int vw = v.getWidth(), vh = v.getHeight();
        if (vw == 0 || vh == 0) return;
        float[] pts = bounds();
        float dx = keepInside(pts[0], pts[2], vw), dy = keepInside(pts[1], pts[3], vh);
        if (dx != 0 || dy != 0) m.postTranslate(dx, dy);
    }

    /** Puts the picture back where it was after a pull that was not far enough to close. */
    void springBack() {
        final float from = v.getTranslationY();
        ValueAnimator an = ValueAnimator.ofFloat(from, 0f);
        an.setDuration(180L);
        an.setInterpolator(new DecelerateInterpolator());
        an.addUpdateListener(x -> {
            float t = (float) x.getAnimatedValue();
            v.setTranslationY(t);
            v.setScaleX(1f - 0.12f * Math.min(1f, t / dismissPx));
            v.setScaleY(1f - 0.12f * Math.min(1f, t / dismissPx));
            host.onSwipe(t);
        });
        an.start();
    }

    @Override public boolean onTouch(View view, MotionEvent e) {
        gd.onTouchEvent(e);
        sd.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lx = e.getX(); ly = e.getY(); downY = e.getY();
                dragging = true; swiping = false;
                if (running != null) { running.cancel(); running = null; }
                flinging = false;
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                dragging = false;
                break;
            case MotionEvent.ACTION_MOVE:
                if (sd.isInProgress() || e.getPointerCount() > 1) { dragging = false; break; }
                if (!dragging) { lx = e.getX(); ly = e.getY(); dragging = true; break; }
                if (zoom > 1f) {
                    m.postTranslate(e.getX() - lx, e.getY() - ly);
                    clamp();
                } else {
                    // at the whole page a drag down pulls the picture off the screen a little: the surround fades
                    // and the page shrinks, which is what tells him the pull means "close"
                    float dy = Math.max(0f, e.getY() - downY);
                    if (dy > 4f) swiping = true;
                    if (swiping) {
                        v.setTranslationY(dy);
                        float k = 1f - 0.12f * Math.min(1f, dy / dismissPx);
                        v.setScaleX(k); v.setScaleY(k);
                        host.onSwipe(dy);
                    }
                }
                lx = e.getX(); ly = e.getY();
                break;
            case MotionEvent.ACTION_UP:
                if (swiping) {
                    float dy = Math.max(0f, e.getY() - downY);
                    if (swipeCloses(dy, dismissPx)) host.onDismiss(); else springBack();
                }
                swiping = false; dragging = false;
                break;
            case MotionEvent.ACTION_CANCEL:
                if (swiping) springBack();
                swiping = false; dragging = false;
                break;
            default:
                break;
        }
        return true;
    }
}
