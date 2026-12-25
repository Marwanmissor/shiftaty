package com.marwan.shifts;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.PowerManager;

/**
 * The network coming back is the trigger for a check that could not run without it.
 *
 * It exists so the update check does not wait for its next scheduled slot when the phone had no connection at the
 * moment it was due: he opens the app on a phone with no signal, the check skips quietly, and the moment there is a
 * connection again the check runs. It never announces anything of its own; whatever the check finds is what he sees,
 * exactly as with a scheduled check.
 */
public class NetBack extends BroadcastReceiver {

    @Override public void onReceive(final Context ctx, Intent in) {
        if (in == null || !android.net.ConnectivityManager.CONNECTIVITY_ACTION.equals(in.getAction())) return;
        final Context app = ctx.getApplicationContext();
        // the work is a network call, so it goes off the broadcast thread with the broadcast held open and the phone
        // awake until it is done: a receiver that returns while its thread still works loses both
        final PendingResult pr = goAsync();
        final PowerManager.WakeLock wl = Reminder.wake(app, Reminder.WAKE_MS);
        new Thread(() -> {
            try {
                SharedPreferences sp = Sync.sp(app);
                Sync.catchUp(app, sp);
            } catch (Throwable ignored) {
            } finally {
                if (wl != null) try { wl.release(); } catch (Throwable ignored) {}
                try { pr.finish(); } catch (Throwable ignored) {}
            }
        }, "net-back").start();
    }
}
