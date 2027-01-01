package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * The one line Today may say above the roster: an alarm that will not ring, a crash nobody has heard about, or a
 * roster that lives on this phone only. One at a time, worst first, because three warnings in a stack are read as
 * none. The rules are pure, so each can be tested without the phone in the room.
 */
final class Notice {
    private Notice() {}

    static final int NONE = 0, NOTIFY = 1, EXACT = 2, BATTERY = 3, CRASH = 4, BACKUP = 5, BACKUP_STALLED = 6;

    static final long DAY = 24L * 3600 * 1000;
    /** «مش دلوقتي» on the backup line is an answer for a month, not for a screen. */
    static final String K_SNOOZE = "bkSnooze";

    /** What stands between a booked alert and his ear, or NONE. Worst first: silent, then late, then maybe late. */
    static int alarmProblem(boolean canNotify, boolean exact, boolean exempt) {
        return !canNotify ? NOTIFY : !exact ? EXACT : !exempt ? BATTERY : NONE;
    }

    /**
     * The same for this phone. A question the app has not put to him yet is not a problem yet: the first run asks each
     * one in its own dialog, and this line is for the answer that was no, or was taken back in the phone's settings.
     */
    static int alarmProblem(Context c, SharedPreferences sp) {
        try {
            if (DataLayer.leadsOf(sp).length == 0 && !sp.getBoolean("remind", false) && !NapAlarm.on(sp)) return NONE;
            boolean askedNotify = android.os.Build.VERSION.SDK_INT < 33 || sp.getBoolean("notifAsked", false);
            return alarmProblem(!askedNotify || Reminder.canNotify(c),
                    !sp.getBoolean("exactAsked", false) || Awake.exactOk(c),
                    !sp.getBoolean("battAsked", false) || Awake.exempt(c));
        } catch (Throwable t) { return NONE; }
    }

    /**
     * Whether the weekly copy is worth a line. Offered once there is a roster to lose and the app is past its first
     * days, and not to a man who took a copy by hand this month. Where the weekly copy is on and three weeks have
     * passed without one, the folder has gone away and nothing else on the screen would tell him.
     */
    static int backup(long now, long installed, int shifts, boolean weekly, long last, long snoozedUntil) {
        if (now < snoozedUntil) return NONE;
        if (weekly) return last > 0 && now - last > 21 * DAY ? BACKUP_STALLED : NONE;
        if (last > 0 && now - last < 30 * DAY) return NONE;
        return installed > 0 && now - installed >= 3 * DAY && shifts >= 8 ? BACKUP : NONE;
    }

    static int of(MainActivity a, int shifts) {
        int p = alarmProblem(a, a.sp);
        if (p != NONE) return p;
        if (CrashLog.unseen(a, a.sp)) return CRASH;
        long installed = 0;
        try { installed = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).firstInstallTime; } catch (Throwable ignored) {}
        boolean weekly = a.sp.getBoolean("autoBackup", false) && a.sp.getString("backupTree", "").length() > 0;
        return backup(System.currentTimeMillis(), installed, shifts, weekly, a.lastBackupAt(), a.sp.getLong(K_SNOOZE, 0L));
    }

    static int text(int kind) {
        switch (kind) {
            case NOTIFY: return R.string.nt_notify;
            case EXACT: return R.string.nt_exact;
            case BATTERY: return R.string.nt_battery;
            case CRASH: return R.string.nt_crash;
            case BACKUP: return R.string.nt_backup;
            default: return R.string.nt_backup_stalled;
        }
    }

    static int action(int kind) {
        return kind == CRASH ? R.string.nt_do_send : kind >= BACKUP ? R.string.nt_do_folder : R.string.nt_do_fix;
    }

    /** An alarm that will not ring stays until it is mended; the other two can be put away. */
    static boolean canDismiss(int kind) { return kind >= CRASH; }

    static void act(MainActivity a, int kind) {
        switch (kind) {
            case NOTIFY: a.fixNotifications(); return;
            case EXACT:
                if (!Awake.askExact(a))
                    android.widget.Toast.makeText(a, Loc.s(R.string.exact_no_page), android.widget.Toast.LENGTH_LONG).show();
                return;
            case BATTERY: Awake.ask(a); return;
            case CRASH: CrashLog.markSeen(a, a.sp); Report.send(a); a.render(); return;
            default: a.pickBackupFolder();
        }
    }

    static void dismiss(MainActivity a, int kind) {
        if (kind == CRASH) CrashLog.markSeen(a, a.sp);
        else a.sp.edit().putLong(K_SNOOZE, System.currentTimeMillis() + 30 * DAY).apply();
        a.render();
    }
}
