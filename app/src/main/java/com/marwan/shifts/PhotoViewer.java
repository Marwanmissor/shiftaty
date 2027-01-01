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
    static float keepInside(float lo, float hi, int window) { return PhotoGestures.keepInside(lo, hi, window); }

    private PhotoViewer() {}

    static void show(final MainActivity a, final int hospital, final String month, final File f) {
        // the decode runs off the main thread and at a sample size: a 12 megapixel photo is about 48 MB decoded,
        // and doing that on the tap froze the screen and could run a small phone out of memory before the viewer
        // ever opened
        final int side = screenSide(a);
        // the photo is opened through the retained fragment, so a rotation puts it back up instead of dropping him
        // on the roster with the viewer gone
        final PhotoFragment holder = PhotoFragment.of(a);
        new Thread(() -> {
            final Bitmap bm = decodeForViewer(f, side);
            a.runOnUiThread(() -> {
                // the decode can land after he has left the screen: a viewer opened on a finishing activity is a
                // window with no app behind it, and the bitmap it holds is never freed (the fourth review, item 10)
                if (a.isFinishing() || a.isDestroyed()) { if (bm != null && !bm.isRecycled()) bm.recycle(); return; }
                if (bm == null) { Toast.makeText(a, Loc.s(R.string.photo_save_failed), Toast.LENGTH_SHORT).show(); return; }
                holder.show(a, hospital, month, f, bm, 1f);
            });
        }, "photo-decode").start();
    }

    /**
     * The photo decoded at twice the glass, so a zoom into the small print still has pixels rather than a blur, and
     * at the glass itself when that bigger decode runs the phone out of memory. The cap is the same one the saver
     * uses, so nothing larger than the file already holds is ever asked for.
     */
    static Bitmap decodeForViewer(File f, int screenSide) {
        int side = Math.min(RosterPhoto.MAX_SIDE, Math.max(480, screenSide) * 2);
        Bitmap bm = decodeSampled(f, side);
        if (bm == null) bm = decodeSampled(f, Math.max(480, screenSide));
        return bm;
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

    /** The viewer's view tree, once the photo is in memory: the page, the two bars, and the gestures on them. */
    static final class Viewer {
        FrameLayout root;
        ImageView photo;
        PhotoGestures.Host host;
        View top, bottom;
        PhotoGestures gestures;
        void toggleBars() { PhotoViewer.toggleBars(top, bottom); }
    }

    /** Builds the page, the bars and the gestures. One tree, used by the dialog and by the pictures of it. */
    static Viewer build(final MainActivity a, final int hospital, final String month, final File f, final Bitmap bm,
                        final Runnable close) {
        final Viewer vw = new Viewer();
        final int surround = 0xFF0B0D12;
        final FrameLayout root = new FrameLayout(a);
        vw.root = root;
        root.setBackgroundColor(surround);
        final ImageView iv = new ImageView(a);
        iv.setScaleType(ImageView.ScaleType.MATRIX);
        iv.setImageBitmap(bm);
        root.addView(iv, new FrameLayout.LayoutParams(-1, -1));

        // the two floating bars: the page he is looking at and the way out above, the tools below
        final LinearLayout top = hud(a, true);
        final LinearLayout bottom = hud(a, false);
        final TextView title = a.tv(hospMonth(a, hospital, month), UiKit.T_BODY, 0xFFE9EDEF, true);
        title.setMaxLines(1);
        final TextView badge = a.tv("", 12, 0xFFE9EDEF, true);
        badge.setAlpha(0f);
        badge.setPadding(a.dp(8), a.dp(2), a.dp(8), a.dp(2));
        badge.setMinWidth(a.dp(46));
        badge.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable bp = new android.graphics.drawable.GradientDrawable();
        bp.setColor(0x40FFFFFF);
        bp.setCornerRadius(a.dp(10));
        badge.setBackground(bp);
        TextView closeBtn = a.tv("✕", 20, 0xFFE9EDEF, true);
        // the cross is a glyph, so it carries no name of its own: a screen reader had nothing to read on the way out
        closeBtn.setContentDescription(Loc.s(R.string.photo_close));
        closeBtn.setPadding(a.dp(10), a.dp(2), a.dp(10), a.dp(2));
        closeBtn.setOnClickListener(x -> close.run());
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
        top.addView(title, tlp);
        LinearLayout.LayoutParams blp0 = new LinearLayout.LayoutParams(-2, -2);
        blp0.setMarginStart(a.dp(10));
        blp0.setMarginEnd(a.dp(4));
        top.addView(badge, blp0);
        top.addView(closeBtn);

        LinearLayout dock = new LinearLayout(a);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        // the dock follows the app's direction: in an RTL layout the rightmost control is where the thumb lands
        // first, and that is rotate, never delete
        Loc.applyDirection(dock);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        bottom.addView(dock, new LinearLayout.LayoutParams(-1, -2));
        dock.addView(tool(a, R.string.photo_rotate, () -> a.work(() -> RosterPhoto.rotate90(f), r -> {
            // a turn that did not work used to close the photo and say nothing, which read as a photo lost
            if (!Boolean.TRUE.equals(r)) {
                android.widget.Toast.makeText(a, Loc.s(R.string.photo_save_failed), android.widget.Toast.LENGTH_LONG).show();
                return;
            }
            close.run();
            show(a, hospital, month, f);
        })));
        dock.addView(tool(a, R.string.photo_change, () -> { close.run(); RosterPhoto.pick(a, hospital, month); }));
        dock.addView(tool(a, R.string.photo_share, () -> RosterPhoto.share(a, hospital, month, f)));
        dock.addView(tool(a, R.string.photo_delete, () -> new Dlg.Builder(a)
                .setMessage(Loc.s(R.string.photo_delete_confirm))
                .setPositiveButton(Loc.s(R.string.photo_delete), (x, w) -> {
                    f.delete();
                    close.run();
                    a.animNext = false;
                    a.render();
                })
                .setNegativeButton(Loc.s(R.string.photo_cancel), null)
                .show()));

        FrameLayout.LayoutParams tlp2 = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        FrameLayout.LayoutParams blp2 = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        root.addView(top, tlp2);
        root.addView(bottom, blp2);
        // the bars sit inside the system's own edges: a gesture bar over the tools reads as a cut-off button
        final int pad = a.dp(10);
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            top.setPadding(pad, pad + Math.max(0, ins.getSystemWindowInsetTop()), pad, pad);
            bottom.setPadding(pad, pad, pad, pad + Math.max(0, ins.getSystemWindowInsetBottom()));
            return ins;
        });

        final PhotoGestures[] g = new PhotoGestures[1];
        g[0] = new PhotoGestures(iv, bm, new PhotoGestures.Host() {
            private Runnable hideBadge;
            @Override public void onZoom(float zoom) {
                // the figure he is at, while he is moving: it goes away a second after he stops
                badge.setText(zoom > 1.02f ? String.format(java.util.Locale.US, "%.1f×", zoom) : "");
                badge.setAlpha(zoom > 1.02f ? 1f : 0f);
                if (hideBadge != null) badge.removeCallbacks(hideBadge);
                hideBadge = () -> badge.animate().alpha(0f).setDuration(200).start();
                badge.postDelayed(hideBadge, 1000);
            }
            @Override public void onSwipe(float dy) {
                float k = Math.max(0f, 1f - dy / (dismissSpan(a)));
                root.setBackgroundColor(android.graphics.Color.argb((int) (255 * k), 0x0B, 0x0D, 0x12));
                // a bar that is away is GONE, and giving it an alpha while it is GONE left the two disagreeing: the
                // next tap read it as visible and hid it again, so bringing the bars back took two taps
                // visibility, not the alpha: past half the span the alpha is below the "up" threshold, and guarding on
                // that left the bars stuck half transparent when the pull sprang back
                if (top.getVisibility() == View.VISIBLE) top.setAlpha(k);
                if (bottom.getVisibility() == View.VISIBLE) bottom.setAlpha(k);
            }
            @Override public void onTap() { toggleBars(top, bottom); }
            @Override public void onDismiss() { close.run(); }
        });
        vw.host = g[0].host;    // the swipe path itself, so a test drives the pull instead of setting an alpha by hand
        vw.photo = iv;
        vw.top = top;
        vw.bottom = bottom;
        vw.gestures = g[0];
        return vw;
    }

    /**
     * The viewer itself, once the photo is in memory. Built from what the retained fragment holds, so the same call
     * serves a first open and the reopen after a rotation.
     */
    static Viewer open(final MainActivity a, final PhotoFragment holder) {
        final Dialog d = Dlg.track(new Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen));
        // the lock closes this window from outside: it must go through the close he uses, or the tab bar stays hidden
        Dlg.closeThrough(d, holder::close);
        // a full-screen photo covers the tab bar, so hide it while open and restore it when the viewer closes
        if (a.tabBar != null) a.tabBar.setVisibility(View.GONE);
        final Viewer vw = build(a, holder.hospital, holder.month, holder.f, holder.bm, holder::close);
        holder.dlg = d;
        holder.live = vw;
        d.setOnDismissListener(x -> {
            holder.dismissed();
            // a rotation took the window with the activity: the photo is kept and put up again in the new one, and
            // the tab bar there is hidden by the open that follows
            if (holder.open) return;
            if (a.tabBar != null && !a.settingsOpen) a.tabBar.setVisibility(View.VISIBLE);
        });
        // the back button dismisses a window without going through any control: it is a close, not a rotation
        d.setOnCancelListener(x -> holder.close());
        d.setContentView(vw.root);
        d.show();
        // what he was looking at before the rotation: the same zoom, and the bars as he had left them
        if (holder.zoom > 1.02f) vw.gestures.restore(holder.zoom);
        if (holder.barsHidden) toggleBars(vw.top, vw.bottom);
        return vw;
    }

    /** The dark the page is shown on, faded as he pulls it down. */
    private static float dismissSpan(MainActivity a) {
        return Math.max(1f, a.getResources().getDisplayMetrics().heightPixels * 0.35f);
    }

    /** One of the two floating bars: a translucent rounded strip, with the app's own spacing inside it. */
    private static LinearLayout hud(MainActivity a, boolean horizontal) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(horizontal ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        int p = a.dp(10);
        l.setPadding(p, p, p, p);
        // a dark glass, not the light one the app uses on a card: this sits over a white page, and white ink on a
        // pale strip disappeared the moment the photo was behind it
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0xF2101317);
        bg.setCornerRadius(a.dp(18));
        bg.setStroke(Math.max(1, a.dp(1)), 0x4DFFFFFF);
        l.setBackground(bg);
        return l;
    }

    /** A tool in the bottom dock: the label, in the app's own shape, sized to share the strip evenly. */
    private static TextView tool(MainActivity a, int textId, Runnable onClick) {
        TextView v = a.tv(Loc.s(textId), 12, 0xFFE9EDEF, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(a.dp(6), a.dp(8), a.dp(6), a.dp(8));
        v.setOnClickListener(x -> onClick.run());
        a.pressFx(v);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        return v;
    }

    /** One tap puts both bars away and brings them back, so nothing sits over the table he is reading. */
    /**
     * Whether the bars are on the screen. Visibility is the truth and the alpha follows it: reading the alpha alone
     * let a bar be "up" while it was GONE.
     */
    static boolean barsUp(View top) { return top.getVisibility() == View.VISIBLE && top.getAlpha() > 0.5f; }

    static void toggleBars(final View top, final View bottom) {
        boolean hide = barsUp(top);
        // one fade at a time: a tap during the previous one left the older animation to finish and set its own end
        // state, which is how a bar could end up GONE with an alpha on it
        top.animate().cancel();
        bottom.animate().cancel();
        float to = hide ? 0f : 1f;
        if (!hide) { top.setVisibility(View.VISIBLE); bottom.setVisibility(View.VISIBLE); }
        // nothing invisible is a control: the dock stayed tappable while it was faded out, so «امسح» sat under a
        // finger on a bar nobody could see, over a photo he had just taken
        top.setClickable(!hide);
        bottom.setClickable(!hide);
        for (final View v : new View[]{top, bottom}) {
            v.animate().alpha(to).setDuration(200).withEndAction(() -> { if (hide) v.setVisibility(View.GONE); }).start();
        }
    }

    /** «مستشفى صيدناوي · ديسمبر ٢٠٢٦»: which page of which month this is. */
    static String hospMonth(MainActivity a, int hospital, String month) {
        String who = a.hospName(hospital);
        String when = month;
        try {
            String[] p = month.split("-");
            int m = Integer.parseInt(p[1]) - 1;
            when = MainActivity.MONTHS[m] + " " + MainActivity.ar(Integer.parseInt(p[0]));
        } catch (Throwable ignored) {}
        return who + " · " + when;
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
}
