package com.marwan.shifts;

import android.app.Dialog;
import android.app.Fragment;
import android.graphics.Bitmap;
import android.os.Bundle;

import java.io.File;

/**
 * The open photo, kept across a rotation.
 *
 * Rotating the phone recreates the activity, and the viewer is a window of that activity: it went with it, and he was
 * dropped back on the roster with the photo closed. This fragment is retained across the recreate, so it holds what
 * the window needs - which photo, which page, the decoded pixels and the zoom he was at - and puts the viewer back up
 * in the new activity.
 *
 * The pixels are kept rather than decoded again: the decode is the slow part (a 12 megapixel photo, sampled), and
 * doing it again on every rotation would flash an empty screen where the photo was. They are recycled once, when the
 * viewer is really closed - by the X, the swipe down, or a tool - and not when a rotation takes the window.
 */
public class PhotoFragment extends Fragment {

    static final String TAG = "photo-viewer";

    int hospital;
    String month;
    File f;
    Bitmap bm;
    /** The zoom he was at, so a rotation leaves the small print he was reading where it was. */
    float zoom = 1f;
    /** Whether he had tapped the bars away, for the same reason. */
    boolean barsHidden;
    /** The viewer should be on screen. False once he closes it, and it is what tells a rotation from a close. */
    boolean open;

    /** The window in the current activity, and the tree inside it. Both belong to that activity and go with it. */
    Dialog dlg;
    PhotoViewer.Viewer live;

    /** The one viewer fragment for this activity, added the first time a photo is opened. */
    static PhotoFragment of(MainActivity a) {
        PhotoFragment p = (PhotoFragment) a.getFragmentManager().findFragmentByTag(TAG);
        if (p == null) {
            p = new PhotoFragment();
            a.getFragmentManager().beginTransaction().add(p, TAG).commitAllowingStateLoss();
            // run it now, so the caller and the next caller hold the same fragment: a second `of` that finds nothing
            // yet would make a second fragment and close the wrong one
            a.getFragmentManager().executePendingTransactions();
        }
        return p;
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        setRetainInstance(true);
    }

    /** Opens the viewer on a decoded photo, and remembers it so a rotation can put it back. */
    void show(MainActivity a, int hospital, String month, File f, Bitmap bm, float zoom) {
        if (this.bm != null && this.bm != bm && !this.bm.isRecycled()) this.bm.recycle();
        this.hospital = hospital;
        this.month = month;
        this.f = f;
        this.bm = bm;
        this.zoom = zoom;
        this.open = true;
        present(a);
    }

    /** Puts the window up in this activity, once. */
    void present(MainActivity a) {
        if (live != null || a == null) return;
        if (bm == null || bm.isRecycled()) { open = false; return; }
        live = PhotoViewer.open(a, this);
    }

    /** He closed it: nothing is kept and nothing comes back after a rotation. */
    void close() {
        open = false;
        if (live != null) live.photo.setImageDrawable(null);
        Dialog d = dlg;
        dlg = null;
        live = null;
        if (d != null) d.dismiss();
        if (bm != null && !bm.isRecycled()) bm.recycle();
        bm = null;
        zoom = 1f;
        barsHidden = false;
    }

    /**
     * The window went away: a rotation takes it with the activity, or he closed it. What he was looking at is read off
     * the tree before it is let go, and the pixels are freed only when the viewer is not coming back.
     */
    void dismissed() {
        if (live != null) {
            zoom = live.gestures.zoom();
            // the bars are put away with GONE once the fade ends, so the flag is read off the visibility too
            barsHidden = live.top.getAlpha() < 0.5f || live.top.getVisibility() != android.view.View.VISIBLE;
            live = null;
        }
        dlg = null;
        if (open) return;
        if (bm != null && !bm.isRecycled()) bm.recycle();
        bm = null;
        zoom = 1f;
        barsHidden = false;
    }

    @Override public void onActivityCreated(Bundle b) {
        super.onActivityCreated(b);
        // after a rotation this is the new activity: the photo goes back up in it, at the zoom it was left at
        if (open) present((MainActivity) getActivity());
    }

    /** The activity is going for good, so the pixels go with it. A rotation does not destroy a retained fragment. */
    @Override public void onDestroy() {
        if (bm != null && !bm.isRecycled()) bm.recycle();
        bm = null;
        open = false;
        super.onDestroy();
    }

    @Override public void onDetach() {
        if (live != null) {
            zoom = live.gestures.zoom();
            // the bars are put away with GONE once the fade ends, so the flag is read off the visibility too
            barsHidden = live.top.getAlpha() < 0.5f || live.top.getVisibility() != android.view.View.VISIBLE;
        }
        live = null;
        dlg = null;
        super.onDetach();
    }
}
