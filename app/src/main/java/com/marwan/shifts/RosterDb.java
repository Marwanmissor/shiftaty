package com.marwan.shifts;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.DatabaseErrorHandler;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Roster storage. Table shifts: one row per shift (layer 'd' = actual roster, 'r' = requests),
 * table notes: one row per shift note. Settings stay in SharedPreferences.
 * The old SharedPreferences keys d_<date>, r_<date>, n_<date>_<kind><hosp> are still the
 * exchange format for backup files, snapshots (undo), and the one-time migration.
 */
final class RosterDb extends SQLiteOpenHelper {
    private static RosterDb inst;
    private final Context ctx;
    private static final String DAY_RE = "\\d{4}-\\d{2}-\\d{2}";

    /** Set when the one-time migration from SharedPreferences failed. The old data is untouched in that case
     *  (the transaction is rolled back and nothing is deleted), and the screen refuses to start until fixed. */
    static volatile String migrationError = null;
    /** The database file's name, in one place: reset() has to be able to delete it. */
    static final String NAME = "roster.db";

    static synchronized void reset() {
        if (inst != null) { try { inst.close(); } catch (Exception ignored) {} }
        inst = null; migrationError = null;
    }

    /**
     * The same close, and the file with it. Tests that must start from an empty roster call this instead of reset():
     * reset() keeps the file because the app's own recovery («Try again» after a corrupt file) relies on that, and
     * because a test that simulates a restart has to find its database still there.
     */
    static void wipeForTest(Context c) {
        // the last test's background work first. Left running, it opened the roster again on the last test's own
        // folder after this wipe and put that test's day in the cache: one shift was then counted as two, on and off
        // for weeks, in whichever class came next. Outside the lock, because that work asks for the same lock.
        drainForTest();
        wipeNow(c);
    }

    /** Waits for the alarm, sync and widget work already queued. Never under this class's lock: that work asks for it. */
    static void drainForTest() {
        Reminder.awaitLast();
        for (java.util.concurrent.ExecutorService e : new java.util.concurrent.ExecutorService[]{DataLayer.WORK, ShiftWidget.WORKER})
            try { e.submit(() -> {}).get(10, java.util.concurrent.TimeUnit.SECONDS); } catch (Throwable ignored) {}
    }

    private static synchronized void wipeNow(Context c) {
        reset();
        if (c != null) {
            try { c.deleteDatabase(NAME); } catch (Throwable ignored) {}
        }
        // the wiped file is not the only place a day's shifts live: DataLayer keeps the parsed rows in a static
        // cache, so a wipe that did not clear it left the next test reading a row another test had written - a day
        // already marked خصم came back with its reason field open. The wipe owns everything it wipes.
        DataLayer.clearCaches();
    }

    /**
     * How many rows the roster database holds, for the harness to check that a wipe happened.
     *
     * deleteDatabase answers false, silently, when another handle still holds the file, so a test can inherit the
     * previous test's roster and fail in a way that looks like a defect in the code under test (26 December: ten
     * night shifts from another test made UpcomingShiftNotCountedTest red in the suite and green alone).
     */
    static int countForTest(Context c) {
        android.database.sqlite.SQLiteDatabase db = null;
        android.database.Cursor cur = null;
        try {
            db = android.database.sqlite.SQLiteDatabase.openDatabase(c.getDatabasePath(NAME).getPath(), null,
                    android.database.sqlite.SQLiteDatabase.OPEN_READONLY);
            cur = db.rawQuery("SELECT (SELECT COUNT(*) FROM shifts) + (SELECT COUNT(*) FROM notes)", null);
            return cur.moveToFirst() ? cur.getInt(0) : 0;
        } catch (Throwable t) {
            return 0;   // no file at all: nothing survived
        } finally {
            try { if (cur != null) cur.close(); } catch (Throwable ignored) {}
            try { if (db != null) db.close(); } catch (Throwable ignored) {}
        }
    }

    /**
     * True when the old SharedPreferences roster is still there, which is the only case where the one-time move
     * has work to do. A plain key scan: no database is opened to answer it.
     */
    static boolean pendingMigration(Context c) {
        try {
            SharedPreferences sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
            for (String k : sp.getAll().keySet()) if (isRosterKey(k)) return true;
        } catch (Throwable ignored) {}
        return false;
    }

    static synchronized RosterDb get(Context c) {
        if (inst == null) {
            RosterDb d = new RosterDb(c.getApplicationContext());
            try { d.migrate(c.getApplicationContext()); }
            catch (Exception e) { migrationError = e.getClass().getSimpleName() + ": " + e.getMessage(); }
            inst = d;
        }
        return inst;
    }

    /** The framework's own handler deletes a corrupt database. This one moves it aside and records where,
     *  then lets the framework open a fresh one, so the app still runs and nothing is lost. */
    private static final class KeepCorrupt implements DatabaseErrorHandler {
        private final Context c;
        KeepCorrupt(Context c) { this.c = c.getApplicationContext(); }
        @Override public void onCorruption(SQLiteDatabase db) {
            try { db.close(); } catch (Throwable ignored) {}
            keepCorruptDatabase(c);
        }
    }

    private RosterDb(Context c) {
        super(c, NAME, null, DB_VERSION, new KeepCorrupt(c));
        ctx = c.getApplicationContext();
    }

    /** Where the database was moved when it came back corrupt, and when. Kept in prefs so a later launch still
     *  knows, and so the screen can tell him instead of starting on an empty roster in silence. */
    static final String K_CORRUPT_PATH = "rosterCorruptPath";
    static final String K_CORRUPT_AT = "rosterCorruptAt";

    static String corruptionPath(Context c) {
        try { return c.getSharedPreferences("shifts", Context.MODE_PRIVATE).getString(K_CORRUPT_PATH, null); }
        catch (Throwable t) { return null; }
    }

    static void clearCorruption(Context c) {
        try {
            c.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit()
                .remove(K_CORRUPT_PATH).remove(K_CORRUPT_AT).apply();
        } catch (Throwable ignored) {}
    }

