package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

/**
 * Pure logic for the ten tools (no Views). Roster reads arrive as day maps (date key -> shifts), so every rule
 * here runs on the JVM. A tool's data is one JSON string in SharedPreferences "shifts"; a corrupt or oversized
 * value reads as empty, and a write that would pass the cap is refused rather than cut.
 */
final class TenStore {
    private TenStore() {}

    static final String PREFS = "shifts";
    static final int CAP = 20000;
    static final String K_HANDOVER = "x_handover", K_DOCS = "x_docs", K_DUTY = "x_duty",
            K_TRAVEL = "x_travel", K_MISSIONS = "x_missions";

    /** Papers ending within this many days are flagged. */
    static final int WARN_DAYS = 30;
    static final long DAY_MS = 86400000L;

    static final int MODE_FREE = 0, MODE_WORK = 1, MODE_NIGHT = 2;
    static final int R_DEDUCT = 0, R_CLASH = 1, R_ABSENT = 2;

    // ---- which shifts count as work ----

    /** A working shift is not an off day and not a leave or absence. */
    static boolean working(int[] s) { return s != null && !ShiftStore.off(s[0]) && !ShiftStore.noWork(s[2]); }

    /** Whether a day has the mode. A day with no entry at all is free; it has no work, nights or otherwise. */
    static boolean dayHas(List<int[]> l, int mode) {
        if (mode == MODE_FREE) {
            if (l == null) return true;
            for (int[] s : l) if (working(s)) return false;
            return true;
        }
        if (l == null) return false;
        for (int[] s : l) {
            if (!working(s)) continue;
            if (mode == MODE_WORK || ShiftStore.nightType(s[0])) return true;
        }
        return false;
    }

    /**
     * Runs of consecutive days (indexes into days, which must be in date order) where the mode holds.
     * Each run is {startIndex, length}; longest first, then earlier first.
     */
    static List<int[]> runs(List<String> days, Map<String, List<int[]>> m, int mode) {
        List<int[]> out = new ArrayList<>();
        int start = -1;
        // days after the last one anybody entered are not days off: they are days not written yet, and counting
        // them turns an empty next month into the longest rest of the year
        int lastEntered = -1;
        if (mode == MODE_FREE) for (int i = 0; i < days.size(); i++) if (m.get(days.get(i)) != null) lastEntered = i;
        for (int i = 0; i <= days.size(); i++) {
            boolean on = i < days.size() && dayHas(m.get(days.get(i)), mode)
                    && (mode != MODE_FREE || i <= lastEntered);
            if (on && start < 0) start = i;
            if (!on && start >= 0) { out.add(new int[]{start, i - start}); start = -1; }
        }
        Collections.sort(out, new Comparator<int[]>() {
            @Override public int compare(int[] x, int[] y) {
                return x[1] != y[1] ? y[1] - x[1] : x[0] - y[0];
            }
        });
        return out;
    }

    /** Day of week (Calendar.SUNDAY..SATURDAY) of a "yyyy-MM-dd" key, or -1. */
    static int weekday(String key) {
        long e = epochDay(key);
        if (e < 0) return -1;
        // 1970-01-01 was a Thursday
        return (int) (((e + 4) % 7 + 7) % 7) + 1;
    }

    /**
     * Per hospital record over one period: [0] Fridays with a working shift there, [1] night-running shifts
     * there (N, X, AC, BC). Index is the record id, 0 to MAX_IDS-1.
     */
    static int[][] fridaysAndNights(List<String> days, Map<String, List<int[]>> m) {
        int[][] out = new int[ShiftStore.MAX_IDS][2];
        for (String d : days) {
            List<int[]> l = m.get(d);
            if (l == null) continue;
            boolean friday = weekday(d) == java.util.Calendar.FRIDAY;
            boolean[] hit = new boolean[ShiftStore.MAX_IDS];
            for (int[] s : l) {
                if (!working(s) || s[1] < 0 || s[1] >= ShiftStore.MAX_IDS) continue;
                if (ShiftStore.nightType(s[0])) out[s[1]][1]++;
                hit[s[1]] = true;
            }
            if (friday) for (int h = 0; h < ShiftStore.MAX_IDS; h++) if (hit[h]) out[h][0]++;
        }
        return out;
    }

