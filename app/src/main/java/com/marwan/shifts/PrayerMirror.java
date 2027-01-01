package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

/**
 * The prayer settings and the prayer times, kept a second time in device-protected storage.
 *
 * Why: the app's own preferences live in credential-encrypted storage, which Android will not open until he has
 * unlocked the phone once after a restart. A phone that reboots overnight therefore reaches Fajr with every alarm
 * cancelled and nothing able to re-book them, because the receiver that would do it cannot read the times it needs.
 * The device-protected copy is readable before the first unlock, so the receiver can book the coming prayers and a
 * prayer alarm can still ring while the phone is locked.
 *
 * Only the prayer slice is mirrored: the roster, the records and the rest of the app are not needed to ring a
 * prayer, and copying them into the weaker store would be a change with no purpose behind it.
 */
final class PrayerMirror {
    private PrayerMirror() {}

    static final String NAME = "shifts_prayer";

    /** The device-protected preferences, or null on a platform without them (before Android 7). */
    static SharedPreferences dp(Context ctx) { return dp(ctx, NAME); }

    static SharedPreferences dp(Context ctx, String name) {
        if (Build.VERSION.SDK_INT < 24) return null;
        try {
            Context d = ctx.createDeviceProtectedStorageContext();
            if (d == null) return null;
            return d.getSharedPreferences(name, Context.MODE_PRIVATE);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Copies the prayer slice out of the app's own preferences. Committed, not applied: the copy exists for a restart
     * that may come before anything else runs, so it has to be on disk by the time this returns.
     */
    static void save(Context ctx, SharedPreferences sp) {
        SharedPreferences d = dp(ctx);
        if (d == null || sp == null) return;
        try {
            SharedPreferences.Editor e = d.edit();
            e.putBoolean("prayOn", sp.getBoolean("prayOn", true));
            for (int i = 0; i < Prayer.KEY.length; i++) {
                e.putBoolean("prayOn" + i, sp.getBoolean("prayOn" + i, true));
                e.putBoolean("prayPre" + i, sp.getBoolean("prayPre" + i, false));
            }
            e.putString(PrayerCache.K_CACHE, sp.getString(PrayerCache.K_CACHE, ""));
            e.putString(PrayerCache.K_MONTH, sp.getString(PrayerCache.K_MONTH, ""));
            e.putString(PrayerCache.K_UPDATED, sp.getString(PrayerCache.K_UPDATED, ""));
            e.putString(PrayerCache.K_CITY, sp.getString(PrayerCache.K_CITY, ""));
            // the codes this copy booked last time, so its own next pass clears its own old alarms
            e.putString(Reminder.PRAY_CODES, sp.getString(Reminder.PRAY_CODES, ""));
            e.commit();
        } catch (Throwable ignored) {}
    }

    /** True when the phone has not been unlocked since it started, so only the device-protected copy can be read. */
    static boolean locked(Context ctx) {
        if (Build.VERSION.SDK_INT < 24) return false;
        try {
            android.os.UserManager um = (android.os.UserManager) ctx.getSystemService(Context.USER_SERVICE);
            return um != null && !um.isUserUnlocked();
        } catch (Throwable ignored) {
            // cannot tell: treat it as unlocked, because the credential-protected path is the full one
            return false;
        }
    }
}
