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

    /**
     * The newest dialog, held strongly so {@link #lastShown()} can answer what its name says. The list above holds
     * weak references, and the collector does clear them in the test JVM: a test that opened a sheet and asked which
     * one was up could be told there was none, or a count taken twice could come back smaller the second time, which
     * is how CopyPrevTest failed on 2c603738 (expected 2, was 1). While a dialog is on screen the window holds it
     * anyway, so this keeps nothing alive that was not already; it is dropped the moment the dialog stops showing.
     */
    private static android.app.Dialog newest;

    /**
     * The app's one confirmation box. It used to be a plain AlertDialog.Builder, which drew on the app's Android
     * theme - a fixed dark Material box - so every confirm in a light app came out dark. It builds the app's own
     * surface instead: the skin's card, radius, type and accent, in both themes. Every confirm in the app comes
     * through here, so there is one box to fix and no second set of colours to drift.
     */
    static final class Builder extends AlertDialog.Builder {
        private final Context c;
        private CharSequence title, msg, pos, neg, neu;
        private android.content.DialogInterface.OnClickListener posL, negL, neuL;
        private android.content.DialogInterface.OnCancelListener cancelL;
        private android.view.View view;
        private boolean cancelable = true;
        /** The «تمام» the box actually draws. getButton(BUTTON_POSITIVE) is the platform's own button, which this
         *  builder never adds, so a caller that bound its checking there bound it to a view nobody can press. */
        private android.widget.TextView posView;
        android.widget.TextView positiveView() { return posView; }

        Builder(Context c) { super(c); this.c = c; }

        @Override public Builder setTitle(CharSequence t) { title = t; return this; }
        @Override public Builder setMessage(CharSequence m) { msg = m; return this; }
        @Override public Builder setView(android.view.View v) { view = v; return this; }
        @Override public Builder setCancelable(boolean b) { cancelable = b; return this; }
        @Override public Builder setPositiveButton(CharSequence t, android.content.DialogInterface.OnClickListener l) { pos = t; posL = l; return this; }
        @Override public Builder setNegativeButton(CharSequence t, android.content.DialogInterface.OnClickListener l) { neg = t; negL = l; return this; }
        /** The escape hatch on a dialog that deletes something: it was dropped, so "back up now" never appeared. */
        @Override public Builder setNeutralButton(CharSequence t, android.content.DialogInterface.OnClickListener l) { neu = t; neuL = l; return this; }
        @Override public Builder setOnCancelListener(android.content.DialogInterface.OnCancelListener l) { cancelL = l; return this; }

        @Override public AlertDialog show() {
            if (!(c instanceof MainActivity)) {
                AlertDialog d = super.show();
                synchronized (open) { prune(); open.add(new WeakReference<>(d)); }
                return d;
            }
            final MainActivity a = (MainActivity) c;
            android.widget.LinearLayout box = new android.widget.LinearLayout(a);
            box.setOrientation(android.widget.LinearLayout.VERTICAL);
            box.setBackground(a.sheet(20));
            box.setPadding(a.dp(18), a.dp(16), a.dp(18), a.dp(14));
            if (title != null) box.addView(a.tv(title.toString(), 17, a.sk().txt, true));
            if (msg != null) {
                android.widget.TextView m = a.tv(msg.toString(), a.T_SMALL, a.sk().muted, false);
                m.setPadding(0, a.dp(8), 0, 0);
                box.addView(m);
            }
            if (view != null) box.addView(view);
            final AlertDialog dlg = a.centred(box);
            dlg.setCancelable(cancelable);
            if (cancelL != null) dlg.setOnCancelListener(cancelL);
            if (neu != null) {
                android.widget.TextView mid = a.tv(neu.toString(), 16, a.sk().txt, false);
                mid.setGravity(android.view.Gravity.CENTER);
                mid.setPadding(a.dp(8), a.dp(12), a.dp(8), a.dp(12));
                mid.setMinHeight(a.dp(48));
                android.widget.LinearLayout.LayoutParams mp = new android.widget.LinearLayout.LayoutParams(-1, -2);
                mp.topMargin = a.dp(12);
                mid.setOnClickListener(v -> { dlg.dismiss(); if (neuL != null) neuL.onClick(dlg, 0); });
                box.addView(mid, mp);
            }
            if (pos != null) {
                android.widget.TextView yes = a.tv(pos.toString(), 16, a.btnInk(a.sk().acc), true);
                yes.setGravity(android.view.Gravity.CENTER);
                yes.setBackground(a.btn(a.sk().acc));
                yes.setPadding(a.dp(8), a.dp(12), a.dp(8), a.dp(12));
                android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = a.dp(14);
                yes.setOnClickListener(v -> { dlg.dismiss(); if (posL != null) posL.onClick(dlg, 0); });
                posView = yes;
                box.addView(yes, lp);
            }
            if (neg != null) {
                // the second action is a button, not a bare word: full width, the same height language as the
                // primary, outlined in the skin's line colour with the accent's own ink, and a real 48dp target
                android.widget.TextView no = a.tv(neg.toString(), 16, a.sk().txt, false);
                no.setGravity(android.view.Gravity.CENTER);
                android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                // the surface carries it, not a hairline: the outline flag is off
                g.setColor(a.sk().s2);
                g.setCornerRadius(a.dp(16));
                a.edge(g, 1, a.sk().line);
                no.setBackground(g);
                no.setPadding(a.dp(8), a.dp(12), a.dp(8), a.dp(12));
                no.setMinHeight(a.dp(48));
                no.setOnClickListener(v -> { dlg.dismiss(); if (negL != null) negL.onClick(dlg, 0); });
                android.widget.LinearLayout.LayoutParams np = new android.widget.LinearLayout.LayoutParams(-1, -2);
                np.topMargin = a.dp(8);
                box.addView(no, np);
            }
            dlg.show();
            return dlg;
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
            newest = d;
        }
        return d;
    }

    /**
     * The path a dialog wants taken when it is closed from outside, instead of a bare dismiss(). The photo viewer is
     * the one that needs it: it hides the tab bar when it opens and puts it back when it is closed, and only its own
     * close says the window is going away rather than being taken by a rotation.
     */
    private static final java.util.Map<android.app.Dialog, Runnable> closers = new java.util.WeakHashMap<>();

    /** Tells the lock how to close this dialog properly, rather than dropping it where it stands. */
    static <T extends android.app.Dialog> T closeThrough(T d, Runnable path) {
        synchronized (open) { closers.put(d, path); }
        return d;
    }

    /**
     * Closes every dialog this app opened and is still showing. Used by the lock before it covers the app.
     *
     * A dialog that named its own close path is closed through it: dismissing the photo viewer from here left the tab
     * bar hidden, because the viewer only puts it back on the path he takes himself (Gemini on b4f665b, 25 December).
     * The paths run outside the lock's own lock, since a close path dismisses its dialog and that comes back in here.
     */
    static void dismissAll() {
        java.util.List<Runnable> paths = new java.util.ArrayList<>();
        java.util.List<android.app.Dialog> rest = new java.util.ArrayList<>();
        synchronized (open) {
            for (WeakReference<android.app.Dialog> r : new ArrayList<>(open)) {
                android.app.Dialog d = r.get();
                if (d == null) continue;
                Runnable path = closers.remove(d);
                if (path != null) paths.add(path);
                else if (d.isShowing()) rest.add(d);
            }
            open.clear();
            newest = null;
        }
        for (Runnable path : paths) { try { path.run(); } catch (Throwable ignored) {} }
        for (android.app.Dialog d : rest) { try { if (d.isShowing()) d.dismiss(); } catch (Throwable ignored) {} }
    }

    /** Drops the dialogs that are gone. removeIf is API 24 and the app runs on 21, so the loop is written out. */
    private static void prune() {
        if (newest != null && !newest.isShowing()) newest = null;
        for (java.util.Iterator<WeakReference<android.app.Dialog>> it = open.iterator(); it.hasNext(); ) {
            android.app.Dialog d = it.next().get();
            if (d == null || !d.isShowing()) it.remove();
        }
    }

    /** The most recently opened dialog that is still showing, or null. For the tests. */
    static android.app.Dialog lastShown() {
        synchronized (open) {
            prune();
            if (newest != null && newest.isShowing()) return newest;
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