    /** Moves the corrupt file aside and records where it went. Returns the kept file, or null if it could not
     *  be moved (a database the system will not let us rename stays where it is, and the flag says so). */
    static File keepCorruptDatabase(Context c) {
        File base = c.getDatabasePath("roster.db");
        File dir = base.getParentFile();
        if (dir != null && !dir.exists()) dir.mkdirs();
        String stamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
            .format(new java.util.Date());
        File keep = new File(dir, "roster-corrupt-" + stamp + ".db");
        for (int n = 1; keep.exists(); n++) keep = new File(dir, "roster-corrupt-" + stamp + "-" + n + ".db");
        boolean moved = base.exists() && base.renameTo(keep);
        // the write-ahead log and its index belong to the same database: they travel with it
        if (moved) {
            for (String suffix : new String[]{"-wal", "-shm"}) {
                File extra = new File(dir, base.getName() + suffix);
                if (extra.exists()) extra.renameTo(new File(dir, keep.getName() + suffix));
            }
        }
        try {
            c.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit()
                .putString(K_CORRUPT_PATH, moved ? keep.getAbsolutePath() : "")
                .putLong(K_CORRUPT_AT, System.currentTimeMillis()).apply();
        } catch (Throwable ignored) {}
        return moved ? keep : null;
    }

    /** Schema version. Bump it and add one additive step in upgradeTo() for every future schema change. */
    static final int DB_VERSION = 8;

    private static final String SQL_SHIFTS = "CREATE TABLE IF NOT EXISTS shifts(id INTEGER PRIMARY KEY AUTOINCREMENT, layer TEXT NOT NULL, date TEXT NOT NULL, kind INTEGER NOT NULL, hosp INTEGER NOT NULL, status INTEGER NOT NULL DEFAULT 0, nap INTEGER NOT NULL DEFAULT -1, makeUp INTEGER NOT NULL DEFAULT 0, answered INTEGER NOT NULL DEFAULT 0)";
    /** One shift per day per kind per hospital: the row the app writes, and the only one it can write. */
    private static final String SQL_SHIFTS_UNIQUE = "CREATE UNIQUE INDEX IF NOT EXISTS shifts_unique ON shifts(layer, date, kind, hosp)";
    /**
     * A note belongs to a layer as well as a day: the wish layer and the roster layer are two different records for
     * the same date, and with the day alone as the key a note typed on a wish overwrote the one on the shift.
     */
    private static final String SQL_NOTES = "CREATE TABLE IF NOT EXISTS notes(layer TEXT NOT NULL DEFAULT 'd', date TEXT NOT NULL, kind INTEGER NOT NULL, hosp INTEGER NOT NULL, note TEXT NOT NULL, PRIMARY KEY(layer, date, kind, hosp))";
    private static final String SQL_META = "CREATE TABLE IF NOT EXISTS meta(k TEXT PRIMARY KEY, v TEXT)";

