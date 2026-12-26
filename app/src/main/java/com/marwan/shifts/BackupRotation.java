package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Keeps the last three backups and no more.
 *
 * A weekly backup that only ever adds fills the folder he picked with copies of the same roster. The three newest
 * stay; anything older that this app wrote under its own name goes. Nothing else in the folder is touched: a file
 * whose name is not a backup of ours is never a candidate, whatever it looks like.
 */
final class BackupRotation {
    private BackupRotation() {}

    static final int KEEP = 3;
    /** What the folder he picked through the system picker holds: a date, no time. */
    static final String PREFIX = "shifts-backup-";
    /** What the app's own folder holds: the date and the minute, so two copies on one day are two names. */
    static final String PREFIX_OWN = "shiftaty-backup-";

    /** True for a name this app writes: one of the two prefixes, its date, and one of the two extensions. */
    static boolean ours(String name) {
        if (name == null) return false;
        if (!name.endsWith(".json") && !name.endsWith(".zip")) return false;
        String rest = name.substring(0, name.length() - (name.endsWith(".json") ? 5 : 4));
        if (rest.startsWith(PREFIX)) return stamped(rest.substring(PREFIX.length()), false);
        if (rest.startsWith(PREFIX_OWN)) return stamped(rest.substring(PREFIX_OWN.length()), true);
        return false;
    }

    /** yyyy-mm-dd, and yyyy-mm-dd-HHmmss in the app's own folder: digits and dashes in the two places they go. */
    private static boolean stamped(String rest, boolean withTime) {
        if (rest.length() != (withTime ? 17 : 10)) return false;
        for (int i = 0; i < rest.length(); i++) {
            char ch = rest.charAt(i);
            if (i == 4 || i == 7 || (withTime && i == 10)) { if (ch != '-') return false; }
            else if (ch < '0' || ch > '9') return false;
        }
        return true;
    }

    /**
     * The backups to delete: everything of ours except the newest {@code keep}. The names carry the date, so the
     * newest sort last; a name that is not ours is never returned.
     */
    static List<String> stale(List<String> names, int keep) {
        List<String> mine = new ArrayList<String>();
        if (names != null) for (String n : names) if (ours(n)) mine.add(n);
        Collections.sort(mine);
        List<String> out = new ArrayList<String>();
        int excess = mine.size() - Math.max(1, keep);
        for (int i = 0; i < excess; i++) out.add(mine.get(i));
        return out;
    }
}
