package com.marwan.shifts;

import android.app.AlertDialog;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * «فيه تحديث جديد»: the one question the app asks when it opens and the release check has really found a newer
 * version. Two answers, «حدّث الآن» and «بعدين»; the second is good for a day for that release, and then opening the
 * app asks again: put off for ever, one tap in the middle of a shift lost him the update. «حدّث الآن» keeps the question on screen and turns it into the counter, so the
 * file comes down while he watches it instead of behind a sheet that closed on the tap.
 */
final class UpdateDialog {
    private UpdateDialog() {}

    /** The sheet it last built, for the frame test that renders it without a window. */
    static LinearLayout lastBox;

    /** What the question is made of, so the counter can take the place of the two answers where they stand. */
    static final class Sheet {
        AlertDialog dlg;
        LinearLayout box;
        View now, later;
        TextView busy;
    }

    static Sheet lastSheet;

    /** The release he put off. A newer one has a different tag, so it asks again. */
    static final String SKIP = "updSkip";
    /** When he put it off. An answer with no time on it was given before there was one, and stays as it was. */
    static final String SKIP_AT = "updSkipAt";
    static final long LATER_MS = 24 * 3600 * 1000L;

    static boolean putOff(android.content.SharedPreferences sp, String tag, long now) {
        if (!tag.equals(sp.getString(SKIP, ""))) return false;
        long at = sp.getLong(SKIP_AT, 0L);
        return at == 0L || (now >= at && now - at < LATER_MS);
    }

    /**
     * True when there is a newer release he has not put off yet.
     *
     * The running build has the last word, not the stored answer: an offer for the build already on the phone is not
     * an offer, whatever the record says. He updated, opened the app, and was asked about the update he had just taken
     * once more, because the record was cleared on a worker thread after the question had already been put.
     */
    static boolean wanted(MainActivity a) {
        // the state, not the stored answer: a release at or below the build running now is not an offer, and a
        // release already downloaded is still an offer - one he can take without downloading it again
        if (Sync.state(a) == Sync.UPD_NONE) return false;
        String tag = a.sp.getString(Sync.A_TAG, "");
        return !putOff(a.sp, tag, System.currentTimeMillis());
    }

    /** Set while the question is waiting for whatever else is on screen to finish asking. */
    private static boolean queued;

    /** Shows the question when it applies. Nothing else that is already asking him is covered by it. */
    static void maybeShow(final MainActivity a) { ask(a, 0); }