    @Override public void onConfigure(SQLiteDatabase db) { db.enableWriteAheadLogging(); }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_SHIFTS);
        db.execSQL("CREATE INDEX IF NOT EXISTS shifts_day ON shifts(layer, date)");
        db.execSQL(SQL_SHIFTS_UNIQUE);
        db.execSQL(SQL_NOTES);
        db.execSQL(SQL_META);
    }

    /**
     * Versioned upgrades, one step per version, in one transaction so a failure leaves the database exactly as it was.
     * A step may only add tables, columns, indexes or fix a value in place: nothing here deletes or rewrites a roster
     * row, and every step must be safe to run twice. A user's saved shifts must survive every future schema change.
     */
    @Override public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        db.beginTransaction();
        try {
            for (int v = oldV + 1; v <= newV; v++) upgradeTo(db, v);
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    private static void upgradeTo(SQLiteDatabase db, int v) {
        switch (v) {
            case 2: upgradeTo2(db); break;
            case 3: upgradeTo3(db); break;
            case 4: upgradeTo4(db); break;
            case 5: upgradeTo5(db); break;
            case 6: upgradeTo6(db); break;
            case 7: upgradeTo7(db); break;
            case 8: upgradeTo8(db); break;
            default: break;   // a version this build does not know: leave the data untouched
        }
    }

    /**
     * 1 -> 2: every install that shipped before this version is on 1, so this step is the first real one.
     * It only makes the structure complete (meta table, day index) and clamps a status that fell outside the
     * six known bits; no row is dropped and no day is rewritten.
     */
    private static void upgradeTo2(SQLiteDatabase db) {
        db.execSQL(SQL_META);
        db.execSQL("CREATE INDEX IF NOT EXISTS shifts_day ON shifts(layer, date)");
        List<long[]> fix = new ArrayList<>();
        Cursor c = db.rawQuery("SELECT id,status FROM shifts WHERE status<0 OR status>63", null);
        try { while (c.moveToNext()) fix.add(new long[]{c.getLong(0), c.getInt(1) & 63}); } finally { c.close(); }
        for (long[] f : fix) {
            ContentValues v = new ContentValues();
            v.put("status", (int) f[1]);
            db.update("shifts", v, "id=?", new String[]{"" + f[0]});
        }
    }

    /**
     * 4 -> 5: one row per shift per day. Nothing in the app ever wanted two rows for the same layer, day, kind and
     * hospital: a restore that ran twice, or an old build writing the same shift twice, drew the shift twice in the
     * month and counted its hours twice. The copies are folded into the first row - the status flags are OR-ed and a
     * nap is kept if any copy had one - and only then does the unique index go on, because it cannot be created over
     * a table that still holds duplicates. Safe to run twice.
     */
    static void upgradeTo5(SQLiteDatabase db) {
        LinkedHashMap<String, long[]> first = new LinkedHashMap<>();   // key -> {id, status, nap}
        List<long[]> dup = new ArrayList<>(), merged = new ArrayList<>();
        Cursor c = db.rawQuery("SELECT id,layer,date,kind,hosp,status,nap FROM shifts ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                String key = c.getString(1) + "|" + c.getString(2) + "|" + c.getInt(3) + "|" + c.getInt(4);
                long[] seen = first.get(key);
                if (seen == null) {
                    first.put(key, new long[]{c.getLong(0), c.getInt(5), c.getInt(6)});
                } else {
                    // the marks accumulate, but leave and absence must not swallow each other: a copy that says he
                    // was absent is the stronger statement about that shift, so absence wins and the leave mark goes
                    int st = c.getInt(5);
                    if ((st & ShiftStore.ST_ABSENT) != 0) seen[1] = (seen[1] & ~ShiftStore.ST_LEAVE) | ShiftStore.ST_ABSENT;
                    else if ((seen[1] & ShiftStore.ST_ABSENT) == 0) seen[1] |= st;
                    // the nap is one value, not flags: the newest copy that carries one wins, because that is the
                    // window he last set, and a later copy that carries none does not erase it.
                    if (c.getInt(6) >= 0) seen[2] = c.getInt(6);   // -1 is "no nap"
                    merged.add(seen);
                    dup.add(new long[]{c.getLong(0)});
                }
            }
        } finally { c.close(); }
        for (long[] d : dup) db.delete("shifts", "id=?", new String[]{"" + d[0]});
        for (long[] s : merged) {
            ContentValues v = new ContentValues();
            v.put("status", (int) s[1] & 63);
            v.put("nap", (int) s[2]);
            db.update("shifts", v, "id=?", new String[]{"" + s[0]});
        }
        db.execSQL(SQL_SHIFTS_UNIQUE);
    }

    /** An older build opening a newer database keeps working: never throw, never wipe (the default would). */
    @Override public void onDowngrade(SQLiteDatabase db, int oldV, int newV) { }

    /**
     * 2 -> 3: the C type and the leave type are gone. C was the night shift under another name, so an old C row
     * becomes a night; leave is an attendance status now, so an old leave row becomes an off day that carries the
     * leave mark, which is what keeps it counting toward the month. Notes follow their shift to the new kind.
     * Nothing is deleted except a row that now names the same shift on the same day twice: those were one shift,
     * so the copy is folded into the first row and its marks are kept. Safe to run twice.
     */
    private static void upgradeTo3(SQLiteDatabase db) {
        db.execSQL("UPDATE shifts SET kind=1 WHERE kind=" + ShiftStore.KIND_C_OLD);
        db.execSQL("UPDATE shifts SET kind=3, status=(status|" + ShiftStore.ST_LEAVE + ")&63 WHERE kind=" + ShiftStore.KIND_LEAVE_OLD);
        remapNotes(db, ShiftStore.KIND_C_OLD, 1);
        remapNotes(db, ShiftStore.KIND_LEAVE_OLD, 3);
        LinkedHashMap<String, long[]> first = new LinkedHashMap<>();
        List<long[]> dup = new ArrayList<>(), merged = new ArrayList<>();
        Cursor c = db.rawQuery("SELECT id,layer,date,kind,hosp,status FROM shifts ORDER BY id", null);
        try {
            while (c.moveToNext()) {
                String key = c.getString(1) + "|" + c.getString(2) + "|" + c.getInt(3) + "|" + c.getInt(4);
                long[] seen = first.get(key);
                if (seen == null) first.put(key, new long[]{c.getLong(0), c.getInt(5)});
                else { seen[1] |= c.getInt(5); merged.add(seen); dup.add(new long[]{c.getLong(0)}); }
            }
        } finally { c.close(); }
        for (long[] d : dup) db.delete("shifts", "id=?", new String[]{"" + d[0]});
        for (long[] s : merged) {
            ContentValues v = new ContentValues(); v.put("status", (int) s[1] & 63);
            db.update("shifts", v, "id=?", new String[]{"" + s[0]});
        }
    }

    /**
     * 3 -> 4: the nap («التشفت») is stored on the shift row it belongs to. A row written before this version has no
     * nap, and -1 is exactly what "no nap" means, so the default is the honest value and no row is rewritten.
     */
    private static void upgradeTo4(SQLiteDatabase db) {
        if (hasColumn(db, "shifts", "nap")) return;          // a step must be safe to run twice
        db.execSQL("ALTER TABLE shifts ADD COLUMN nap INTEGER NOT NULL DEFAULT -1");
    }

    /**
     * 5 -> 6: whether a leave day has to be made up. A day saved before this column existed does not, which is the
     * default he chose, so the upgrade adds the column and leaves every existing row at zero.
     */
    private static void upgradeTo6(SQLiteDatabase db) {
        if (hasColumn(db, "shifts", "makeUp")) return;
        db.execSQL("ALTER TABLE shifts ADD COLUMN makeUp INTEGER NOT NULL DEFAULT 0");
    }

    /**
     * 7 -> 8: the answer flag. «في الميعاد» is an answer that leaves no status, so a shift he answered on time was
     * stored exactly like a shift he had never touched. The column is additive and defaults to 0, so every saved row
     * reads as it did; the read-back in ShiftStore treats a row that already carries a status as answered. Safe to
     * run twice: a database that already has the column is left alone.
     */
    private static void upgradeTo8(SQLiteDatabase db) {
        if (hasColumn(db, "shifts", "answered")) return;
        db.execSQL("ALTER TABLE shifts ADD COLUMN answered INTEGER NOT NULL DEFAULT 0");
    }

    private static boolean hasColumn(SQLiteDatabase db, String table, String col) {
        Cursor c = db.rawQuery("PRAGMA table_info(" + table + ")", null);
        try {
            while (c.moveToNext()) if (col.equals(c.getString(1))) return true;
            return false;
        } finally { c.close(); }
    }

    /**
     * 6 -> 7: a note is keyed by its layer too. Every note written before this version was written on the roster
     * layer, so the whole table copies onto 'd' and the table is rebuilt with the new key. Safe to run twice: a
     * database that already has the column is left alone.
     */
    private static void upgradeTo7(SQLiteDatabase db) {
        if (hasColumn(db, "notes", "layer")) return;
        db.execSQL("CREATE TABLE IF NOT EXISTS notes_v7(layer TEXT NOT NULL DEFAULT 'd', date TEXT NOT NULL, kind INTEGER NOT NULL, hosp INTEGER NOT NULL, note TEXT NOT NULL, PRIMARY KEY(layer, date, kind, hosp))");
        db.execSQL("INSERT OR IGNORE INTO notes_v7(layer,date,kind,hosp,note) SELECT 'd',date,kind,hosp,note FROM notes");
        db.execSQL("DROP TABLE notes");
        db.execSQL("ALTER TABLE notes_v7 RENAME TO notes");
    }

    /** Test seam for the v7 step: runs it in a transaction and can fail on purpose, to prove the rollback. */
    static void upgradeTo7ForTest(SQLiteDatabase db, boolean fail) {
        db.beginTransaction();
        try {
            upgradeTo7(db);
            if (fail) throw new IllegalStateException("the migration failed partway");
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    /** Moves the notes of a retired kind onto the kind that replaced it, keeping one note per day and shift. */
    private static void remapNotes(SQLiteDatabase db, int from, int to) {
        List<String[]> mv = new ArrayList<>();
        // this step runs before the layer was added on an older database, so it reads the table either way round
        boolean layered = hasColumn(db, "notes", "layer");
        Cursor c = db.rawQuery(layered ? "SELECT layer,date,hosp,note FROM notes WHERE kind=?" : "SELECT date,hosp,note FROM notes WHERE kind=?", new String[]{"" + from});
        try {
            while (c.moveToNext()) mv.add(layered ? new String[]{c.getString(0), c.getString(1), "" + c.getInt(2), c.getString(3)}
                    : new String[]{"d", c.getString(0), "" + c.getInt(1), c.getString(2)});
        } finally { c.close(); }
        for (String[] n : mv) {
            db.delete("notes",
                    layered ? "layer=? AND date=? AND kind=? AND hosp=?" : "date=? AND kind=? AND hosp=?",
                    layered ? new String[]{n[0], n[1], "" + from, n[2]} : new String[]{n[1], "" + from, n[2]});
            ContentValues cv = new ContentValues();
            if (layered) cv.put("layer", n[0]);
            cv.put("date", n[1]); cv.put("kind", to); cv.put("hosp", Integer.parseInt(n[2])); cv.put("note", n[3]);
            db.insertWithOnConflict("notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    // ---------- day rows <-> encoded string ("kind hosp [status]" digits, comma separated) ----------
    static String norm(String raw) { return raw == null ? "" : ShiftStore.canon(raw); }

    private void putDayIn(SQLiteDatabase db, String layer, String date, String raw) {
        db.delete("shifts", "layer=? AND date=?", new String[]{layer, date});
        if (raw == null) return;
        // parseAll is the one place that reads an old day: it maps a retired kind onto the one that replaced it,
        // so what is stored is always in the current spelling
        // one row per shift, and a day string that names the same shift twice is a day that says one thing twice:
        // the marks are merged the way the migration merges them instead of the last copy simply replacing the row
        for (int[] v0 : mergeRows(raw).values()) {
            ContentValues v = new ContentValues();
            v.put("layer", layer); v.put("date", date);
            v.put("kind", v0[0]); v.put("hosp", v0[1]); v.put("status", v0[2] & 63); v.put("nap", v0[3]);
            v.put("makeUp", v0.length > 4 ? v0[4] : 0);
            v.put("answered", v0.length > 5 ? v0[5] : 0);
            db.insertWithOnConflict("shifts", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    /**
     * The rows a day string is stored as: one per kind and hospital, with a day that names the same shift twice
     * folded into one and its marks merged. The migration's check reads a day back through this, so what it compares
     * is what the writer meant, not the raw string it started from.
     */
    static LinkedHashMap<String, int[]> mergeRows(String raw) {
        LinkedHashMap<String, int[]> one = new LinkedHashMap<>();
        if (raw == null) return one;
        for (int[] s : ShiftStore.parseAll(raw)) {
            String key = s[0] + "|" + s[1];
            int[] seen = one.get(key);
            int st = s.length > 2 ? s[2] : 0, nap = ShiftStore.napOf(s);
            int makeUp = ShiftStore.leaveDeducted(s) ? 1 : 0;
            int ans = ShiftStore.answerFlag(s) ? 1 : 0;   // the token only: an old row keeps its exact spelling
            if (seen == null) one.put(key, new int[]{s[0], s[1], st, nap, makeUp, ans});
            else {
                if ((st & ShiftStore.ST_ABSENT) != 0) seen[2] = (seen[2] & ~ShiftStore.ST_LEAVE) | ShiftStore.ST_ABSENT;
                else if ((seen[2] & ShiftStore.ST_ABSENT) == 0) seen[2] |= st;
                // a row that says nothing about the nap or the make-up does not take them away from the row that
                // did: folding two spellings of one shift dropped both marks whenever the later one was bare
                if (nap >= 0) seen[3] = nap;
                if (makeUp != 0) seen[4] = makeUp;
                seen[5] |= ans;
            }
        }
        return one;
    }

    /**
     * A day string with one shift per hospital, for a day coming in from a backup file. The rows are indexed by
     * (layer, date, kind, hospital), so a file naming a day shift and a night at one hospital on one date would land
     * 24 hours at one place; the later entry keeps the place and carries the marks of both. This is the restore's
     * rule, not the reader's: a legacy day that already names two different shifts at one hospital is his own data,
     * and the migration keeps it exactly as it is.
     */
    static String oneShiftPerHospital(String raw) {
        java.util.LinkedHashMap<String, int[]> one = new java.util.LinkedHashMap<>();
        if (raw == null) return "";
        for (int[] s : ShiftStore.parseAll(raw)) {
            String key = ShiftStore.off(s[0]) ? s[0] + "|" + s[1] : String.valueOf(s[1]);
            int st = s.length > 2 ? s[2] : 0, nap = ShiftStore.napOf(s);
            int makeUp = ShiftStore.leaveDeducted(s) ? 1 : 0;
            int ans = ShiftStore.answerFlag(s) ? 1 : 0;
            int[] seen = one.get(key);
            if (seen == null) { one.put(key, new int[]{s[0], s[1], st, nap, makeUp, ans}); continue; }
            if (!ShiftStore.off(s[0])) seen[0] = s[0];
            if ((st & ShiftStore.ST_ABSENT) != 0) seen[2] = (seen[2] & ~ShiftStore.ST_LEAVE) | ShiftStore.ST_ABSENT;
            else if ((seen[2] & ShiftStore.ST_ABSENT) == 0) seen[2] |= st;
            if (nap >= 0) seen[3] = nap;
            if (makeUp != 0) seen[4] = makeUp;
            seen[5] |= ans;
        }
        return ShiftStore.encode(new ArrayList<>(one.values()));
    }

    /** The day string the writer stores for an old one, which is what a read-back has to equal. */
    static String storedDay(String raw) { return ShiftStore.encode(new ArrayList<>(mergeRows(raw).values())); }

    /** One entry in the canonical spelling: "kind hosp" plus the two-digit status, the same form everywhere. */
    private static void appendEntry(StringBuilder sb, int kind, int hosp, int status, int nap, int makeUp, int answered) {
        if (sb.length() > 0) sb.append(',');
        sb.append(kind).append(ShiftStore.idChar(hosp)).append(ShiftStore.statusStr(status));
        // the nap is the optional fourth token: a day saved before it existed reads back exactly as it did
        if (nap >= 0) sb.append('n').append(nap);
        if (makeUp != 0) sb.append('x');
        // the answer rides on the same entry as the marks it may not have, so it travels into every backup
        if (answered != 0) sb.append('a');
    }

    private static String layerOf(String l) { return l.substring(0, 1); }

    /** Attended-or-rostered shift count per hospital record in the personal roster (off and leave excluded). */
    int[] shiftCounts() {
        gate.lock();
        try {
        int[] r = new int[ShiftStore.MAX_IDS];
        Cursor c = getReadableDatabase().rawQuery("SELECT hosp, COUNT(*) FROM shifts WHERE layer='d' AND kind NOT IN (3,4) GROUP BY hosp", null);
        try { while (c.moveToNext()) if (c.getInt(0) >= 0 && c.getInt(0) < r.length) r[c.getInt(0)] = c.getInt(1); } finally { c.close(); }
        return r;
        } finally { gate.unlock(); }
    }

    String getDay(String layer, String date) {
        gate.lock();
        try {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT kind,hosp,status,nap,makeUp,answered FROM shifts WHERE layer=? AND date=? ORDER BY id", new String[]{layerOf(layer), date});
        try {
            StringBuilder sb = new StringBuilder();
            while (c.moveToNext()) appendEntry(sb, c.getInt(0), c.getInt(1), c.getInt(2), c.getInt(3), c.getInt(4), c.getInt(5));
            return sb.toString();
        } finally { c.close(); }
        } finally { gate.unlock(); }
    }

    /** All days of one layer between two date keys (inclusive) in one query. Days without shifts are absent. */
    Map<String, String> getDays(String layer, String from, String to) {
        gate.lock();
        try {
        LinkedHashMap<String, StringBuilder> m = new LinkedHashMap<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT date,kind,hosp,status,nap,makeUp,answered FROM shifts WHERE layer=? AND date>=? AND date<=? ORDER BY date,id", new String[]{layerOf(layer), from, to});
        try {
            while (c.moveToNext()) {
                String d = c.getString(0);
                StringBuilder sb = m.get(d);
                if (sb == null) { sb = new StringBuilder(); m.put(d, sb); }
                appendEntry(sb, c.getInt(1), c.getInt(2), c.getInt(3), c.getInt(4), c.getInt(5), c.getInt(6));
            }
        } finally { c.close(); }
        LinkedHashMap<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, StringBuilder> e : m.entrySet()) out.put(e.getKey(), e.getValue().toString());
        return out;
        } finally { gate.unlock(); }
    }

    /** Notes between two date keys, keyed "date_kindhosp". */
    Map<String, String> getNotesBetween(String from, String to) {
        gate.lock();
        try {
        LinkedHashMap<String, String> out = new LinkedHashMap<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT date,kind,hosp,note FROM notes WHERE layer='d' AND date>=? AND date<=?", new String[]{from, to});
        try { while (c.moveToNext()) out.put(c.getString(0) + "_" + c.getInt(1) + ShiftStore.idChar(c.getInt(2)), c.getString(3)); } finally { c.close(); }
        return out;
        } finally { gate.unlock(); }
    }

    /** Turns one day's stored value into the value to write back. */
    interface DayEdit { String apply(String raw); }

    /** Reads one day, lets the edit build its replacement, and writes it, all in one transaction. */
    void editDay(String layer, String date, DayEdit edit) {
        gate.lock();
        try {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            String l = layerOf(layer);
            putDayIn(db, l, date, edit.apply(getDayIn(db, l, date)));
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        } finally { gate.unlock(); }
    }

    void putDay(String layer, String date, String raw) {
        gate.lock();
        try {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try { putDayIn(db, layerOf(layer), date, raw); db.setTransactionSuccessful(); } finally { db.endTransaction(); }
        } finally { gate.unlock(); }
    }

    // ---------- notes ----------
    String getNote(String layer, String date, int kind, int hosp) {
        gate.lock();
        try {
        Cursor c = getReadableDatabase().rawQuery("SELECT note FROM notes WHERE layer=? AND date=? AND kind=? AND hosp=?", new String[]{layerOf(layer), date, "" + kind, "" + hosp});
        try { return c.moveToFirst() ? c.getString(0) : ""; } finally { c.close(); }
        } finally { gate.unlock(); }
    }
    /** Every note written before the layer existed was written on the roster layer. */
    String getNote(String date, int kind, int hosp) { gate.lock(); try { return getNote("d", date, kind, hosp); } finally { gate.unlock(); } }
    void setNote(String layer, String date, int kind, int hosp, String note) {
        gate.lock();
        try {
        SQLiteDatabase db = getWritableDatabase();
        String l = layerOf(layer);
        if (note == null || note.length() == 0) { db.delete("notes", "layer=? AND date=? AND kind=? AND hosp=?", new String[]{l, date, "" + kind, "" + hosp}); return; }
        ContentValues v = new ContentValues();
        v.put("layer", l); v.put("date", date); v.put("kind", kind); v.put("hosp", hosp); v.put("note", note);
        db.insertWithOnConflict("notes", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        } finally { gate.unlock(); }
    }
    void setNote(String date, int kind, int hosp, String note) { gate.lock(); try { setNote("d", date, kind, hosp, note); } finally { gate.unlock(); } }
    List<String> noteKeys(String date) {
        gate.lock();
        try {
        List<String> r = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT layer,kind,hosp FROM notes WHERE date=?", new String[]{date});
        try { while (c.moveToNext()) r.add(noteKey(c.getString(0), date, c.getInt(1), c.getInt(2))); } finally { c.close(); }
        return r;
        } finally { gate.unlock(); }
    }
    /** The old key shape for a roster note, and the same shape with the layer marked for a wish note. */
    static String noteKey(String layer, String date, int kind, int hosp) {
        String kh = "" + kind + ShiftStore.idChar(hosp);
        return "d".equals(layerOf(layer)) ? "n_" + date + "_" + kh : "n_" + layerOf(layer) + "_" + date + "_" + kh;
    }

    // ---------- old-key view: d_<date>, r_<date>, n_<date>_<kh> ----------
    String getRaw(String key) {
        gate.lock();
        try {
        if ((key.startsWith("d_") || key.startsWith("r_")) && key.length() == 12) {
            String s = getDay(key, key.substring(2));
            return s.length() == 0 ? null : s;
        }
        if (key.startsWith("n_") && key.length() == 15 && key.charAt(12) == '_') {
            String s = getNote("d", key.substring(2, 12), key.charAt(13) - '0', ShiftStore.idOf(key.charAt(14)));
            return s.length() == 0 ? null : s;
        }
        if (key.startsWith("n_r_") && key.length() == 17 && key.charAt(14) == '_') {
            String s = getNote("r", key.substring(4, 14), key.charAt(15) - '0', ShiftStore.idOf(key.charAt(16)));
            return s.length() == 0 ? null : s;
        }
        return null;
        } finally { gate.unlock(); }
    }
    void putRaw(String key, String v) {
        gate.lock();
        try {
        // a raw write goes round saveShifts, so it has to drop the parsed rows itself
        DataLayer.clearCaches();
        if ((key.startsWith("d_") || key.startsWith("r_")) && key.length() == 12) putDay(key, key.substring(2), v == null || v.length() == 0 ? null : v);
        else if (key.startsWith("n_") && key.length() == 15 && key.charAt(12) == '_') setNote("d", key.substring(2, 12), key.charAt(13) - '0', ShiftStore.idOf(key.charAt(14)), v);
        else if (key.startsWith("n_r_") && key.length() == 17 && key.charAt(14) == '_') setNote("r", key.substring(4, 14), key.charAt(15) - '0', ShiftStore.idOf(key.charAt(16)), v);
        } finally { gate.unlock(); }
    }

    Map<String, String> exportAll() {
        gate.lock();
        try {
        SQLiteDatabase db = getReadableDatabase();
        LinkedHashMap<String, StringBuilder> days = new LinkedHashMap<>();
        Cursor c = db.rawQuery("SELECT layer,date,kind,hosp,status,nap,makeUp,answered FROM shifts ORDER BY layer,date,id", null);
        try {
            while (c.moveToNext()) {
                String k = c.getString(0) + "_" + c.getString(1);
                StringBuilder sb = days.get(k);
                if (sb == null) { sb = new StringBuilder(); days.put(k, sb); }
                appendEntry(sb, c.getInt(2), c.getInt(3), c.getInt(4), c.getInt(5), c.getInt(6), c.getInt(7));
            }
        } finally { c.close(); }
        LinkedHashMap<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, StringBuilder> e : days.entrySet()) out.put(e.getKey(), e.getValue().toString());
        c = db.rawQuery("SELECT layer,date,kind,hosp,note FROM notes ORDER BY layer,date,kind,hosp", null);
        try { while (c.moveToNext()) out.put(noteKey(c.getString(0), c.getString(1), c.getInt(2), c.getInt(3)), c.getString(4)); } finally { c.close(); }
        return out;
        } finally { gate.unlock(); }
    }

    /** Replace everything with the given old-style keys (restore). One transaction. */
    void replaceAll(Map<String, String> m) {
        gate.lock();
        try {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("shifts", null, null);
            db.delete("notes", null, null);
            for (Map.Entry<String, String> e : m.entrySet()) {
                String k = e.getKey(), v = e.getValue();
                if ((k.startsWith("d_") || k.startsWith("r_")) && k.length() == 12) putDayIn(db, k.substring(0, 1), k.substring(2), v);
                else if (k.startsWith("n_") && k.length() == 15 && k.charAt(12) == '_' && v != null && v.length() > 0) {
                    ContentValues cv = new ContentValues();
                    cv.put("layer", "d"); cv.put("date", k.substring(2, 12)); cv.put("kind", ShiftStore.normKind(k.charAt(13) - '0')); cv.put("hosp", ShiftStore.idOf(k.charAt(14))); cv.put("note", v);
                    db.insertWithOnConflict("notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                }
                else if (k.startsWith("n_r_") && k.length() == 17 && k.charAt(14) == '_' && v != null && v.length() > 0) {
                    ContentValues cv = new ContentValues();
                    cv.put("layer", "r"); cv.put("date", k.substring(4, 14)); cv.put("kind", ShiftStore.normKind(k.charAt(15) - '0')); cv.put("hosp", ShiftStore.idOf(k.charAt(16))); cv.put("note", v);
                    db.insertWithOnConflict("notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        } finally { gate.unlock(); }
    }

    /**
     * Moves every shift and note of one record to another, in one transaction. A clash on the same day and kind
     * (or the same note day) stops the whole move: nothing is merged silently. Returns the clashing date or null.
     */
    String moveHospital(int from, int to) {
        gate.lock();
        try {
        SQLiteDatabase db = getWritableDatabase();
        // record 0 is the day's own state as well as an id: a rest day and a plain leave day are stored against it, and
        // a track takes id 0 as soon as the first hospital is deleted (freeHid hands out the lowest unused one). So
        // moving record 0 moves its work rows only - the same exception removeHospital states below. Without it,
        // closing one track carried every rest day in the file into a hospital, and deleting that hospital took them.
        // the same the other way round: a rest day saved from another roster beside the track's shift is not a shift
        // at hospital 0, and it used to refuse the closing of hospital 0's own track
        String ownS = (from == 0 ? " AND s1.kind<>3" : "") + (to == 0 ? " AND s2.kind<>3" : "");
        String ownN = (from == 0 ? " AND n1.kind<>3" : "") + (to == 0 ? " AND n2.kind<>3" : "");
        String own = from == 0 ? " AND kind<>3" : "";
        boolean moved = false;
        db.beginTransaction();
        try {
            String clash = null;
            // the conflict is the day, not the day and the kind: a D on the track and an N at the hospital merge into
            // two shifts at one place on one day, and his rule refuses that day instead of writing it (the sealed plan,
            // PATCH 3.6: check on (layer, date) not just kind)
            Cursor c = db.rawQuery("SELECT s1.date FROM shifts s1 JOIN shifts s2 ON s1.layer=s2.layer AND s1.date=s2.date WHERE s1.hosp=? AND s2.hosp=?" + ownS + " LIMIT 1", new String[]{"" + from, "" + to});
            try { if (c.moveToFirst()) clash = c.getString(0); } finally { c.close(); }
            if (clash == null) {
                c = db.rawQuery("SELECT n1.date FROM notes n1 JOIN notes n2 ON n1.layer=n2.layer AND n1.date=n2.date AND n1.kind=n2.kind WHERE n1.hosp=? AND n2.hosp=?" + ownN + " LIMIT 1", new String[]{"" + from, "" + to});
                try { if (c.moveToFirst()) clash = c.getString(0); } finally { c.close(); }
            }
            if (clash != null) return clash;
            db.execSQL("UPDATE shifts SET hosp=? WHERE hosp=?" + own, new Object[]{to, from});
            db.execSQL("UPDATE notes SET hosp=? WHERE hosp=?" + own, new Object[]{to, from});
            db.setTransactionSuccessful();
            moved = true;
            return null;
        } finally {
            db.endTransaction();
            // the roster changed, so every day cached from it is stale: removeHospital says so and a move is the same
            // kind of write (the caches were left holding the days of the record that had just been emptied)
            if (moved) DataLayer.clearCaches();
        }
        } finally { gate.unlock(); }
    }

    /**
     * Deletes every shift row (work, off and leave, both layers) and every note of one hospital, in one transaction.
     * A rest day and a plain leave day are the day's own state, stored against record 0 and not against a hospital -
     * the same rule leaveDates() already states - so record 0 loses its work rows only. Deleting by the hospital
     * column alone took every rest and every plain leave day in the file with it (the external review of 54006797).
     */
    void removeHospital(int h) {
        gate.lock();
        try {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            String own = h == 0 ? " AND kind<>3" : "";
            db.delete("notes", "hosp=?" + own, new String[]{"" + h});
            db.delete("shifts", "hosp=?" + own, new String[]{"" + h});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        DataLayer.clearCaches();
        } finally { gate.unlock(); }
    }

    /** Every date of the actual roster that carries the leave mark, plain leave or a shift taken as leave (C-5): one per date. */
    List<String> leaveDates(int year) { gate.lock(); try { return leaveDates(year, null); } finally { gate.unlock(); } }

    /**
     * The leave dates of one roster, in the actual layer. A leave on a shift belongs to the hospital it was taken
     * from, so two rosters' leaves were counted together and a leave taken in a roster he is not looking at raised the
     * balance of the one he is (the sealed plan, PATCH 3.6). A plain leave day names no hospital and belongs to the
     * day itself, so it is always kept. {@code hosps} null means every record, which is what a migration check wants.
     */
    List<String> leaveDates(int year, java.util.List<Integer> hosps) {
        gate.lock();
        try {
        List<String> r = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT DISTINCT date FROM shifts WHERE layer='d' AND (status&"
                + ShiftStore.ST_LEAVE + ")<>0 AND date LIKE ?");
        java.util.List<String> args = new ArrayList<String>();
        args.add(year + "-%");
        if (hosps != null) {
            StringBuilder in = new StringBuilder();
            for (int h : hosps) {
                if (h < 0 || h >= ShiftStore.MAX_IDS) continue;
                if (in.length() > 0) in.append(',');
                in.append(h);
            }
            // no record at all still keeps the plain leave days: a leave with no hospital is the day's own state
            sql.append(" AND (kind=3 OR hosp IN (").append(in.length() == 0 ? "-1" : in.toString()).append("))");
        }
        sql.append(" ORDER BY date");
        Cursor c = getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        try { while (c.moveToNext()) r.add(c.getString(0)); } finally { c.close(); }
        return r;
        } finally { gate.unlock(); }
    }

    // ---------- transactions for batches ----------
    /**
     * One gate for every call, taken before the database's own lock and held for the whole of a batch. The methods
     * used to hold the object's monitor and then wait for the database, while a batch held the database and then
     * called those same methods: a «جيت» pressed on a notification during a month fill left each one waiting for the
     * other for ever, and the app froze. Every path takes the two in this order now.
     */
    private final java.util.concurrent.locks.ReentrantLock gate = new java.util.concurrent.locks.ReentrantLock();

    void begin() {
        gate.lock();
        boolean ok = false;
        try { getWritableDatabase().beginTransaction(); ok = true; } finally { if (!ok) gate.unlock(); }
    }

    void end(boolean ok) {
        if (!gate.isHeldByCurrentThread()) return;   // an end with no begin
        try {
            SQLiteDatabase d = getWritableDatabase();
            if (d.inTransaction()) { if (ok) d.setTransactionSuccessful(); d.endTransaction(); }
        } finally { gate.unlock(); }
    }

    // ---------- one-time migration from SharedPreferences ----------
    private String meta(SQLiteDatabase db, String k) {
        Cursor c = db.rawQuery("SELECT v FROM meta WHERE k=?", new String[]{k});
        try { return c.moveToFirst() ? c.getString(0) : null; } finally { c.close(); }
    }

    private static boolean isRosterKey(String k) {
        return k.matches("[dr]_" + DAY_RE) || k.matches("n_" + DAY_RE + "_\\d[0-9a-z]") || k.matches("n_r_" + DAY_RE + "_\\d[0-9a-z]");
    }

    /**
     * What a note key names, as {layer, date, kind, hospital}: n_<date>_<kind><hosp> on the roster, and the wish form
     * n_r_<date>_<kind><hosp>. Null for anything else, so a key this does not understand is never written and never
     * counted as migrated.
     */
    static String[] noteKey(String k) {
        if (k == null || !k.startsWith("n_")) return null;
        boolean wish = k.startsWith("n_r_");
        int at = wish ? 4 : 2;
        if (k.length() != at + 13 || k.charAt(at + 10) != '_') return null;
        int hosp = ShiftStore.idOf(k.charAt(at + 12));
        if (hosp < 0) return null;
        return new String[]{wish ? "r" : "d", k.substring(at, at + 10), "" + (k.charAt(at + 11) - '0'), "" + hosp};
    }

    /** True when this note key carries a kind that a later version retired, so it normalises onto another kind. */
    private static boolean retiredNote(String k, SharedPreferences sp) {
        if (k == null || k.length() != 15 || k.charAt(0) != 'n') return false;
        int kd = k.charAt(13) - '0';
        return ShiftStore.normKind(kd) != kd;
    }

    /** A day string with identical repeats folded away, the way the day writer stores it. */
    static String uniq(String v) {
        if (v == null) return "";
        java.util.LinkedHashSet<String> s = new java.util.LinkedHashSet<>();
        for (String p : v.split(",")) if (p.length() > 0) s.add(p);
        // String.join is API 26: on Android 5 to 7 this line was a crash, so it is spelled out
        StringBuilder joined = new StringBuilder();
        for (String x : s) { if (joined.length() > 0) joined.append(','); joined.append(x); }
        return joined.toString();
    }

    /** Test seam: the one-time migration, run on demand so its failure modes can be held by a test. */
    void migrateForTest(Context ctx) { migrate(ctx); }

    private void migrate(Context ctx) {
        SQLiteDatabase db = getWritableDatabase();
        SharedPreferences sp = ctx.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        boolean done = "1".equals(meta(db, "migrated_v1"));
        List<String> keys = new ArrayList<>();
        for (Map.Entry<String, ?> e : sp.getAll().entrySet()) if (isRosterKey(e.getKey()) && e.getValue() instanceof String) keys.add(e.getKey());
        if (done) {
            // leftovers from an interrupted cleanup are stale copies; drop them
            if (!keys.isEmpty()) { SharedPreferences.Editor ed = sp.edit(); for (String k : keys) ed.remove(k); ed.commit(); }
            return;
        }
        db.beginTransaction();
        try {
            // rebuild from scratch so a repeated run can never duplicate rows
            db.delete("shifts", null, null);
            db.delete("notes", null, null);
            // a note on a kind that was retired normalises onto the kind that replaced it. Two such keys can land on
            // one row, so the live kind goes in first and the retired one never overwrites it; the key that loses is
            // left out of the check below instead of failing the whole migration and blocking the app at startup
            java.util.Set<String> collided = new java.util.HashSet<>();
            java.util.List<String> ordered = new java.util.ArrayList<>(keys);
            // List.sort is API 24: Collections.sort does the same job on every version the app runs on
            java.util.Collections.sort(ordered, (x, y) -> Boolean.compare(retiredNote(x, sp), retiredNote(y, sp)));
            for (String k : ordered) {
                String v = sp.getString(k, "");
                if (k.charAt(0) == 'd' || k.charAt(0) == 'r') putDayIn(db, k.substring(0, 1), k.substring(2), v);
                else if (noteKey(k) != null && v.length() > 0) {
                    // a wish note is the same key with an r_ after the n_, and it was never written here: the
                    // migration collected it, skipped it in silence and then deleted it in the cleanup
                    String[] nk = noteKey(k);
                    ContentValues cv = new ContentValues();
                    cv.put("layer", nk[0]); cv.put("date", nk[1]); cv.put("kind", ShiftStore.normKind(Integer.parseInt(nk[2]))); cv.put("hosp", Integer.parseInt(nk[3])); cv.put("note", v);
                    if (db.insertWithOnConflict("notes", null, cv, SQLiteDatabase.CONFLICT_IGNORE) == -1) collided.add(k);
                }
            }
            // verify every old key reads back identically before anything is deleted
            for (String k : keys) {
                String v = sp.getString(k, "");
                if (k.charAt(0) == 'd' || k.charAt(0) == 'r') {
                    String back = getDayIn(db, k.substring(0, 1), k.substring(2));
                    // a day that names the same shift twice is stored as one row with both marks, so the comparison
                    // is against what the writer stores, not against the raw string it read: comparing the raw string
                    // made a real day ("0001,0002") look like a failed migration and stopped the app from starting
                    if (!uniq(storedDay(v)).equals(uniq(back))) throw new IllegalStateException("migration mismatch " + k);
                } else if (noteKey(k) != null && v.length() > 0) {
                    if (collided.contains(k)) continue;
                    String[] nk = noteKey(k);
                    Cursor c = db.rawQuery("SELECT note FROM notes WHERE layer=? AND date=? AND kind=? AND hosp=?", new String[]{nk[0], nk[1], "" + ShiftStore.normKind(Integer.parseInt(nk[2])), nk[3]});
                    try { if (!c.moveToFirst() || !v.equals(c.getString(0))) throw new IllegalStateException("migration mismatch " + k); } finally { c.close(); }
                }
            }
            ContentValues m = new ContentValues(); m.put("k", "migrated_v1"); m.put("v", "1");
            db.insertWithOnConflict("meta", null, m, SQLiteDatabase.CONFLICT_REPLACE);
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        // what moved, counted while it moved, so the app can name it once instead of doing it silently (item 8)
        int days = 0, notes = 0;
        for (String k : keys) if (k.charAt(0) == 'd' || k.charAt(0) == 'r') days++; else notes++;
        sp.edit().putInt("migDays", days).putInt("migNotes", notes).putBoolean("migShown", false).apply();
        // only after the transaction is committed (and verified) are the old copies removed
        if (!keys.isEmpty()) { SharedPreferences.Editor ed = sp.edit(); for (String k : keys) ed.remove(k); ed.commit(); }
    }

    private String getDayIn(SQLiteDatabase db, String layer, String date) {
        Cursor c = db.rawQuery("SELECT kind,hosp,status,nap,makeUp,answered FROM shifts WHERE layer=? AND date=? ORDER BY id", new String[]{layer, date});
        try {
            StringBuilder sb = new StringBuilder();
            while (c.moveToNext()) appendEntry(sb, c.getInt(0), c.getInt(1), c.getInt(2), c.getInt(3), c.getInt(4), c.getInt(5));
            return sb.toString();
        } finally { c.close(); }
    }
}
