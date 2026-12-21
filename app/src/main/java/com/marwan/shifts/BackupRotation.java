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
    static final String PREFIX = "shifts-backup-";

    /** True for a name this app writes: the prefix, a date, and one of the two extensions. */
    static boolean ours(String name) {
        if (name == null || !name.startsWith(PREFIX)) return false;
        if (!name.endsWith(".json") && !name.endsWith(".zip")) return false;
        String rest = name.substring(PREFIX.length(), name.length() - (name.endsWith(".json") ? 5 : 4));
        // yyyy-mm-dd: ten characters, digits and two dashes, so a stray file that merely starts with the prefix stays
        if (rest.length() != 10) return false;
        for (int i = 0; i < rest.length(); i++) {
            char ch = rest.charAt(i);
            if (i == 4 || i == 7) { if (ch != '-') return false; }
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
