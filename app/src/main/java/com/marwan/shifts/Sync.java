package com.marwan.shifts;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import java.io.File;
import java.util.Calendar;
import java.util.LinkedHashMap;

/**
 * The twice a day trip to the network: the release check and the prayer month, in that order, on a background
 * thread. Both are skipped when there is no connection, and neither runs more often than the schedule says.
 */
final class Sync {
    private Sync() {}

    static final String A_AT = "updAt", A_TAG = "updTag", A_NAME = "updName", A_BODY = "updBod",
            A_APK = "updApk", A_PAGE = "updPage", A_SIZE = "updSize", A_FOUND = "updFound",
            A_ERR = "updErr", A_NOTIFIED = "updNotified", A_FILE = "updFile";
    /**
     * A_SKIP says a check was due and could not run because there was no network: the catch-up below is what makes
     * the check happen the moment the phone has a connection again instead of waiting for the next scheduled slot.
     * A_TRY is when that catch-up last ran, so a phone flapping between networks cannot turn it into a loop.
     */
    // the key names must not collide with the dialog's own: "updSkip" is UpdateDialog's put-off release, a string,
    // and writing a boolean under it made every later read of it throw a ClassCastException
    static final String A_SKIP = "updSkipped", A_TRY = "updTry";
    /** The build that made the last check, so a different build can tell that the answer is about another version. */
    static final String A_VER = "updVer";
    /** A catch-up runs at most this often, however many times the network comes and goes. */
    static final long CATCHUP_GAP_MS = 15 * 60 * 1000L;
    /** A successful check younger than this needs no catch-up: the answer is already there and nothing has changed. */
    static final long CATCHUP_RECENT_MS = 60 * 60 * 1000L;
    /** The hours the check runs at, local time, morning and evening. */
    static final int[] HOURS = {8, 20};
    static final String CH_PRAYER = "prayer", CH_UPDATE = "update";
    /** Test switch: no test may reach the network, so the whole trip is skipped while this is on. */
    static volatile boolean OFF;
    /** One trip at a time: the two scheduled alarms and opening the app can all land together. */
    private static final java.util.concurrent.atomic.AtomicBoolean RUNNING = new java.util.concurrent.atomic.AtomicBoolean(false);
    /**
     * Every opening asks (his rule, 2 January). The ten minutes are only for a phone that goes in and out of the app:
     * GitHub answers sixty calls an hour for one address, and a whole ward can sit behind one Wi-Fi.
     */
    static final long MAX_AGE = 10 * 60 * 1000L;

    /** True when something is worth a trip: a month of times we do not hold, or the check has not run for hours. */
    static boolean due(Context c) {
        if (OFF) return false;
        SharedPreferences sp = sp(c);
        if (!PrayerCache.covers(sp, thisMonth())) return true;
        return stale(sp.getLong(A_AT, 0), System.currentTimeMillis());
    }

    /** A last check dated ahead of now is a clock that was set back, and counts as no check at all. */
    static boolean stale(long last, long now) { return last > now || now - last > MAX_AGE; }

    static SharedPreferences sp(Context c) { return c.getSharedPreferences("shifts", Context.MODE_PRIVATE); }

    static String monthKey(Calendar c) {
        int m = c.get(Calendar.MONTH) + 1;
        return c.get(Calendar.YEAR) + "-" + (m < 10 ? "0" + m : String.valueOf(m));
    }

    static String thisMonth() { return monthKey(Calendar.getInstance()); }

