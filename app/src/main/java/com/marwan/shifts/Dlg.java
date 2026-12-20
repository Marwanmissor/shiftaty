package com.marwan.shifts;

import android.app.AlertDialog;
import android.content.Context;
import java.lang.ref.WeakReference;
import java.util.ArrayList;

/**
 * The one place a dialog is opened from, so the lock can close what is open.
 *
 * A dialog is its own window and the lock is a view inside the activity, so a dialog opened before the app went
 * to the background used to sit on top of the lock and show the roster he had just locked. Every dialog now
 * registers itself here and the lock closes them all before it puts the cover up.
 */
final class Dlg {
    private Dlg() {}

    private static final ArrayList<WeakReference<android.app.Dialog>> open = new ArrayList<>();

    /** An AlertDialog.Builder that remembers the dialog it showed. Everything else is the framework's. */
    static final class Builder extends AlertDialog.Builder {
        Builder(Context c) { super(c); }
        @Override public AlertDialog show() {
            AlertDialog d = super.show();
            synchronized (open) {
                prune();
                open.add(new WeakReference<>(d));
            }
            return d;
        }
    }

    /**
     * Remembers a dialog opened without Dlg.Builder: the bottom sheets (UiKit.styled, UiKit.styledZoom) and the
     * photo viewer build their own Dialog subclass and never passed through Builder.show, so the lock's cover used
     * to come up behind a sheet that stayed on top of it, showing the roster he had just locked.
     */
    static <T extends android.app.Dialog> T track(T d) {
        synchronized (open) {
            prune();
            open.add(new WeakReference<android.app.Dialog>(d));
        }
        return d;
    }

    /** Closes every dialog this app opened and is still showing. Used by the lock before it covers the app. */
    static void dismissAll() {
        synchronized (open) {
            for (WeakReference<android.app.Dialog> r : new ArrayList<>(open)) {
                android.app.Dialog d = r.get();
                if (d == null) continue;
                try { if (d.isShowing()) d.dismiss(); } catch (Throwable ignored) {}
            }
            open.clear();
        }
    }

    /** Drops the dialogs that are gone. removeIf is API 24 and the app runs on 21, so the loop is written out. */
    private static void prune() {
        for (java.util.Iterator<WeakReference<android.app.Dialog>> it = open.iterator(); it.hasNext(); ) {
            android.app.Dialog d = it.next().get();
            if (d == null || !d.isShowing()) it.remove();
        }
    }

    /** The most recently opened dialog that is still showing, or null. For the tests. */
    static android.app.Dialog lastShown() {
        synchronized (open) {
            prune();
            for (int i = open.size() - 1; i >= 0; i--) {
                android.app.Dialog d = open.get(i).get();
                if (d != null && d.isShowing()) return d;
            }
            return null;
        }
    }

    /** How many dialogs this app has opened and not yet closed. For the tests. */
    static int openCount() {
        synchronized (open) {
            prune();
            return open.size();
        }
    }
}
