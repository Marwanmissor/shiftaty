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
    /** The hours the check runs at, local time, morning and evening. */
    static final int[] HOURS = {8, 20};
    static final String CH_PRAYER = "prayer", CH_UPDATE = "update";
    /** Test switch: no test may reach the network, so the whole trip is skipped while this is on. */
    static volatile boolean OFF;
    /** One trip at a time: the two scheduled alarms and opening the app can all land together. */
    private static final java.util.concurrent.atomic.AtomicBoolean RUNNING = new java.util.concurrent.atomic.AtomicBoolean(false);
    /** How stale the release check may get before opening the app is reason enough to run it again. */
    static final long MAX_AGE = 4 * 3600 * 1000L;

    /** True when something is worth a trip: a month of times we do not hold, or the check has not run for hours. */
    static boolean due(Context c) {
        if (OFF) return false;
        SharedPreferences sp = sp(c);
        if (!PrayerCache.covers(sp, thisMonth())) return true;
        long last = sp.getLong(A_AT, 0);
        return System.currentTimeMillis() - last > MAX_AGE;
    }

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
            if (!Net.online(c)) {
                // no connection is not a check that happened: A_AT stays where it was, so the next opening retries
                sp.edit().putBoolean(A_ERR, true).apply();
                return;
            }
            check0(c, sp, true);
            fetch(c, sp, thisMonth());
            fetch(c, sp, nextMonth());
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
        // a build with its own package id never asks: the release is another app, and the install guard would
        // refuse its file after the card had promised an update
        if (!Update.selfUpdates()) return false;
        Update.Info i = Update.parse(Net.get(Update.api()));
        if (i == null) {
            // nothing came back, so nothing was checked: writing A_AT here made the app wait four hours after a
            // failed call before it tried again
            sp.edit().putBoolean(A_ERR, true).apply();
            return false;
        }
        // a release whose tag is ahead but that carries no APK is not an update he can take: announcing it would
        // promise a file and then have nothing to hand the installer
        boolean found = Update.isNewer(i, BuildConfig.VERSION_NAME) && i.apkUrl.length() > 0;
        sp.edit().putLong(A_AT, System.currentTimeMillis()).putBoolean(A_ERR, false).putBoolean(A_FOUND, found)
          .putString(A_TAG, i.tag).putString(A_NAME, i.name).putString(A_BODY, i.summary())
          .putString(A_APK, i.apkUrl).putString(A_PAGE, i.pageUrl).putLong(A_SIZE, i.size).apply();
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

    /** Where the checked file lives, the same place the tapped download puts it. */
    static File readyFile(Context c) {
        File dir = new File(c.getCacheDir(), "export");
        dir.mkdirs();
        return new File(dir, "shiftaty-update.apk");
    }

    /**
     * Fetches the release the check found, without a tap, and leaves a notification that opens the installer. It runs
     * off the main thread because it is a network call; every failure deletes the partial file and takes any ready
     * notification away, so nothing on the phone offers to install a file that is not there.
     */
    static void autoFetch(final Context c) {
        final Context app = c.getApplicationContext();
        final SharedPreferences sp = sp(app);
        if (!autoFetchAllowed(app, sp)) return;
        new Thread(() -> {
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
        }, "update-auto").start();
    }

    /** A quiet note that the file is down and checked: tapping it goes straight to the installer. */
    static boolean notifyReady(Context c, String tag) {
        try {
            if (!Reminder.canNotify(c)) return false;
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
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
        PrayerCache.save(sp, month, m);
        Reminder.schedulePrayers(c);
        return true;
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
            Intent in = new Intent(Intent.ACTION_VIEW, Uri.parse(i.pageUrl));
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

    private static boolean downloadAndInstall0(final MainActivity a) {
        askedInstall = false;
        final SharedPreferences sp = a.sp;
        final String url = sp.getString(A_APK, "");
        if (url.length() == 0) return false;
        // an update is fetched from GitHub's release assets over https and nowhere else: the address is stored in a
        // preference, and a preference that says "download this and install it" is worth nothing without a rule
        if (!updateUrlAllowed(url)) { sp.edit().putBoolean(A_ERR, true).apply(); return false; }
        // Android will not let this app hand a package to the installer until he allows installs from it, and the
        // installer sits there doing nothing when he has not: the switch is opened with a line that says why
        if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
            say(a, com.marwan.shifts.R.string.upd_install_perm);
            try {
                Intent in = new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + a.getPackageName()));
                in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(in);
            } catch (Throwable ignored) {}
            askedInstall = true;
            return false;
        }
        File dir = new File(a.getCacheDir(), "export");
        dir.mkdirs();
        final File out = new File(dir, "shiftaty-update.apk");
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
        sp.edit().putString(A_FILE, out.getAbsolutePath()).apply();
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

    /** Opens the system installer for the downloaded file. */
    static boolean install(MainActivity a, File apk) {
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