    /** True when today's working shifts overlap each other, or yesterday's night runs into them. */
    static boolean clashAt(List<int[]> today, List<int[]> prev) {
        List<int[]> t = new ArrayList<>();
        for (int[] s : today) if (working(s)) t.add(s);
        // ShiftTimes works out the real spans, so AC and BC count as their two parts (A or B, then the night)
        for (int i = 0; i < t.size(); i++)
            for (int j = i + 1; j < t.size(); j++)
                if (ShiftTimes.overlap(t.get(i)[0], 0, t.get(j)[0], 0)) return true;
        if (prev == null) return false;
        for (int[] p : prev) {
            if (!working(p)) continue;
            for (int[] s : t) if (ShiftTimes.overlap(p[0], -1, s[0], 0)) return true;   // yesterday's shift, seen from today
        }
        return false;
    }

    /** A note key as RosterDb.getNotesBetween writes it: "date_kindhosp". */
    static String noteKey(String date, int[] s) { return date + "_" + s[0] + ShiftStore.idChar(s[1]); }

    /**
     * Days that need a look, as {dayIndex, reason} in date order. Reasons: a deduction with no note on that day,
     * two working shifts that overlap in time, and an absence.
     */
    static List<int[]> review(List<String> days, Map<String, List<int[]>> m, Set<String> daysWithNote) {
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < days.size(); i++) {
            String d = days.get(i);
            List<int[]> l = m.get(d);
            if (l == null) continue;
            boolean ded = false, abs = false;
            for (int[] s : l) {
                if (ShiftStore.isAbsent(s[2])) abs = true;
                if (working(s) && ShiftStore.has(s[2], ShiftStore.ST_DEDUCT)
                        && !(daysWithNote != null && daysWithNote.contains(noteKey(d, s)))) ded = true;
            }
            if (ded) out.add(new int[]{i, R_DEDUCT});
            List<int[]> prev = i > 0 ? m.get(days.get(i - 1)) : null;
            if (clashAt(l, prev)) out.add(new int[]{i, R_CLASH});
            if (abs) out.add(new int[]{i, R_ABSENT});
        }
        return out;
    }

    /** The first working shift at a hospital from index fromIdx: {dayIndex, kind}, or null. */
    static int[] nextShift(List<String> days, Map<String, List<int[]>> m, int hosp, int fromIdx) {
        for (int i = Math.max(0, fromIdx); i < days.size(); i++) {
            List<int[]> l = m.get(days.get(i));
            if (l == null) continue;
            for (int[] s : l) if (working(s) && s[1] == hosp) return new int[]{i, s[0]};
        }
        return null;
    }

    // ---- tool helpers ----

    /** Departure minute of day for a shift that starts at startMin and needs travelMin on the road. */
    static int departMin(int startMin, int travelMin) {
        return ((startMin - travelMin) % 1440 + 1440) % 1440;
    }

    /** Keeps the digits (Arabic-Indic too, turned to ASCII) and a leading plus; the dialer gets nothing else. */
    static String dialable(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        String t = raw.trim();
        if (t.startsWith("+")) sb.append('+');
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c >= '٠' && c <= '٩') c = (char) ('0' + (c - '٠'));
            if (c >= '0' && c <= '9') sb.append(c);
        }
        return sb.toString();
    }

    /**
     * A date typed on an Arabic keyboard, written the one form the store compares and sorts. An Arabic-Indic digit
     * is a digit to Integer.parseInt, so «٢٠٢٦-١٢-٢٠» was accepted and stored, and then sorted after «9999-12-31»
     * and filtered out of every list: a mission he could not see or delete. One conversion, before the store.
     */
    static String asciiDate(String s) { return s == null ? "" : Extras.latinDigits(s.trim()); }

    /** True when every character is an ASCII digit or a dash, the only form a stored date may take. */
    private static boolean asciiDateOnly(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '-' && (c < '0' || c > '9')) return false;
        }
        return true;
    }

    /** Day of an "yyyy-MM-dd" key counted from 1970-01-01 in UTC, or -1 when it is not a date. */
    static long epochDay(String key) {
        if (key == null || key.length() != 10 || !asciiDateOnly(key)) return -1;
        try {
            String[] p = key.split("-");
            if (p.length != 3) return -1;
            GregorianCalendar g = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
            g.clear();
            g.setLenient(false);
            g.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
            return g.getTimeInMillis() / DAY_MS;
        } catch (Exception e) {
            return -1;
        }
    }

    /** Whole days from today to the expiry key (negative once it has passed), or Long.MIN_VALUE when unreadable. */
    static long daysLeft(String expiry, String todayKey) {
        long e = epochDay(expiry), t = epochDay(todayKey);
        if (e < 0 || t < 0) return Long.MIN_VALUE;
        return e - t;
    }

    /** A paper is flagged when it has passed or ends within WARN_DAYS. */
    static boolean flagged(long left) { return left != Long.MIN_VALUE && left <= WARN_DAYS; }

    /** Papers as {name, expiry}, the one ending first at the top. Unreadable dates are left out. */
    static List<String[]> sortDocs(JSONArray arr) {
        List<String[]> out = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String e = o.optString("e", "");
            if (epochDay(e) < 0) continue;
            out.add(new String[]{o.optString("n", ""), e});
        }
        Collections.sort(out, new Comparator<String[]>() {
            @Override public int compare(String[] x, String[] y) { return x[1].compareTo(y[1]); }
        });
        return out;
    }

    /** Missions dated inside [from, to] as {date, type index, note}, in date order. Keys are yyyy-MM-dd. */
    static List<String[]> missionsIn(JSONArray arr, String from, String to) {
        List<String[]> out = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String d = o.optString("d", "");
            if (epochDay(d) < 0 || d.compareTo(from) < 0 || d.compareTo(to) > 0) continue;
            out.add(new String[]{d, String.valueOf(o.optInt("t", 0)), o.optString("n", "")});
        }
        Collections.sort(out, new Comparator<String[]>() {
            @Override public int compare(String[] x, String[] y) { return x[0].compareTo(y[0]); }
        });
        return out;
    }

    // ---- storage: one JSON string per tool, capped ----

    /** Reads a stored array. A missing, corrupt or oversized value reads as empty. */
    static JSONArray readArr(String raw) {
        if (raw == null || raw.length() == 0 || raw.length() > CAP) return new JSONArray();
        try {
            return new JSONArray(raw);
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    /** The text to store, or null when it would pass the cap (the caller refuses the save). */
    static String writeArr(JSONArray a) {
        String s = a.toString();
        return s.length() > CAP ? null : s;
    }

    /**
     * True when a stored value is there but cannot be read (not JSON, or past the cap). The screens refuse to
     * save over it, so the stored value is kept for the user to see and fix.
     */
    static boolean damaged(String raw) {
        if (raw == null || raw.length() == 0) return false;
        if (raw.length() > CAP) return true;
        try {
            new JSONTokener(raw).nextValue();
            return false;
        } catch (JSONException e) {
            return true;
        }
    }

    /** Reads a stored object. A missing, corrupt or oversized value reads as empty. */
    static JSONObject readObj(String raw) {
        if (raw == null || raw.length() == 0 || raw.length() > CAP) return new JSONObject();
        try {
            return new JSONObject(raw);
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    static String writeObj(JSONObject o) {
        String s = o.toString();
        return s.length() > CAP ? null : s;
    }
}
