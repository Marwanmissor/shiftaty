package com.marwan.shifts;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

/** Full-screen view of one roster photo: pinch to zoom from 1x to 5x, drag when zoomed, change or delete it. */
final class PhotoViewer {
    static final float MAX_ZOOM = 5f;

    /**
     * How far to move one side of the picture so it sits right in a window of this size (reviewer low list).
     *
     * Pinned at the edges when it is bigger than the window, which is what stops a drag throwing it away; centred when
     * it is smaller. It used to be pinned to the edge in both cases, so a pinch that made the picture narrower than the
     * window - a tall photo zoomed in, a wide one after a pinch out - shoved it into the corner instead of leaving it
     * in the middle.
     */
    static float keepInside(float lo, float hi, int window) {
        float size = hi - lo;
        if (size <= window) return (window - size) / 2f - lo;
        if (lo > 0) return -lo;
        if (hi < window) return window - hi;
        return 0;
    }

    private PhotoViewer() {}

    static void show(final MainActivity a, final int hospital, final String month, final File f) {
        // the decode runs off the main thread and at a sample size: a 12 megapixel photo is about 48 MB decoded,
        // and doing that on the tap froze the screen and could run a small phone out of memory before the viewer
        // ever opened
        final int side = screenSide(a);
        new Thread(() -> {
            final Bitmap bm = decodeSampled(f, side);
            a.runOnUiThread(() -> {
                // the decode can land after he has left the screen: a viewer opened on a finishing activity is a
                // window with no app behind it, and the bitmap it holds is never freed (the fourth review, item 10)
                if (a.isFinishing() || a.isDestroyed()) { if (bm != null && !bm.isRecycled()) bm.recycle(); return; }
                if (bm == null) { Toast.makeText(a, Loc.s(R.string.photo_save_failed), Toast.LENGTH_SHORT).show(); return; }
                open(a, hospital, month, f, bm);
            });
        }, "photo-decode").start();
    }

    /** The longest side of the glass: what the photo is shown in, so nothing larger is decoded. */
    private static int screenSide(MainActivity a) {
        android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics();
        return Math.max(480, Math.max(dm.widthPixels, dm.heightPixels));
    }

