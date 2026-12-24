package com.marwan.shifts;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;

/**
 * One page of the mushaf as the Complex printed it: the page image, whole, at its own 654 x 960, with nothing drawn
 * over it and nothing cut off it.
 *
 * The page is never stretched to the glass and never cropped to fill it. A phone is taller and narrower than the
 * page, so the page is fitted to the width it is given and the rest of the glass stays empty, which is what a page of
 * the mushaf looks like on a phone. The page's own footer carries its number, so the app does not print one on it.
 */
final class MushafPage {

    private MushafPage() {}

    /** A view holding one page: the image fitted whole, centred, on the paper colour behind it. */
    static ImageView view(Context c) {
        ImageView v = new ImageView(c);
        v.setAdjustViewBounds(true);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        return v;
    }

    /** The box a page fills: a frame that centres the image and paints the page's paper behind it. */
    static FrameLayout frame(Context c, int paper) {
        FrameLayout f = new FrameLayout(c);
        f.setBackgroundColor(paper);
        ImageView v = view(c);
        f.addView(v, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER));
        return f;
    }

    /** The page inside a frame, for the reader and for the test that measures it. */
    static ImageView image(FrameLayout f) {
        for (int i = 0; i < f.getChildCount(); i++) if (f.getChildAt(i) instanceof ImageView) return (ImageView) f.getChildAt(i);
        return null;
    }

    /**
     * Where a page of this size is actually drawn inside a box of that size: the scale the image is drawn at, and
     * the rectangle it covers. Pure arithmetic on the same rule {@link ImageView.ScaleType#FIT_CENTER} uses, so a
     * test can hold the page to its own ratio without a window.
     */
    static float[] fit(int boxW, int boxH, int pageW, int pageH) {
        if (boxW <= 0 || boxH <= 0 || pageW <= 0 || pageH <= 0) return new float[]{0f, 0f, 0f, 0f, 0f};
        float s = Math.min(boxW / (float) pageW, boxH / (float) pageH);
        float w = pageW * s, h = pageH * s;
        return new float[]{s, (boxW - w) / 2f, (boxH - h) / 2f, w, h};
    }

    /** The rectangle the image covers in the view, read back from the view's own matrix. */
    static android.graphics.RectF drawn(ImageView v) {
        Drawable d = v.getDrawable();
        if (d == null) return new android.graphics.RectF();
        android.graphics.RectF r = new android.graphics.RectF(0, 0, d.getIntrinsicWidth(), d.getIntrinsicHeight());
        v.getImageMatrix().mapRect(r);
        return r;
    }
}