    static String nextMonth() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.MONTH, 1);
        return monthKey(c);
    }

    /**
     * Both calls, on the caller's background thread. Safe to call when offline, and a second caller while one trip
     * is running returns at once instead of making the same three calls again.
     */
    static void run(final Context c) {
        // nothing here may run on the thread that draws: a network call on it is a frozen screen. A caller on that
        // thread hands the trip to the worker instead of doing it there.
        if (onMain()) { DataLayer.WORK.execute(() -> run(c)); return; }
        if (!RUNNING.compareAndSet(false, true)) return;
        try {
            SharedPreferences sp = sp(c);
            if (OFF) return;   // the tests' own switch: no test may reach the network
            if (!Net.online(c)) {
                // no connection is not a check that happened, and it is not an error either: A_AT stays where it was
                // so the next opening retries, and the debt is recorded so the check runs when the network returns.
                // Only a build that asks owes a check: the fresh edition's release is another app, so it books
                // nothing - but the prayer months below are not that build's to skip, and an earlier version of this
                // guard returned before them and left a fresh copy without prayer times at all.
                if (Update.selfUpdates()) {
                    sp.edit().putBoolean(A_SKIP, true).apply();
                    NetJob.schedule(c);   // and the one job that will pay the debt when the network comes back
                }
                return;
            }
            // the prayer months come first: the update check can start downloading a release on Wi-Fi, and the
            // months that carry tomorrow's alerts must not wait behind a download he did not ask for
            fetch(c, sp, thisMonth());
            fetch(c, sp, nextMonth());
            check0(c, sp, true);
        } finally { RUNNING.set(false); }
    }

    /**
     * The release check on its own. It takes the same guard as run(): a direct check from a screen could otherwise
     * make the same call while a full trip was already in flight.
     */
    static boolean check(final Context c, final SharedPreferences sp, final boolean notify) {
        // the same rule as run(): the answer lands in the prefs the screen reads, so a caller on the screen's
        // thread gets "nothing yet" and the check happens on the worker
        if (onMain()) { DataLayer.WORK.execute(() -> check(c, sp, notify)); return false; }
        if (!RUNNING.compareAndSet(false, true)) return false;
        try { return check0(c, sp, notify); } finally { RUNNING.set(false); }
    }

    /** The release check. Returns true when the newest release is newer than the one running. */
    private static boolean check0(Context c, SharedPreferences sp, boolean notify) {
        if (OFF) return false;   // the test switch: no test may reach the network
        // a build with its own package id never asks: the release is another app, and the install guard would
        // refuse its file after the card had promised an update
        if (!Update.selfUpdates()) return false;
        // offline is a quiet skip, not an error state: nothing was asked and nothing failed, and the catch-up owes
        // the check once the phone has a connection again
        if (!Net.online(c)) {
            sp.edit().putBoolean(A_SKIP, true).apply();
            NetJob.schedule(c);      // a debt is owed: book the one job that will pay it when the network is back
            return false;
        }
        Update.Info i = Update.parse(Net.get(Update.api()));
        if (i == null) {
            // nothing came back, so nothing was checked: writing A_AT here made the app wait four hours after a
            // failed call before it tried again. A call that was made and failed is a real error, and it also leaves
            // the debt so a network that comes back gets one more try
            sp.edit().putBoolean(A_ERR, true).putBoolean(A_SKIP, true).apply();
            NetJob.schedule(c);      // a call that failed leaves the debt, and the job that pays it
            return false;
        }
        // a release whose tag is ahead but that carries no APK is not an update he can take: announcing it would
        // promise a file and then have nothing to hand the installer
        boolean found = Update.isNewer(i, BuildConfig.VERSION_NAME) && i.apkUrl.length() > 0;
        sp.edit().putString(A_VER, BuildConfig.VERSION_NAME)
          .putLong(A_AT, System.currentTimeMillis()).putBoolean(A_ERR, false).putBoolean(A_SKIP, false)
          .putBoolean(A_FOUND, found)
          .putString(A_TAG, i.tag).putString(A_NAME, i.name).putString(A_BODY, i.summary())
          .putString(A_APK, i.apkUrl).putString(A_PAGE, i.pageUrl).putLong(A_SIZE, i.size).apply();
        // the call came back, so whatever was owed is paid: nothing is left for the catch-up job to wake up for. If
        // this check is the job itself, NetJob.cancel does nothing and jobFinished ends it.
        NetJob.cancel(c);
        // the tag is remembered only when the notification was really shown: a refused permission must not cost him
        // the notice for this release forever
        if (found && notify && !i.tag.equals(sp.getString(A_NOTIFIED, ""))) {
            if (notifyUpdate(c, i)) sp.edit().putString(A_NOTIFIED, i.tag).apply();
        }
        // and on Wi-Fi it fetches the file itself, so the notification can say the build is ready rather than
        // "there is a new version somewhere"
        if (found && notify) try { autoFetch(c); } catch (Throwable ignored) {}
        return found;
    }

    /**
     * True when a different build is running from the one that made the last check. The answer that check left is
     * about another version, so it is dropped: the card used to go on offering the build he had just installed until
     * the next scheduled check, which the four-hour rule could put hours away.
     */
    static boolean runningVersionChanged(SharedPreferences sp) {
        String seen = sp.getString(A_VER, "");
        if (seen.equals(BuildConfig.VERSION_NAME)) return false;
        sp.edit().putString(A_VER, BuildConfig.VERSION_NAME)
          .putBoolean(A_FOUND, false).putString(A_TAG, "").putString(A_BODY, "")
          .putString(A_APK, "").putString(A_PAGE, "").putLong(A_SIZE, 0)
          .remove(A_READY).remove(A_READY_TAG).apply();
        return true;
    }

    /**
     * The catch-up: a check that could not run for lack of network goes as soon as there is one. One run per
     * connection gain at most, nothing at all when the last answer is recent and was successful, and nothing while
     * the phone is still offline, so a phone flapping between networks cannot become a poll.
     */
    static boolean catchUp(Context c, SharedPreferences sp) {
        return catchUp(c, sp, System.currentTimeMillis(), Net.online(c));
    }

    /** The same, with the clock and the connection passed in, so the rule can be tested without either. */
    static boolean catchUp(Context c, SharedPreferences sp, long now, boolean online) {
        if (!catchUpDue(sp, now, online)) return false;
        // the debt is cleared before the check runs: a network that flaps must not buy a second attempt
        sp.edit().putBoolean(A_SKIP, false).putLong(A_TRY, now).apply();
        // the job is NOT cancelled here: this runs inside NetJob.onStartJob, and asking the system to cancel the job
        // that is running it takes the wakelock back before the check has done anything. jobFinished ends it, and the
        // pending job is taken away by whichever check pays the debt outside it (Sync.check0 -> NetJob.cancel).
        check(c, sp, true);
        return true;
    }

    /**
     * The decision on its own, so it can be read and tested without a network: is a catch-up owed and worth running
     * now? A debt is what the last check left behind when it could not run.
     */
    static boolean catchUpDue(SharedPreferences sp, long now, boolean online) {
        if (!Update.selfUpdates()) return false;
        if (!sp.getBoolean(A_SKIP, false)) return false;       // nothing was owed
        if (!online) return false;                             // still offline: stay quiet and keep the debt
        long lastOk = sp.getLong(A_AT, 0L);
        if (lastOk > 0 && now - lastOk < CATCHUP_RECENT_MS) {
            // a recent successful check already answered the question; the debt is stale, not worth a call
            sp.edit().putBoolean(A_SKIP, false).apply();
            return false;
        }
        return now - sp.getLong(A_TRY, 0L) >= CATCHUP_GAP_MS;
    }

    // ---------- the quiet download ----------
    /** The notification that says a checked build is on the phone, and the preferences that remember it. */
    static final int READY_ID = 9102;
    static final String A_READY = "updReady", A_READY_TAG = "updReadyTag";

    /** True when the phone is on Wi-Fi: the automatic download never spends his mobile data. */
    static boolean onWifi(Context c) {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager)
                    c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            android.net.NetworkInfo ni = cm.getActiveNetworkInfo();
            return ni != null && ni.isConnected() && ni.getType() == android.net.ConnectivityManager.TYPE_WIFI;
        } catch (Throwable t) { return false; }
    }

    /**
     * Whether the scheduled check should fetch the file it found on its own: only on Wi-Fi, only when there is a
     * release to fetch, and never twice for the same tag.
     */
    static boolean autoFetchAllowed(Context c, SharedPreferences sp) {
        if (!Update.selfUpdates()) return false;
        String tag = sp.getString(A_TAG, "");
        if (tag.length() == 0) return false;
        if (tag.equals(sp.getString(A_READY_TAG, "")) && readyFile(c).isFile()) return false;
        return onWifi(c);
    }

    /**
     * Deletes the downloaded update once it is spent, and never while it is the thing waiting to be installed.
     *
     * The file used to be deleted on every onCreate, on the reasoning that the build it carries is the one running by
     * then. A cold start from the ready notification is also an onCreate, so that delete took away the very file the
     * notification was about, before onResume could hand it to the installer: the install was cancelled silently
     * (Gemini on 54dffa4, 25 December). It goes now only when the phone was updated after the file arrived (the
     * build it carries is running, so it is spent), or when it is a day old and nothing is waiting on it.
     */
    static void dropSpentUpdate(Context c, boolean installPending) {
        try {
            long updated = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).lastUpdateTime;
            dropSpentUpdate(c, installPending, updated);
        } catch (Throwable ignored) {}
    }

    /**
     * The same decision with the install time handed in.
     *
     * Robolectric reports no lastUpdateTime at all (it is zero), so the case this rule exists for - a file the phone
     * has already installed - could not be run and sat behind an assume that skipped it. The rule is the same code;
     * only the clock comes from the caller.
     */
    static void dropSpentUpdate(Context c, boolean installPending, long updated) {
        try {
            File f = readyFile(c);
            if (!f.isFile()) return;
            SharedPreferences sp = sp(c);
            boolean waiting = sp.getString(A_READY_TAG, "").length() > 0;
            boolean spent = f.lastModified() < updated;
            boolean stale = !waiting && System.currentTimeMillis() - f.lastModified() > 86400000L;
            if (installPending || !(spent || stale)) return;
            if (f.delete()) { sp.edit().remove(A_READY).remove(A_READY_TAG).apply(); clearReady(c); }
        } catch (Throwable ignored) {}
    }

    /**
     * True when the card can offer the install itself: the file is on the phone, it is the file for the release on
     * offer, and it is not the build already running. One rule for the card and for the ready notification, so the
     * two cannot disagree about whether there is something to install.
     */
    static boolean readyHere(Context c) {
        long updated = 0;
        try { updated = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).lastUpdateTime; }
        catch (Throwable ignored) {}
        return readyHere(c, updated);
    }

    /** The same question with the install time handed in, because Robolectric reports no lastUpdateTime at all. */
    static boolean readyHere(Context c, long updated) {
        try {
            File f = readyFile(c);
            if (!f.isFile() || f.length() == 0) return false;
            SharedPreferences sp = sp(c);
            String tag = sp.getString(A_TAG, "");
            if (tag.length() == 0 || !tag.equals(sp.getString(A_READY_TAG, ""))) return false;
            return f.lastModified() >= updated;
        } catch (Throwable t) { return false; }
    }

    /** The three states an update can be in, and the only three: none, offered, and downloaded and ready. */
    static final int UPD_NONE = 0, UPD_AVAILABLE = 1, UPD_READY = 2;

    /** The build actually running, read from the package manager at the moment it is asked: the one value that cannot be stale. */
    static String runningName(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (Throwable t) { return BuildConfig.VERSION_NAME; }
    }

    static long runningUpdated(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).lastUpdateTime; }
        catch (Throwable t) { return 0; }
    }

    /**
     * The state of the update, decided from the release on offer, the build running right now, and the file on disk -
     * never from a stored flag, and never from a version read at launch.
     *
     * The sheet and the settings card used to answer this separately: the card asked the file, the sheet asked only
     * whether a newer release had been found, so after he had already downloaded it the sheet asked him to download
     * it again (his report, 26 December). One rule, asked by both.
     */
    static int state(Context c) { return state(c, sp(c), runningName(c), runningUpdated(c)); }

    static int state(Context c, SharedPreferences sp, String running, long updated) {
        String tag = sp.getString(A_TAG, "");
        if (tag.length() == 0 || !Version.newer(tag, running)) return UPD_NONE;
        return readyHere(c, updated) ? UPD_READY : UPD_AVAILABLE;
    }

    /**
     * Where the checked file lives, the same place the tapped download puts it: the app's own folder, not the cache.
     * A cache the system can empty at any moment is not a file that is still there when he comes back to install it.
     */
    static File readyFile(Context c) {
        return new File(Store.update(c), "shiftaty-update.apk");
    }

    /**
     * Fetches the release the check found, without a tap, and leaves a notification that opens the installer. Every
     * failure deletes the partial file and takes any ready notification away, so nothing on the phone offers to
     * install a file that is not there.
     *
     * It runs on the caller's thread and starts none of its own: it used to spawn a thread and return, so the
     * broadcast that asked for it finished, released its wakelock and let the process be frozen while the download
     * was still running (Gemini on 54dffa4). Every caller is already off the main thread - the sync receiver's own
     * thread with a wakelock held, and the app's worker on open.
     */
    static void autoFetch(final Context c) {
        final Context app = c.getApplicationContext();
        final SharedPreferences sp = sp(app);
        if (!autoFetchAllowed(app, sp)) return;
        // the same lock the tapped download takes. Without it an automatic fetch and a tap could write the same file,
        // and each deletes it before writing: one of them ended up with the other's half file (Gemini on 54dffa4)
        if (!INSTALLING.compareAndSet(false, true)) return;
        try {
            final String tag = sp.getString(A_TAG, "");
            final String url = sp.getString(A_APK, "");
            boolean ok = false;
            try {
                if (url.length() > 0 && updateUrlAllowed(url)) {
                    File out = readyFile(app);
                    try { if (out.exists()) out.delete(); } catch (Throwable ignored) {}
                    long n = Net.download(url, out, null, Sync::updateUrlAllowed);
                    if (n > 0 && out.isFile() && out.length() > 0) {
                        android.content.pm.PackageInfo pi = app.getPackageManager()
                                .getPackageArchiveInfo(out.getAbsolutePath(), signerFlags());
                        ok = refusal(app, pi) == null;
                    }
                    if (!ok) try { out.delete(); } catch (Throwable ignored) {}
                }
            } catch (Throwable ignored) {}
            if (ok) {
                sp.edit().putString(A_READY, readyFile(app).getAbsolutePath())
                  .putString(A_READY_TAG, tag).apply();
                notifyReady(app, tag);
            } else {
                sp.edit().remove(A_READY).remove(A_READY_TAG).apply();
                clearReady(app);
            }
        } finally { INSTALLING.set(false); }
    }

    /** A quiet note that the file is down and checked: tapping it goes straight to the installer. */
    static boolean notifyReady(Context c, String tag) {
        try {
            if (!Reminder.canNotify(c)) return false;
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            // one update, one notification: this one says the file is ready, so the earlier "there is a new version"
            // notice is taken away instead of standing beside it (Gemini on 54dffa4)
            try { nm.cancel(9101); } catch (Throwable ignored) {}
            Loc.attach(c);
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CH_UPDATE, Loc.s(R.string.ch_update), NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
            Intent in = new Intent(c, MainActivity.class).putExtra("install_ready", true);
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(c, READY_ID, in, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH_UPDATE) : new Notification.Builder(c);
            b.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(Loc.s(R.string.upd_ready_title))
             .setContentText(Loc.f(R.string.upd_ready_line, Version.plain(tag))).setAutoCancel(true).setContentIntent(pi);
            nm.notify(READY_ID, b.build());
            return true;
        } catch (Throwable t) { return false; }
    }

    /** Takes the ready notification away, so nothing on the phone points at a file that is gone. */
    static void clearReady(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(READY_ID);
        } catch (Throwable ignored) {}
    }

    /** One month of prayer times, only when it is not already stored. */
    static boolean fetch(Context c, SharedPreferences sp, String month) {
        if (month == null || month.length() < 7) return false;
        if (PrayerCache.covers(sp, month)) return true;
        LinkedHashMap<String, String[]> m = Prayer.parseMonth(Net.get(PrayerCache.url(month)));
        if (m.isEmpty()) return false;
        applyMonth(c, sp, month, m);
        return true;
    }

    /**
     * A month of times that arrived: stored, the alarms booked from it, and the widget redrawn.
     *
     * The widget's next-prayer line is a clock reading taken out of this cache, and it kept the old figure until its
     * own tick: on 25 December the widget said 14:45 for Asr while the Today screen said 14:43, same phone, same
     * cache. One function does everything a new month changes, so a caller cannot remember two of the three.
     */
    static void applyMonth(Context c, SharedPreferences sp, String month, LinkedHashMap<String, String[]> m) {
        PrayerCache.save(sp, month, m);
        try { Reminder.schedulePrayers(c); } catch (Throwable ignored) {}
        // the adhkar reminders hang off the prayer times the app knows, so a month arriving rebooks them too: they
        // stayed on the month before's clock until something else happened to reschedule them
        try { AzkarNotif.schedule(c, sp); } catch (Throwable ignored) {}
        try { ShiftWidget.refresh(c); } catch (Throwable ignored) {}
    }

    /** A quiet note that a new release is on GitHub. The settings button stays the explicit path. */
    static boolean notifyUpdate(Context c, Update.Info i) {
        try {
            if (!Reminder.canNotify(c)) return false;
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            // the tables first: a channel takes its name once, when it is created, and keeps it for the life of the
            // install. Creating it before the tables are loaded froze the name in the wrong language.
            Loc.attach(c);
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CH_UPDATE, Loc.s(R.string.ch_update), NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
            // the app, on the update card, ready to download: the browser's release page is not where he takes an
            // update from, and the ready note is the one that hands the file to the installer
            Intent in = new Intent(c, MainActivity.class).putExtra("upd_card", true);
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(c, 9101, in, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH_UPDATE) : new Notification.Builder(c);
            b.setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(Loc.s(R.string.upd_new_title))
             .setContentText(Loc.f(R.string.upd_new_line, Version.plain(i.tag))).setAutoCancel(true).setContentIntent(pi);
            nm.notify(9101, b.build());
            return true;
        } catch (Throwable t) { return false; }
    }

    /**
     * Fetches the APK of the release on file and hands it to Android's installer. Returns true when the installer
     * was opened; the caller falls back to the release page when it is not.
     */
    /** One download at a time: the tap is guarded on the screen, but a second caller would have run the same file
     *  twice over itself. */
    private static final java.util.concurrent.atomic.AtomicBoolean INSTALLING =
            new java.util.concurrent.atomic.AtomicBoolean(false);

    /** The file's progress, for the question that stays on screen while it comes down. */
    static volatile int UPD_PCT = -1;
    static volatile long UPD_DONE = 0, UPD_LEN = 0;
    /** Redraws that question; null when nothing is watching. */
    static volatile Runnable UPD_TICK;

    static void downloadAndInstall(final MainActivity a, final BoolCb done) {
        if (!INSTALLING.compareAndSet(false, true)) { finish(a, done, false); return; }
        // the download is a network call, so it runs on a thread of its own whichever thread the caller is on: a
        // tap on the update card used to be what held the screen while a few megabytes came down
        Thread t = new Thread(() -> {
            boolean opened = false;
            try { opened = downloadAndInstall0(a); }
            catch (Throwable ignored) {}
            finally { INSTALLING.set(false); }
            finish(a, done, opened);
        }, "update-download");
        try { t.start(); } catch (Throwable th) { INSTALLING.set(false); finish(a, done, false); }
    }

    /** The answer, on the thread that draws: the caller draws the card again from it. */
    private static void finish(final MainActivity a, final BoolCb done, final boolean ok) {
        if (done == null) return;
        try { a.runOnUiThread(() -> done.call(ok)); } catch (Throwable ignored) {}
    }

    /** True when the caller is the thread that draws the screen. */
    static boolean onMain() {
        try { return android.os.Looper.myLooper() == android.os.Looper.getMainLooper(); } catch (Throwable t) { return false; }
    }

    /** Set when the install-permission screen was opened for him: the caller must not cover it with the release page. */
    private static volatile boolean askedInstall;

    /** True once, right after a download that stopped to ask for the install permission. */
    static boolean takeAskedInstall() { boolean v = askedInstall; askedInstall = false; return v; }

    static boolean downloadAndInstall0(final MainActivity a) {   // package-private: the test runs the guard itself
        askedInstall = false;
        // the file for this release is already on the phone: it goes to the installer, and nothing is downloaded a
        // second time. Every caller comes through here, so the sheet's own button cannot start a fresh download over
        // a file that is already waiting (his report, 26 December)
        if (state(a) == UPD_READY) return installReady(a);
        final SharedPreferences sp = a.sp;
        final String url = sp.getString(A_APK, "");
        if (url.length() == 0) return false;
        // an update is fetched from GitHub's release assets over https and nowhere else: the address is stored in a
        // preference, and a preference that says "download this and install it" is worth nothing without a rule
        if (!updateUrlAllowed(url)) { sp.edit().putBoolean(A_ERR, true).apply(); return false; }
        // Android will not let this app hand a package to the installer until he allows installs from it, and the
        // installer sits there doing nothing when he has not: the switch is opened with a line that says why
        if (needsInstallPermission(Build.VERSION.SDK_INT, canInstall(a))) {
            say(a, com.marwan.shifts.R.string.upd_install_perm);
            askInstallPermission(a);
            askedInstall = true;
            return false;
        }
        final File out = readyFile(a);
        try { if (out.exists()) out.delete(); } catch (Throwable ignored) {}
        UPD_DONE = 0; UPD_LEN = 0; UPD_PCT = 0;
        long n = Net.download(url, out, (done, len) -> {
            UPD_DONE = done;
            UPD_LEN = len;
            UPD_PCT = len > 0 ? (int) Math.min(100, done * 100 / len) : -1;
            Runnable r = UPD_TICK;
            if (r != null) try { r.run(); } catch (Throwable ignored) {}
        }, Sync::updateUrlAllowed);
        UPD_PCT = n > 0 ? 100 : -1;
        if (n <= 0 || !out.isFile() || out.length() == 0) { try { out.delete(); } catch (Throwable ignored) {} return false; }
        // the file must be this app, signed the same, and newer than what is running: never install something else
        try {
            android.content.pm.PackageInfo pi = a.getPackageManager()
                    .getPackageArchiveInfo(out.getAbsolutePath(), signerFlags());
            String why = refusal(a, pi);
            if (why != null) {
                out.delete();
                if ("old".equals(why)) {
                    // the file is this app but not newer than the build running: say so instead of failing with no word
                    say(a, com.marwan.shifts.R.string.upd_latest);
                } else if ("signer".equals(why)) {
                    sp.edit().putBoolean(A_ERR, true).apply();
                    say(a, com.marwan.shifts.R.string.upd_signer_refused);
                }
                return false;
            }
        } catch (Throwable t) { return false; }
        // the file is recorded the same way the quiet fetch records it: he presses download, leaves the app, comes
        // back, and the card offers the install instead of a second download
        sp.edit().putString(A_FILE, out.getAbsolutePath())
          .putString(A_READY, out.getAbsolutePath())
          .putString(A_READY_TAG, sp.getString(A_TAG, "")).apply();
        return install(a, out);
    }

    /**
     * True for an https address on GitHub's own release infrastructure: github.com, the API, and the asset hosts
     * it redirects to. Anything else is refused, so the one path that downloads and installs a package cannot be
     * pointed somewhere else by a stored value.
     */
    static boolean updateUrlAllowed(String url) {
        try {
            java.net.URL u = new java.net.URL(url);
            if (!"https".equalsIgnoreCase(u.getProtocol())) return false;
            String h = u.getHost() == null ? "" : u.getHost().toLowerCase(java.util.Locale.US);
            return h.equals("github.com") || h.equals("api.github.com") || h.equals("codeload.github.com")
                    || h.endsWith(".githubusercontent.com");
        } catch (Throwable t) { return false; }
    }

    /** The flags that ask for the signing certificate: GET_SIGNING_CERTIFICATES replaced GET_SIGNATURES at 28. */
    static int signerFlags() {
        return Build.VERSION.SDK_INT >= 28
                ? android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
                : android.content.pm.PackageManager.GET_SIGNATURES;
    }

    /** The certificates a package carries, or null when it carries none this phone can read. */
    static byte[][] certs(android.content.pm.PackageInfo pi) {
        try {
            android.content.pm.Signature[] sig;
            if (Build.VERSION.SDK_INT >= 28) {
                if (pi.signingInfo == null) return null;
                sig = pi.signingInfo.hasMultipleSigners()
                        ? pi.signingInfo.getApkContentsSigners()
                        : pi.signingInfo.getSigningCertificateHistory();
            } else {
                sig = pi.signatures;
            }
            if (sig == null || sig.length == 0) return null;
            byte[][] out = new byte[sig.length][];
            for (int i = 0; i < sig.length; i++) out[i] = sig[i].toByteArray();
            return out;
        } catch (Throwable t) { return null; }
    }

    /**
     * True when the downloaded file carries the same signing certificate as the app that is running. A file signed
     * with another key installs as a different app or not at all, so it is never the update he is waiting for.
     */
    static boolean sameSigner(Context a, android.content.pm.PackageInfo archive) {
        try {
            android.content.pm.PackageManager pm = a.getPackageManager();
            return sameCerts(certs(pm.getPackageInfo(a.getPackageName(), signerFlags())), certs(archive));
        } catch (Throwable t) { return false; }
    }

    /**
     * Why a downloaded file is not an update this app may install, or null when it is one. The order is the guard:
     * the name of the app, then the version, then the key. Nothing reaches the installer until all three pass.
     */
    static String refusal(Context a, android.content.pm.PackageInfo archive) {
        if (archive == null || !a.getPackageName().equals(archive.packageName)) return "package";
        long code = Build.VERSION.SDK_INT >= 28 ? archive.getLongVersionCode() : archive.versionCode;
        if (code <= BuildConfig.VERSION_CODE) return "old";
        return sameSigner(a, archive) ? null : "signer";
    }

    /** True when every certificate the file carries is one the running app already carries. */
    static boolean sameCerts(byte[][] mine, byte[][] theirs) {
        if (mine == null || theirs == null || mine.length == 0 || theirs.length == 0) return false;
        java.util.Set<String> known = new java.util.HashSet<>();
        for (byte[] c : mine) known.add(fingerprint(c));
        for (byte[] c : theirs) if (!known.contains(fingerprint(c))) return false;
        return true;
    }

    static String fingerprint(byte[] cert) {
        try {
            java.security.MessageDigest d = java.security.MessageDigest.getInstance("SHA-256");
            byte[] h = d.digest(cert);
            StringBuilder b = new StringBuilder();
            for (byte x : h) b.append(String.format(java.util.Locale.US, "%02x", x));
            return b.toString();
        } catch (Throwable t) { return ""; }
    }

    /** A line to him from a background thread. */
    static void say(final MainActivity a, final int res) {
        try { a.runOnUiThread(() -> { try { android.widget.Toast.makeText(a, Loc.s(res), android.widget.Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {} }); }
        catch (Throwable ignored) {}
    }

    /**
     * The file that has been waiting goes through the same three checks again before it is handed over: days can pass
     * between the download and the press, and in that time the app may have moved past it. One that fails is dropped,
     * so the next press downloads a good one.
     */
    static boolean installReady(MainActivity a) {
        File f = readyFile(a);
        String why;
        try {
            android.content.pm.PackageInfo pi = a.getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(), signerFlags());
            why = pi == null ? null : refusal(a, pi);   // a file this phone cannot read is the installer's to refuse
        } catch (Throwable t) { why = null; }
        if (why == null) return install(a, f);
        f.delete();
        clearReady(a);
        a.sp.edit().remove(A_FILE).remove(A_READY).remove(A_READY_TAG).apply();
        say(a, "old".equals(why) ? com.marwan.shifts.R.string.upd_latest : com.marwan.shifts.R.string.upd_signer_refused);
        return false;
    }

    /** Opens the system installer for the downloaded file. */
    static boolean install(MainActivity a, File apk) {
        // Android will not hand a package to the installer until he allows installs from this app, and the installer
        // then sits there doing nothing. The download path asked; the path that installs a file already downloaded
        // did not, so the card's Install button was dead after the grant was taken back (the release review's gap).
        if (needsInstallPermission(Build.VERSION.SDK_INT, canInstall(a))) {
            say(a, com.marwan.shifts.R.string.upd_install_perm);
            askInstallPermission(a);
            // the false here means "the grant was asked for", not "the file is not ready": without this flag every
            // caller read it as the second and opened the browser over the settings screen the grant lives on
            askedInstall = true;
            return false;
        }
        try {
            Uri u = Uri.parse("content://" + a.getPackageName() + ".files/" + apk.getName());
            Intent in = new Intent(Intent.ACTION_VIEW);
            in.setDataAndType(u, "application/vnd.android.package-archive");
            in.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(in);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Whether this Android and this grant need the install-permission step before a package can be handed over. */
    static boolean needsInstallPermission(int sdk, boolean canRequest) { return sdk >= 26 && !canRequest; }

    /** Whether he has allowed this app to install packages. Old Androids have no such grant, so they answer yes. */
    static boolean canInstall(MainActivity a) {
        try {
            return Build.VERSION.SDK_INT < 26 || a.getPackageManager().canRequestPackageInstalls();
        } catch (Throwable t) { return false; }
    }

    /** Opens the one screen that carries the switch, with a line above it that says why. */
    static void askInstallPermission(MainActivity a) {
        try {
            Intent in = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + a.getPackageName()));
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(in);
        } catch (Throwable ignored) {}
    }

    /** The release page, for when the installer cannot be opened. */
    static void openPage(MainActivity a) {
        try {
            String page = a.sp.getString(A_PAGE, "");
            if (page.length() == 0) page = "https://github.com/" + BuildConfig.UPDATE_REPO + "/releases/latest";
            Intent in = new Intent(Intent.ACTION_VIEW, Uri.parse(page));
            a.startActivity(in);
        } catch (Throwable ignored) {}
    }
}