    /** The file decoded to fit the glass: bounds first, then a power-of-two sample size, as the saver does. */
    static Bitmap decodeSampled(File f, int maxSide) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(f.getPath(), o);
            if (o.outWidth <= 0 || o.outHeight <= 0) return null;
            int longest = Math.max(o.outWidth, o.outHeight);
            // halve until the result fits the glass: the power-of-two sampling means the answer is at most twice
            // the side asked for, which is the smallest a sampled decode can be without a second scale pass
            int sample = RosterPhoto.sampleFor(longest, maxSide);
            BitmapFactory.Options d = new BitmapFactory.Options();
            d.inSampleSize = sample;
            return BitmapFactory.decodeFile(f.getPath(), d);
        } catch (Throwable t) { return null; }
    }

    /** The viewer itself, once the photo is in memory. */
    static void open(final MainActivity a, final int hospital, final String month, final File f, final Bitmap bm) {
        final Dialog d = Dlg.track(new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen));
        // a full-screen photo covers the tab bar, so hide it while open and restore it when the viewer closes
        if (a.tabBar != null) a.tabBar.setVisibility(View.GONE);
        // the dismiss listener is set once the image view exists: it hands the bitmap back as the viewer closes, so
        // a twelve megapixel photo is not held until the next one replaces it (the fourth review, item 10)
        final ImageView[] holder = new ImageView[1];
        d.setOnDismissListener(x -> {
            if (a.tabBar != null && !a.settingsOpen) a.tabBar.setVisibility(View.VISIBLE);
            if (holder[0] != null) holder[0].setImageDrawable(null);
            if (bm != null && !bm.isRecycled()) bm.recycle();
        });
        // a very dark grey rather than pure black: a roster is a white page, and pure black around it at four in
        // the morning is a flashbulb (my call, 22 Dec)
        final int surround = 0xFF141414;
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(surround);
        ImageView iv = new ImageView(a);
        iv.setScaleType(ImageView.ScaleType.MATRIX);
        iv.setImageBitmap(bm);
        holder[0] = iv;
        new Zoom(iv, bm);
        // the photo takes the space above the buttons, so it is centred in what he can see instead of sitting low
        // behind them with a band of surround above it
        root.addView(iv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        int pad = (int) (a.getResources().getDisplayMetrics().density * 8);
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);
        bar.setPadding(pad, pad, pad, pad);
        bar.addView(pill(a, R.string.photo_change, true, () -> { d.dismiss(); RosterPhoto.pick(a, hospital, month); }));
        bar.addView(pill(a, R.string.photo_delete, false, () -> new Dlg.Builder(a)
                .setMessage(Loc.s(R.string.photo_delete_confirm))
                .setPositiveButton(Loc.s(R.string.photo_delete), (x, w) -> { f.delete(); d.dismiss(); })
                .setNegativeButton(Loc.s(R.string.photo_cancel), null)
                .show()));
        bar.addView(pill(a, R.string.photo_close, false, d::dismiss));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.gravity = Gravity.CENTER_HORIZONTAL;
        root.addView(bar, blp);
        // on a phone with gesture navigation the buttons must sit above the system bar, not under it
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            int bottom = ins.getSystemWindowInsetBottom();
            bar.setPadding(pad, pad, pad, pad + Math.max(0, bottom));
            return ins;
        });

        d.setContentView(root);
        d.show();
    }

    /**
     * One control in the app's own shape: the platform's grey buttons came from the full-screen theme the viewer
     * needs, and they read as a different app bolted under the photo.
     */
    private static TextView pill(MainActivity a, int textId, boolean primary, Runnable onClick) {
        TextView v;
        if (primary) {
            v = a.pill(Loc.s(textId), a.skin().acc, true);
        } else {
            // quiet on the dark: an outline and the label, no fill. Two filled white pills under a white page made
            // them the brightest thing in the frame, which is the glare the dark surround was chosen to avoid
            v = a.tv(Loc.s(textId), UiKit.T_BODY, 0xFFE9EDEF, true);
            v.setGravity(Gravity.CENTER);
            v.setPadding(a.dp(16), a.dp(10), a.dp(16), a.dp(10));
            v.setMinimumHeight(a.dp(Ctrl.on() ? Ctrl.pillHeight() : 48));
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setColor(0x00000000);
            g.setCornerRadius(a.dp(Ctrl.on() ? Ctrl.pillHeight() / 2 : 16));
            g.setStroke(Math.max(1, a.dp(1)), 0xFF6C7478);
            v.setBackground(g);
            a.pressFx(v);
        }
        v.setOnClickListener(x -> onClick.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart((int) (a.getResources().getDisplayMetrics().density * 6));
        v.setLayoutParams(lp);
        return v;
    }

    /** Pinch and drag on one ImageView through its Matrix. The zoom is relative to the fitted picture, 1x to MAX_ZOOM. */
    static final class Zoom implements View.OnTouchListener {
        private final ImageView v;
        private final Bitmap bm;
        private final Matrix fit = new Matrix(), m = new Matrix();
        private final ScaleGestureDetector sd;
        private float zoom = 1f, lx, ly;
        private boolean fitted, dragging;

        Zoom(ImageView v, Bitmap bm) {
            this.v = v;
            this.bm = bm;
            sd = new ScaleGestureDetector(v.getContext(), new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                @Override public boolean onScale(ScaleGestureDetector det) {
                    scale(det.getScaleFactor(), det.getFocusX(), det.getFocusY());
                    return true;
                }
            });
            v.setOnTouchListener(this);
            // fit again on every layout change while he has not zoomed: the buttons below the photo and the system
            // bar both settle after the first layout, and a fit taken before them left the page low with a band of
            // surround above it
            v.addOnLayoutChangeListener((x, l, t, r, b, ol, ot, or, ob) -> { if (zoom == 1f) fit(); });
        }

        private void fit() {
            int vw = v.getWidth(), vh = v.getHeight();
            if (vw == 0 || vh == 0) return;
            fitted = true;
            float s = Math.min((float) vw / bm.getWidth(), (float) vh / bm.getHeight());
            fit.reset();
            fit.postScale(s, s);
            fit.postTranslate((vw - bm.getWidth() * s) / 2f, (vh - bm.getHeight() * s) / 2f);
            zoom = 1f;
            m.set(fit);
            v.setImageMatrix(m);
        }

        private void scale(float factor, float fx, float fy) {
            float nz = Math.max(1f, Math.min(MAX_ZOOM, zoom * factor));
            float k = nz / zoom;
            zoom = nz;
            if (zoom == 1f) m.set(fit);
            else m.postScale(k, k, fx, fy);
            clamp();
        }

        /**
         * Keeps the picture on the screen: zoomed in, its edges never come inside the view, and zoomed out it sits
         * centred. Without this a drag can throw the photo completely off and only a pinch back to 1x brings it back.
         */
        private void clamp() {
            int vw = v.getWidth(), vh = v.getHeight();
            if (vw == 0 || vh == 0) return;
            float[] pts = {0, 0, bm.getWidth(), bm.getHeight()};
            m.mapPoints(pts);
            float dx = keepInside(pts[0], pts[2], vw), dy = keepInside(pts[1], pts[3], vh);
            if (dx != 0 || dy != 0) m.postTranslate(dx, dy);
            v.setImageMatrix(m);
        }

        @Override public boolean onTouch(View view, MotionEvent e) {
            sd.onTouchEvent(e);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lx = e.getX(); ly = e.getY(); dragging = true;
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (sd.isInProgress()) { dragging = false; break; }
                    if (!dragging) { lx = e.getX(); ly = e.getY(); dragging = true; break; }
                    if (zoom > 1f) { m.postTranslate(e.getX() - lx, e.getY() - ly); clamp(); }
                    lx = e.getX(); ly = e.getY();
                    break;
                case MotionEvent.ACTION_POINTER_DOWN:
                case MotionEvent.ACTION_POINTER_UP:
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    break;
                default:
                    break;
            }
            return true;
        }
    }
}
