package com.marwan.shifts;

import android.content.Intent;
import android.os.Build;

/**
 * «بلّغ عن مشكلة»: one tap opens the app's WhatsApp group. WhatsApp takes no ready text for a group, so the details a
 * report needs are left on the clipboard for him to paste if he wants to: the phone, the version, whether the alerts
 * can ring, and the last crash. Nothing of the roster is in them: no hospital, no shift, no note, no name.
 */
final class Report {
    private Report() {}

    /** The app's WhatsApp group. The link is here and nowhere else: resetting it in WhatsApp breaks the builds out there. */
    static final String GROUP = "https://chat.whatsapp.com/KS1cRwMcJSf35JQxMawOIi";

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

    /** Straight to the group. A phone with nothing that opens the link still gets the message to send some other way. */
    static void open(MainActivity a) {
        boolean copied = false;
        try {
            ((android.content.ClipboardManager) a.getSystemService(android.content.Context.CLIPBOARD_SERVICE))
                    .setPrimaryClip(android.content.ClipData.newPlainText("Shiftaty", text(a)));
            copied = true;
        } catch (Throwable ignored) {}
        try { a.startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(GROUP))); }
        catch (Throwable t) { send(a); return; }
        if (copied) android.widget.Toast.makeText(a, Loc.s(R.string.report_copied), android.widget.Toast.LENGTH_LONG).show();
    }
}
