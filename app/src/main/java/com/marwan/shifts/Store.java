package com.marwan.shifts;

import android.content.Context;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * The app's own folder on the phone: Android/data/&lt;package&gt;/files, the one a file manager can open, with one
 * folder inside per kind of file.
 *
 * Not the cache. The system may empty the cache whenever it wants the space, and the two things that must still be
 * there tomorrow are the update he downloaded and the backup he took: he presses download, leaves the app, comes back,
 * and the card has to offer the install, not a second download. Losing them on an uninstall is fine - the weekly copy
 * in Drive is the one that survives that.
 */
final class Store {
    private Store() {}

    static final String BACKUP = "backup", UPDATE = "updates", QURAN = "mushaf";

    /** The root, the phone's own external folder for this app when it has one, the internal one when it does not. */
    static File root(Context c) {
        File dir = null;
        try { dir = c.getExternalFilesDir(null); } catch (Throwable ignored) {}
        if (dir == null) dir = c.getFilesDir();
        return dir;
    }

    /** One folder under the root, made if it is not there yet. */
    static File dir(Context c, String name) {
        File d = new File(root(c), name);
        try { d.mkdirs(); } catch (Throwable ignored) {}
        return d;
    }

    static File backup(Context c) { return dir(c, BACKUP); }
    static File update(Context c) { return dir(c, UPDATE); }
    static File quran(Context c) { return dir(c, QURAN); }

    /**
     * Moves a file the previous build left in the cache into the folder that survives one. A phone that downloaded
     * the update on the build before this one keeps it, and the install it was for still works.
     */
    static void migrate(File from, File to) {
        try {
            if (from == null || to == null || !from.isFile() || to.isFile()) return;
            File parent = to.getParentFile();
            if (parent != null) parent.mkdirs();
            // the cache and the app's own folder can be on two different volumes, where a rename cannot cross
            if (!from.renameTo(to)) {
                if (!copy(from, to)) { to.delete(); return; }
                if (to.length() == from.length()) from.delete(); else to.delete();
            }
        } catch (Throwable ignored) {}
    }

    private static boolean copy(File from, File to) {
        try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(to)) {
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
            out.flush();
            return true;
        } catch (Throwable t) { return false; }
    }
}
