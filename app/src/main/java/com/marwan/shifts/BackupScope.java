package com.marwan.shifts;

import org.json.JSONObject;

/**
 * What a backup file carries (his request, 22 Dec): every roster or one named roster, and the settings or only the
 * shifts. The scope is written into the file itself, so a restore knows what it is holding instead of guessing, and a
 * file that carries less than everything is marked as such so an older install refuses it rather than replacing the
 * phone with a part of itself.
 */
final class BackupScope {
    static final int FORMAT = 3;

    /** True when every roster is in the file. */
    final boolean allRosters;
    /** The roster this file carries when it carries one. */
    final int roster;
    /** False for a shifts-only file: his settings are then not in it and must not be replaced by it. */
    final boolean settings;

    BackupScope(boolean allRosters, int roster, boolean settings) {
        this.allRosters = allRosters;
        this.roster = Math.max(1, roster);
        this.settings = settings;
    }

    static BackupScope all() { return new BackupScope(true, 1, true); }

    /** True when this file carries less than the whole app: it needs the newer format and a merge on restore. */
    boolean partial() { return !allRosters || !settings; }

    /** True when a hospital whose first roster is this one belongs in the file. */
    boolean takes(int rosterOfHospital) { return allRosters || rosterOfHospital == roster; }

    JSONObject toJson() {
        try {
            return new JSONObject().put("all", allRosters).put("roster", roster).put("settings", settings);
        } catch (Exception e) { return new JSONObject(); }
    }

    /**
     * The scope a file says it carries, read from inside its data - where the reader already looks - or null when the
     * file says nothing, which is every file written before this format and every whole one.
     */
    static BackupScope fromFile(JSONObject data) {
        if (data == null) return null;
        JSONObject x = data.optJSONObject("_scope");
        if (x == null) return null;
        String v = x.optString("v", "");
        if (v.length() == 0) return null;
        try { return from(new JSONObject(v)); } catch (Throwable t) { return null; }
    }

    static BackupScope from(JSONObject o) {
        if (o == null) return all();
        return new BackupScope(o.optBoolean("all", true), o.optInt("roster", 1), o.optBoolean("settings", true));
    }

    /** The words the restore shows him before it writes anything. */
    String describe() {
        String what = allRosters ? Loc.s(R.string.scope_all_rosters)
                : Loc.f(R.string.scope_one_roster, MainActivity.ar(roster));
        return settings ? what : what + " - " + Loc.s(R.string.scope_shifts_only);
    }
}
