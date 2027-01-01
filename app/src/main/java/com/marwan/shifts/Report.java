package com.marwan.shifts;

import android.content.Intent;
import android.os.Build;

/**
 * «بلّغ عن مشكلة»: a message he can read, edit and send himself, through whatever app he picks. It carries the phone,
 * the version, whether the alerts can ring, and the last crash. Nothing of the roster is in it: no hospital, no shift,
 * no note, no name.
 */
final class Report {
    private Report() {}

    /** The app's WhatsApp group. Empty hides its row; the invite link goes here and nowhere else. */
    static final String GROUP = "";

    static String text(MainActivity a) {
        StringBuilder b = new StringBuilder();
        b.append(Loc.s(R.string.report_head)).append("\n\n\n---\n");
        b.append("Shiftaty ").append(a.ver()).append(" (").append(BuildConfig.VERSION_CODE).append(") ")
                .append(BuildConfig.GIT_HASH).append('\n');
        b.append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append(" · Android ")
                .append(Build.VERSION.RELEASE).append('\n');
        b.append("notifications ").append(yes(Reminder.canNotify(a)))
                .append(" · exact alarms ").append(yes(Awake.exactOk(a)))
                .append(" · battery exempt ").append(yes(Awake.exempt(a)))
                .append(" · full screen ").append(yes(Awake.fullScreenOk(a))).append('\n');
        String crash = CrashLog.last(a);
        if (crash != null) b.append("\nlast crash: ").append(crash);
        return b.toString();
    }

    private static String yes(boolean v) { return v ? "yes" : "NO"; }

    static void send(MainActivity a) {
        a.chooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text(a)),
                R.string.report_title);
    }

    static void openGroup(MainActivity a) {
        try { a.startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(GROUP))); }
        catch (Throwable t) {
            android.widget.Toast.makeText(a, Loc.s(R.string.share_none), android.widget.Toast.LENGTH_LONG).show();
        }
    }
}
