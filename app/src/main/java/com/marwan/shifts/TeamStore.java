package com.marwan.shifts;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Team roster store. It lives in its own database ("team.db") and never touches the personal roster.
 * Each cell is one code for one staff member on one day; a day may hold several codes.
 * Dates are "yyyy-MM-dd" strings.
 */
public class TeamStore extends SQLiteOpenHelper {

    public static final String DB_NAME = "team.db";
    public static final List<String> CODES = Arrays.asList("D", "N", "X", "A", "B", "OFF", "LV");

    public static final class Team {
        public final long id;
        public final String name;

        public Team(long id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    public static final class Staff {
        public final long id;
        public final long team;
        public final String name;
        public final String role;
        public final int maxShifts;
        public final boolean active;
        public final int ord;

        public Staff(long id, long team, String name, String role, int maxShifts, boolean active, int ord) {
            this.id = id;
            this.team = team;
            this.name = name;
            this.role = role;
            this.maxShifts = maxShifts;
            this.active = active;
            this.ord = ord;
        }
    }

    public static final class Change {
        public final long staff;
        public final String date;
        public final String code;
        public final boolean add;

        public Change(long staff, String date, String code, boolean add) {
            this.staff = staff;
            this.date = date;
            this.code = code;
            this.add = add;
        }
    }

    public TeamStore(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, 2);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE team (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL)");
        db.execSQL("CREATE TABLE staff (id INTEGER PRIMARY KEY AUTOINCREMENT, team INTEGER NOT NULL, "
                + "name TEXT NOT NULL, role TEXT, maxShifts INTEGER NOT NULL DEFAULT 0, "
                + "active INTEGER NOT NULL DEFAULT 1, ord INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE cell (team INTEGER NOT NULL, staff INTEGER NOT NULL, date TEXT NOT NULL, "
                + "code TEXT NOT NULL, PRIMARY KEY(team, staff, date, code))");
        db.execSQL("CREATE INDEX cell_month ON cell(team, date)");
        db.execSQL("CREATE TABLE need (team INTEGER NOT NULL, code TEXT NOT NULL, count INTEGER NOT NULL, "
                + "PRIMARY KEY(team, code))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Version 1 carried a logo column that nothing ever wrote: every team was added with no logo, no code
            // stored a file for one, and a team delete had nothing to delete. Dropping it here means a downgrade
            // cannot bring a logo back, because there is no longer a column to hold one.
            //
            // The table is rebuilt rather than altered: ALTER TABLE ... DROP COLUMN needs SQLite 3.35 and this app
            // runs on 21, so the copy is the only form that works on every phone it supports.
            db.beginTransaction();
            try {
                db.execSQL("CREATE TABLE team_v2 (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL)");
                db.execSQL("INSERT INTO team_v2 (id, name) SELECT id, name FROM team");
                db.execSQL("DROP TABLE team");
                db.execSQL("ALTER TABLE team_v2 RENAME TO team");
                // the row counter followed the old name: without this the next team added would be given an id that
                // is already taken and the insert would fail
                // sqlite_sequence exists only once an AUTOINCREMENT table has taken a row: on a database that never
                // held a team the update would throw and the upgrade would fail on every open
                Cursor seq = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='sqlite_sequence'", null);
                boolean hasSeq = seq.moveToFirst();
                seq.close();
                if (hasSeq) db.execSQL("UPDATE sqlite_sequence SET name='team' WHERE name='team_v2'");
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }
    }

    /**
     * The logo files a removed feature left behind. Teams used to keep a picture at filesDir/team/logo_<id>.png; the
     * picker and everything that drew it were taken out, but the files were not, so anyone who picked one still
     * carries it. Deleted once, guarded by a preference so the walk does not run on every start.
     */
    static void cleanLegacyLogos(android.content.Context ctx) {
        android.content.SharedPreferences sp = ctx.getSharedPreferences("shifts", android.content.Context.MODE_PRIVATE);
        if (sp.getBoolean("logoCleanup", false)) return;
        java.io.File dir = new java.io.File(ctx.getFilesDir(), "team");
        java.io.File[] files = dir.listFiles();
        boolean allGone = true;
        if (files != null) {
            for (java.io.File f : files)
                if (f.getName().startsWith("logo_") && f.exists() && !f.delete()) allGone = false;
            // the folder itself only ever held those pictures
            String[] rest = dir.list();
            if (rest != null && rest.length == 0) dir.delete();
        }
        // the flag is a promise that the old pictures are gone. Set it after a delete that failed and the next start
        // believes the work is done, so the picture he asked to be rid of stays on the phone for good
        if (allGone) sp.edit().putBoolean("logoCleanup", true).apply();
    }

    // ---- teams ----

    public List<Team> teams() {
        List<Team> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query("team", new String[]{"id", "name"},
                null, null, null, null, "id");
        try {
            while (c.moveToNext()) {
                out.add(new Team(c.getLong(0), c.getString(1)));
            }
        } finally {
            c.close();
        }
        return out;
    }

    public long addTeam(String name) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        return getWritableDatabase().insert("team", null, v);
    }

