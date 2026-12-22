package com.marwan.shifts;

import android.app.AlertDialog;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * «فيه تحديث جديد»: the one question the app asks when it opens and the release check has really found a newer
 * version. Two answers, «حدّث الآن» and «مش دلوقتي»; the second is remembered for that release, so it is asked once
 * and not every time he opens the app.
 */
final class UpdateDialog {
    private UpdateDialog() {}

    /** The sheet it last built, for the frame test that renders it without a window. */
    static LinearLayout lastBox;

    /** The release he put off. A newer one has a different tag, so it asks again. */
    static final String SKIP = "updSkip";

    /** True when there is a newer release he has not put off yet. */
    static boolean wanted(MainActivity a) {
        if (!a.sp.getBoolean(Sync.A_FOUND, false)) return false;
        String tag = a.sp.getString(Sync.A_TAG, "");
        return tag.length() > 0 && !tag.equals(a.sp.getString(SKIP, ""));
    }

    /** Shows the question when it applies. Nothing else that is already asking him is covered by it. */
    static void maybeShow(final MainActivity a) {
        if (!wanted(a) || Dlg.openCount() > 0) return;
        final String tag = a.sp.getString(Sync.A_TAG, "");
        final String version = Version.plain(tag);
        UiKit.Skin sk = a.skin();
        LinearLayout box = a.dialogBox();
        lastBox = box;
        final AlertDialog dlg = a.styled(box);

        // the bell, the way the screenshot he sent has it: one mark, then the question
        Glyphs.Icon bell = new Glyphs.Icon(a, Glyphs.BELL, sk.acc);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(a.dp(30), a.dp(30));
        blp.gravity = Gravity.CENTER_HORIZONTAL;
        blp.bottomMargin = a.dp(10);
        box.addView(bell, blp);

        TextView q = a.tv(Loc.s(R.string.upd_new_title), UiKit.T_TITLE, sk.txt, true);
        q.setGravity(Gravity.CENTER);
        box.addView(q);
        TextView q2 = a.tv(Loc.s(R.string.upd_new_q), UiKit.T_TITLE, sk.txt, true);
        q2.setGravity(Gravity.CENTER);
        q2.setPadding(0, 0, 0, a.dp(8));
        box.addView(q2);

        // what it does, and what stays as it is
        TextView body = a.tv(Loc.s(R.string.upd_new_body), UiKit.T_BODY, sk.muted, false);
        body.setGravity(Gravity.CENTER);
        Loc.direction(body);
        body.setPadding(0, 0, 0, a.dp(14));
        box.addView(body);
        if (version.length() > 0) {
            TextView line = a.tv(Loc.f(R.string.upd_new_line, version), UiKit.T_MICRO, sk.muted, false);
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
        now.addView(a.tv(Loc.s(R.string.upd_now), UiKit.T_BODY, ink, true));
        now.setOnClickListener(v -> { dlg.dismiss(); Sync.downloadAndInstall(a, ok -> { }); });
        a.pressFx(now);
        box.addView(now, new LinearLayout.LayoutParams(-1, -2));

        // the secondary: plain, no fill
        TextView later = a.tv(Loc.s(R.string.upd_later), UiKit.T_BODY, sk.muted, true);
        later.setGravity(Gravity.CENTER);
        later.setPadding(0, a.dp(14), 0, a.dp(4));
        later.setOnClickListener(v -> {
            a.sp.edit().putString(SKIP, tag).apply();
            dlg.dismiss();
        });
        box.addView(later);

        dlg.show();
        dlg.getWindow().setLayout(a.dialogWidth(0.9f), -2);
    }
}