    /**
     * The question waits its turn instead of being dropped: a screen that opened with another dialog on it used to
     * lose the question for that whole open, and he only heard about the release the next time he came back.
     */
    private static void ask(final MainActivity a, final int tries) {
        if (!wanted(a)) { queued = false; return; }
        // once a visit: the stored answer asks as the app opens and the fresh one asks when it lands, and a sheet he
        // had just closed came straight back
        if (a.sp.getString(Sync.A_TAG, "").equals(a.updAsked)) { queued = false; return; }
        if (Dlg.openCount() > 0) {
            if (queued || tries >= 12) return;
            queued = true;
            // a handler on the main thread, not the decor view: a view that is not attached yet holds its posted
            // runnables until it is, and the question is asked from the very start of the screen
            try {
                new android.os.Handler(android.os.Looper.getMainLooper())
                        .postDelayed(() -> {
                            queued = false;
                            // the screen can be gone by the time the turn comes: asking on a finished activity put a
                            // sheet on a window that no longer exists
                            if (a.isFinishing() || a.isDestroyed()) return;
                            ask(a, tries + 1);
                        }, 1200);
            } catch (Throwable t) { queued = false; }
            return;
        }
        final String tag = a.sp.getString(Sync.A_TAG, "");
        final String version = Version.plain(tag);
        UiKit.Skin sk = a.skin();
        LinearLayout box = a.dialogBox();
        lastBox = box;
        final AlertDialog dlg = a.styled(box);
        final Sheet sheet = new Sheet();
        sheet.dlg = dlg;
        sheet.box = box;
        lastSheet = sheet;

        // the bell, the way the screenshot he sent has it: one mark, then the question
        Glyphs.Icon bell = new Glyphs.Icon(a, Glyphs.BELL, sk.acc);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(a.dp(30), a.dp(30));
        blp.gravity = Gravity.CENTER_HORIZONTAL;
        blp.bottomMargin = a.dp(10);
        box.addView(bell, blp);

        TextView q = a.tv(Loc.s(R.string.upd_new_title), UiKit.T_TITLE, sk.txt, true);
        q.setGravity(Gravity.CENTER);
        box.addView(q);
        // one title, and the body asks and answers: a second question line under it repeated the same word three
        // times in one sheet (his note, 22 Dec)
        q.setPadding(0, 0, 0, a.dp(8));

        // what it does, and what stays as it is
        TextView body = a.tv(Loc.s(R.string.upd_new_body), UiKit.T_BODY, sk.muted, false);
        body.setGravity(Gravity.CENTER);
        Loc.direction(body);
        body.setPadding(0, 0, 0, a.dp(14));
        box.addView(body);
        if (version.length() > 0) {
            // the real version, in the words the settings card already uses: no developer language about where it lives
            TextView line = a.tv(Loc.f(R.string.upd_available, version), UiKit.T_MICRO, sk.muted, false);
            line.setGravity(Gravity.CENTER);
            line.setPadding(0, 0, 0, a.dp(10));
            box.addView(line);
        }

        // the primary: filled, the width of the sheet
        int ink = Ctrl.on() ? Ctrl.primaryInk(sk.acc) : UiKit.inkOnSolid(UiKit.solid(sk.acc));
        LinearLayout now = new LinearLayout(a);
        now.setGravity(Gravity.CENTER);
        now.setMinimumHeight(a.dp(Ctrl.on() ? Ctrl.actionHeight() : 48));
        now.setBackground(Ctrl.on() ? Ctrl.primary(sk.acc) : Glass.solidBox(16, UiKit.solid(sk.acc), 0, 0));
        // a file already downloaded is installed from here: the sheet offered the download again for as long as a
        // newer release existed, whatever was on the phone (his report, 26 December)
        final boolean ready = Sync.state(a) == Sync.UPD_READY;
        now.addView(a.tv(Loc.s(ready ? R.string.upd_install_now : R.string.upd_now), UiKit.T_BODY, ink, true));
        now.setOnClickListener(v -> {
            if (Sync.state(a) == Sync.UPD_READY) {
                dlg.dismiss();
                if (!Sync.install(a, Sync.readyFile(a)) && !Sync.takeAskedInstall()) Sync.openPage(a);
            } else start(a, sheet);
        });
        a.pressFx(now);
        box.addView(now, new LinearLayout.LayoutParams(-1, -2));
        sheet.now = now;

        // the secondary: plain, no fill
        TextView later = a.tv(Loc.s(R.string.upd_later), UiKit.T_BODY, sk.muted, true);
        later.setGravity(Gravity.CENTER);
        later.setPadding(0, a.dp(14), 0, a.dp(4));
        later.setOnClickListener(v -> {
            a.sp.edit().putString(SKIP, tag).putLong(SKIP_AT, System.currentTimeMillis()).apply();
            dlg.dismiss();
        });
        box.addView(later);
        sheet.later = later;

        // a sheet he closed himself is not watched by the download any more
        // The two statics are deliberately left alone here. Clearing them on dismissal is the right thing for memory
        // and the wrong thing for the app: the sheet's own screens read it after a dismissal to finish what the
        // dismissal started, and four tests hold that. Reverted, and the leak is recorded rather than half-fixed.
        dlg.setOnDismissListener(d -> { if (Sync.UPD_TICK != null) Sync.UPD_TICK = null; });

        a.updAsked = tag;
        dlg.show();
        dlg.getWindow().setLayout(a.dialogWidth(0.9f), -2);
    }

    /** «حدّث الآن»: the two answers give their place to the counter and the file starts coming down here. */
    static void start(final MainActivity a, final Sheet sheet) {
        busyState(a, sheet);
        Sync.UPD_TICK = () -> a.runOnUiThread(() -> busy(sheet, a, Sync.UPD_PCT));
        Sync.downloadAndInstall(a, ok -> {
            Sync.UPD_TICK = null;
            sheet.dlg.dismiss();
            if (!ok && !Sync.takeAskedInstall()) Sync.openPage(a);
        });
    }

    /**
     * The question as it reads while the file is coming down: the two answers hidden, one line in their place. Split
     * out from the tap so the frame test can draw this state without a download.
     */
    static void busyState(final MainActivity a, final Sheet sheet) {
        if (sheet == null) return;
        sheet.now.setVisibility(View.GONE);
        sheet.later.setVisibility(View.GONE);
        busy(sheet, a, 0);
    }

    /**
     * Draws the counter. A percentage when the file said how big it is, and the megabytes so far when it did not,
     * because a counter that only ever says nothing is worse than no counter.
     */
    static void busy(Sheet sheet, MainActivity a, int pct) {
        if (sheet == null) return;
        if (sheet.busy == null) {
            sheet.busy = a.tv("", UiKit.T_BODY, a.skin().muted, true);
            sheet.busy.setGravity(Gravity.CENTER);
            sheet.busy.setPadding(0, a.dp(10), 0, a.dp(6));
            sheet.box.addView(sheet.busy);
        }
        String text;
        if (pct >= 0) text = Loc.f(R.string.upd_dl_pct, a.numLoc(pct));
        else text = Loc.f(R.string.upd_dl_mb, a.numLoc(Math.round(Sync.UPD_DONE / 10485.76) / 100.0));
        sheet.busy.setText(text);
    }
}