    public void renameTeam(long id, String name) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        getWritableDatabase().update("team", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteTeam(long id) {
        String[] arg = {String.valueOf(id)};
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("cell", "team=?", arg);
            db.delete("need", "team=?", arg);
            db.delete("staff", "team=?", arg);
            db.delete("team", "id=?", arg);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ---- staff ----

    /** Every staff member of the team, inactive ones included, in display order. */
    public List<Staff> staff(long team) {
        List<Staff> out = new ArrayList<>();
        Cursor c = getReadableDatabase().query("staff",
                new String[]{"id", "team", "name", "role", "maxShifts", "active", "ord"},
                "team=?", new String[]{String.valueOf(team)}, null, null, "ord, id");
        try {
            while (c.moveToNext()) {
                out.add(new Staff(c.getLong(0), c.getLong(1), c.getString(2), c.getString(3),
                        c.getInt(4), c.getInt(5) != 0, c.getInt(6)));
            }
        } finally {
            c.close();
        }
        return out;
    }

    public long addStaff(long team, String name, String role, int maxShifts) {
        SQLiteDatabase db = getWritableDatabase();
        int ord = 1;
        Cursor c = db.rawQuery("SELECT COALESCE(MAX(ord), 0) FROM staff WHERE team=?",
                new String[]{String.valueOf(team)});
        try {
            if (c.moveToFirst()) ord = c.getInt(0) + 1;
        } finally {
            c.close();
        }
        ContentValues v = new ContentValues();
        v.put("team", team);
        v.put("name", name);
        v.put("role", role);
        v.put("maxShifts", maxShifts);
        v.put("active", 1);
        v.put("ord", ord);
        return db.insert("staff", null, v);
    }

    public void editStaff(long id, String name, String role, int maxShifts) {
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("role", role);
        v.put("maxShifts", maxShifts);
        getWritableDatabase().update("staff", v, "id=?", new String[]{String.valueOf(id)});
    }

    /**
     * Deactivated staff keep their history; they are simply skipped by the rules and by auto-fill. The switch goes
     * both ways: one mis-tap used to hide a person and her shifts with no way back.
     */
    public void setActive(long id, boolean active) {
        ContentValues v = new ContentValues();
        v.put("active", active ? 1 : 0);
        getWritableDatabase().update("staff", v, "id=?", new String[]{String.valueOf(id)});
    }

    // ---- needs ----

    public Map<String, Integer> needs(long team) {
        Map<String, Integer> out = new LinkedHashMap<>();
        Cursor c = getReadableDatabase().query("need", new String[]{"code", "count"},
                "team=?", new String[]{String.valueOf(team)}, null, null, "code");
        try {
            while (c.moveToNext()) out.put(c.getString(0), c.getInt(1));
        } finally {
            c.close();
        }
        return out;
    }

    /** A count of zero or less removes the need. */
    public void setNeed(long team, String code, int count) {
        checkCode(code);
        SQLiteDatabase db = getWritableDatabase();
        String[] arg = {String.valueOf(team), code};
        if (count <= 0) {
            db.delete("need", "team=? AND code=?", arg);
            return;
        }
        ContentValues v = new ContentValues();
        v.put("team", team);
        v.put("code", code);
        v.put("count", count);
        db.insertWithOnConflict("need", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ---- cells ----

    /**
     * Staff id, then date, then the codes on that day. The map also carries the last day of the previous
     * month, so that the rest rule can look back across the first day of the month.
     */
    public Map<Long, Map<String, Set<String>>> month(long team, String yyyyMM) {
        String from = TeamRules.addDays(TeamRules.monthFirst(yyyyMM), -1);
        String to = TeamRules.monthLast(yyyyMM);
        Map<Long, Map<String, Set<String>>> out = new HashMap<>();
        Cursor c = getReadableDatabase().query("cell", new String[]{"staff", "date", "code"},
                "team=? AND date>=? AND date<=?",
                new String[]{String.valueOf(team), from, to}, null, null, null);
        try {
            while (c.moveToNext()) {
                long staff = c.getLong(0);
                String date = c.getString(1);
                Map<String, Set<String>> days = out.get(staff);
                if (days == null) {
                    days = new HashMap<>();
                    out.put(staff, days);
                }
                Set<String> codes = days.get(date);
                if (codes == null) {
                    codes = new HashSet<>();
                    days.put(date, codes);
                }
                codes.add(c.getString(2));
            }
        } finally {
            c.close();
        }
        return out;
    }

    /**
     * Applies the changes in one transaction and returns the inverse list, which undoes exactly what was
     * changed. Adding a cell that exists, or removing one that does not, changes nothing and is not recorded.
     */
    public List<Change> apply(long team, List<Change> changes) {
        SQLiteDatabase db = getWritableDatabase();
        List<Change> inverse = new ArrayList<>();
        db.beginTransaction();
        try {
            for (Change ch : changes) {
                checkCode(ch.code);
                boolean has = exists(db, team, ch.staff, ch.date, ch.code);
                if (ch.add && !has) {
                    ContentValues v = new ContentValues();
                    v.put("team", team);
                    v.put("staff", ch.staff);
                    v.put("date", ch.date);
                    v.put("code", ch.code);
                    db.insertOrThrow("cell", null, v);
                    inverse.add(new Change(ch.staff, ch.date, ch.code, false));
                } else if (!ch.add && has) {
                    db.delete("cell", "team=? AND staff=? AND date=? AND code=?",
                            new String[]{String.valueOf(team), String.valueOf(ch.staff), ch.date, ch.code});
                    inverse.add(new Change(ch.staff, ch.date, ch.code, true));
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        Collections.reverse(inverse);
        return inverse;
    }

    private static boolean exists(SQLiteDatabase db, long team, long staff, String date, String code) {
        Cursor c = db.query("cell", new String[]{"code"}, "team=? AND staff=? AND date=? AND code=?",
                new String[]{String.valueOf(team), String.valueOf(staff), date, code}, null, null, null);
        try {
            return c.moveToFirst();
        } finally {
            c.close();
        }
    }

    private static void checkCode(String code) {
        if (!CODES.contains(code)) throw new IllegalArgumentException("unknown code: " + code);
    }

    // ---- the backup: the team as data, ids and all ----

    /**
     * Every row of the team database as one object, for the personal backup. Ids are kept: a restore has to put the
     * same team back, not a copy whose members no longer match the roster they were written against.
     */
    public org.json.JSONObject dump() throws Exception {
        org.json.JSONObject o = new org.json.JSONObject();
        o.put("team", table("SELECT id,name FROM team ORDER BY id", new String[]{"id", "name"}));
        o.put("staff", table("SELECT id,team,name,role,maxShifts,active,ord FROM staff ORDER BY id",
                new String[]{"id", "team", "name", "role", "maxShifts", "active", "ord"}));
        o.put("cell", table("SELECT team,staff,date,code FROM cell ORDER BY team,staff,date", new String[]{"team", "staff", "date", "code"}));
        o.put("need", table("SELECT team,code,count FROM need ORDER BY team,code", new String[]{"team", "code", "count"}));
        return o;
    }

    private org.json.JSONArray table(String sql, String[] cols) throws Exception {
        org.json.JSONArray out = new org.json.JSONArray();
        Cursor c = getReadableDatabase().rawQuery(sql, null);
        try {
            while (c.moveToNext()) {
                org.json.JSONObject row = new org.json.JSONObject();
                for (int i = 0; i < cols.length; i++) row.put(cols[i], c.getString(i));
                out.put(row);
            }
        } finally { c.close(); }
        return out;
    }

    /**
     * Replaces the team with what the backup carried, in one transaction: a half-written team is worse than the old
     * one. Rows the file does not name are gone, which is what a restore means.
     */
    public void restore(org.json.JSONObject o) throws Exception {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("team", null, null);
            db.delete("staff", null, null);
            db.delete("cell", null, null);
            db.delete("need", null, null);
            insert(db, "team", o.optJSONArray("team"), new String[]{"id", "name"});
            insert(db, "staff", o.optJSONArray("staff"), new String[]{"id", "team", "name", "role", "maxShifts", "active", "ord"});
            insert(db, "cell", o.optJSONArray("cell"), new String[]{"team", "staff", "date", "code"});
            insert(db, "need", o.optJSONArray("need"), new String[]{"team", "code", "count"});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    /** Integer columns are written as integers: a numeric column fed an empty string reads back as a crash. */
    private void insert(SQLiteDatabase db, String table, org.json.JSONArray rows, String[] cols) throws Exception {
        if (rows == null) return;
        for (int i = 0; i < rows.length(); i++) {
            org.json.JSONObject r = rows.getJSONObject(i);
            ContentValues v = new ContentValues();
            for (String c : cols) {
                if (!r.has(c) || r.isNull(c)) continue;
                String text = r.getString(c);
                if (INT_COLS.contains(c)) v.put(c, text.length() == 0 ? 0 : Long.parseLong(text));
                else v.put(c, text);
            }
            db.insertOrThrow(table, null, v);
        }
    }

    private static final java.util.Set<String> INT_COLS = new java.util.HashSet<>(java.util.Arrays.asList(
            "id", "team", "staff", "maxShifts", "active", "ord", "count"));
}
