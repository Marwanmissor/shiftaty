package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * The last crash, kept in one small file on this phone and sent nowhere. It holds the version, the time and the lines
 * of code the app was in. The exception's own message is left out on purpose: a message can quote the value that broke
 * it, and that value can be a hospital's name or a note of his.
 */
final class CrashLog {
    private CrashLog() {}

    private static final String FILE = "last_crash.txt", K_SEEN = "crashSeen";
    private static final int FRAMES = 25, CAUSES = 4;
    private static boolean installed;

    /** Called by every entry point, because a reminder can crash in a process no screen has opened. */
    static synchronized void install(Context c) {
        if (installed) return;
        installed = true;
        final Context app = c.getApplicationContext() == null ? c : c.getApplicationContext();
        final Thread.UncaughtExceptionHandler before = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, t) -> {
            try { write(app, t, System.currentTimeMillis()); } catch (Throwable ignored) {}
            // the phone's own handler still runs: the app closes the way it always did
            if (before != null) before.uncaughtException(thread, t);
        });
    }

    static String describe(Throwable t) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; t != null && i < CAUSES; i++, t = t.getCause()) {
            b.append(i == 0 ? "" : "caused by ").append(t.getClass().getName()).append('\n');
            StackTraceElement[] st = t.getStackTrace();
            for (int k = 0; k < st.length && k < FRAMES; k++) b.append("  ").append(st[k]).append('\n');
        }
        return b.toString();
    }

    static void write(Context c, Throwable t, long at) throws Exception {
        String s = BuildConfig.VERSION_NAME + " " + BuildConfig.GIT_HASH + "\n"
                + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(new java.util.Date(at))
                + "\n" + describe(t);
        try (FileOutputStream o = new FileOutputStream(file(c))) { o.write(s.getBytes("UTF-8")); }
    }

    private static File file(Context c) { return new File(c.getFilesDir(), FILE); }

    /** The last crash as text, or null when there has been none. */
    static String last(Context c) {
        try {
            File f = file(c);
            if (!f.isFile()) return null;
            byte[] b = new byte[(int) Math.min(f.length(), 16384)];
            int n = 0;
            try (FileInputStream in = new FileInputStream(f)) {
                for (int r; n < b.length && (r = in.read(b, n, b.length - n)) > 0; ) n += r;
            }
            return n == 0 ? null : new String(b, 0, n, "UTF-8");
        } catch (Throwable t) { return null; }
    }

    static boolean unseen(Context c, SharedPreferences sp) {
        try { File f = file(c); return f.isFile() && f.lastModified() != sp.getLong(K_SEEN, 0L); }
        catch (Throwable t) { return false; }
    }

    static void markSeen(Context c, SharedPreferences sp) {
        sp.edit().putLong(K_SEEN, file(c).lastModified()).apply();
    }
}
