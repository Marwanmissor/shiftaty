package com.marwan.shifts;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure logic for shifts (no Android classes, so it can be unit tested).
 * Encoding of one day's shifts: comma separated "kind,hospital,status" entries, e.g. "01,203".
 * The status field is written as two digits (a bit mask, "01".."63"); an older single digit 1..4
 * is still read and mapped to the old meaning, so every existing roster and backup keeps working.
 */
final class ShiftStore {
    private ShiftStore() {}

    // kinds: 0 day, 1 night, 2 X(24h), 3 off, 5 A, 6 B, 8 AC, 9 BC
    // 4 (leave) and 7 (C) are retired: C is the night shift, and leave is an attendance status on an off day.
    // Their numbers stay reserved so every saved day, backup and pattern keeps its meaning.
    static final int KIND_LEAVE_OLD = 4, KIND_C_OLD = 7;
    /** Hour of the day each kind starts. */
    static final int[] START = {8, 20, 8, 0, 0, 8, 14, 20, 8, 14};
    /** The shipped defaults (ShiftTimes.reset puts them back). */
    static final int[] START_DEF = START.clone();
    /** Hour each kind ends, counted from midnight of the day it starts (32 = 8am next day).
     *  AC is A (8-14) + C (20-8), so it ends at 32 even though it only has 18 working hours. */
    static final int[] END = {20, 32, 32, 0, 0, 14, 20, 32, 32, 32};

    /**
     * The same two tables in minutes past midnight, which is what the rest-gap check, the reminder alarm and the
     * screens actually measure with: a shift he set to start at 07:30 must not be treated as 08:00. ShiftTimes
     * fills both from the editable Settings values; the hour tables above stay in step for the places that print
     * a whole hour. END_MIN can pass 1440 (X ends at 32:00, i.e. 08:00 the next morning).
     */
    static final int[] START_MIN = new int[START.length];
    static final int[] END_MIN = new int[END.length];
    static { for (int k = 0; k < START.length; k++) { START_MIN[k] = START[k] * 60; END_MIN[k] = END[k] * 60; } }

    // ---- attendance status: a bit mask so حضر بدري and مشي تمام can both be set on the same shift ----
    static final int ST_EARLY = 1, ST_LATE = 2, ST_DEDUCT = 4, ST_LEFT = 8, ST_LEAVE = 16, ST_ABSENT = 32;
    /** Every status, in display order. ST_LEFT (مشي تمام, dropped in 4.2.2) is still read but never shown. */
    static final int[] ST_BIT = {ST_EARLY, ST_LATE, ST_DEDUCT, ST_LEAVE, ST_ABSENT};
    /** Only حضر بدري combines, and only with the standing marks it is not exclusive with. */
    static boolean stCombine(int bit) { return bit == ST_EARLY; }
    static boolean has(int st, int bit) { return (st & bit) != 0; }
    /**
     * The one status a shift counts as, as an index into {@link #ST_BIT}: absence, then leave, then late, then
     * deducted, then attended early. -1 when it carries no status at all.
     *
     * One shift counts once. The day sheet offers one status per shift (on time, came early, came late, deducted,
     * leave, absent), so a shift carrying two is a state the app itself cannot produce; older data can still hold
     * one, and it is resolved here at read time rather than rewritten in his records. Two readers used to count the
     * marks separately, which is how the stats card came to say twenty-one events beside thirteen shifts.
     */
    static int statusOf(int st) {
        if (has(st, ST_ABSENT)) return 4;
        if (has(st, ST_LEAVE)) return 3;
        if (has(st, ST_LATE)) return 1;
        if (has(st, ST_DEDUCT)) return 2;
        if (has(st, ST_EARLY)) return 0;
        return -1;
    }
    static boolean any(int st) { return (st & 63) != 0; }
    /** Nothing was worked: leave or absence replaces every attendance mark. */
    static boolean noWork(int st) { return (st & (ST_LEAVE | ST_ABSENT)) != 0; }
    static boolean isLeave(int st) { return has(st, ST_LEAVE); }
    /** A saved shift counts its leave hours (12), not its kind's hours, when the day is leave or the shift is marked إجازة. */
    static boolean countsAsLeave(int kind, int st) { return kind == 4 || isLeave(st); }
    static boolean isAbsent(int st) { return has(st, ST_ABSENT); }

    /** Toggle one status bit, keeping the combine rule: حضر بدري sits alongside the standing marks. */
    static int toggle(int st, int bit) {
        st &= 63;
        if (has(st, bit)) return st & ~bit;
        if (stCombine(bit)) return (st & ~(ST_LATE | ST_DEDUCT | ST_LEFT | ST_LEAVE | ST_ABSENT)) | bit;
        return bit;
    }

    /**
     * A saved per-hospital target. Old versions stored a number of shifts (16, 17), the app now stores hours
     * (192, 204). A value of 31 or less cannot be a real number of hours for a cycle, so it is read as shifts.
     */
    static int targetHours(int stored) { return targetHours(stored, 12); }

    /**
     * The same conversion at the hospital's own unit: a target of five shifts is 60 hours at a twelve-hour hospital
     * and 120 at a twenty-four-hour one. Multiplying every old target by twelve turned a five-shift target at a
     * 24-hour hospital into half of what he had set.
     */
    static int targetHours(int stored, int unit) {
        int u = unit == 18 || unit == 24 ? unit : 12;
        return stored > 0 && stored <= 31 ? stored * u : stored;
    }

    /** True for a type that is no longer offered: the day still reads, it is just not a choice any more. */
    static boolean retired(int k) { return k == KIND_LEAVE_OLD || k == KIND_C_OLD; }

    /** C is the night shift: an old C entry becomes a night. Leave becomes an off day with the leave mark. */
    static int normKind(int k) { return k == KIND_C_OLD ? 1 : (k == KIND_LEAVE_OLD ? 3 : k); }

    /** The status an old entry keeps once its kind is normalised (a leave day keeps being leave). */
    static int normStatus(int kind, int st) { return kind == KIND_LEAVE_OLD ? ((st | ST_LEAVE) & 63) : (st & 63); }

    static boolean off(int k) { return k == 3 || k == KIND_LEAVE_OLD; }
    /** A shift that runs past midnight. Its end is compared in minutes: a shift ending 00:30 is a night shift. */
    static boolean nightType(int k) { return k >= 0 && k < END_MIN.length && !off(k) && END_MIN[k] > 1440; }

    /** ASCII digit only. Character.isDigit() also accepts Arabic-Indic digits, and c - '0' then gives garbage. */
    static boolean dig(char c) { return c >= '0' && c <= '9'; }

    /** Hospital records: 0-9 as today, then a-z, so one character still names one record (36 in all). */
    static final int MAX_IDS = 36;

    /** The record id of one character, or -1 when it is not an id. */
    static int idOf(char c) {
        if (dig(c)) return c - '0';
        if (c >= 'a' && c <= 'z') return 10 + (c - 'a');
        return -1;
    }

    /** The one character that stores a record id: the inverse of idOf. */
    static char idChar(int h) { return h < 10 ? (char) ('0' + h) : (char) ('a' + h - 10); }

    static boolean[] activeOf(String hidsCsv) {
        boolean[] a = new boolean[MAX_IDS];
        for (String x : hidsCsv.split(",")) if (x.length() == 1 && idOf(x.charAt(0)) >= 0) a[idOf(x.charAt(0))] = true;
        return a;
    }

    /** Reads the status field of a whole entry (kind, hospital, then the status digits and any nap token). */
    static int parseStatus(String p) {
        if (p == null || p.length() <= 2) return 0;
        String d = p.substring(2);
        // The status is the digits up to the first thing that is not one. The scan stopped at 'n' only, so a single
        // digit followed by the make-up flag or the answered flag ("1x", "1a") read as no status at all and the day
        // lost the mark he had put on it.
        int cut = d.length();
        for (int i = 0; i < d.length(); i++) {
            char c = d.charAt(i);
            if (c == 'n' || c == 'x' || c == 'a') { cut = i; break; }
        }
        return parseStatusDigits(d.substring(0, cut));
    }

    /** Reads the status digits: one digit is the old single-choice code, two digits are the bit mask. */
    static int parseStatusDigits(String digits) {
        if (digits == null || digits.length() == 0) return 0;
        if (digits.length() == 1) {
            int d = digits.charAt(0) - '0';
            // old code 4 meant "left fine", which 4.2.2 dropped: it reads back as a plain attended shift
            return (d >= 1 && d <= 4 ? (1 << (d - 1)) : 0) & ~ST_LEFT;
        }
        // two digits, and only digits: anything else in the field is a value this build does not understand, and
        // reading it as a number turned "00ab" into a shift that had been attended
        for (int i = 0; i < 2; i++) if (digits.charAt(i) < '0' || digits.charAt(i) > '9') return 0;
        int d = (digits.charAt(0) - '0') * 10 + (digits.charAt(1) - '0');
        return (d & 63) & ~ST_LEFT;
    }

    /** The status field of one entry: empty for none, otherwise always two digits ("04", "16", "32"). */
    static String statusStr(int st) {
        st &= 63;
        return st == 0 ? "" : (st < 10 ? "0" + st : String.valueOf(st));
    }

    private static final boolean[] ALL_HOSP = new boolean[MAX_IDS];
    static { java.util.Arrays.fill(ALL_HOSP, true); }

    /** Every entry of a day string whatever hospital it names: storage and backups must not drop anything. */
    static List<int[]> parseAll(String s) { return parse(s, ALL_HOSP); }

    /** The one canonical spelling of a day string (old single digit statuses become two digits). */
    static String canon(String s) { return encode(parseAll(s)); }

    static List<int[]> parse(String s, boolean[] active) {
        List<int[]> r = new ArrayList<>();
        List<Boolean> remapped = new ArrayList<>();
        if (s == null || s.length() == 0) return r;
        for (String p : s.split(",")) {
            if (p.length() < 2 || !dig(p.charAt(0)) || idOf(p.charAt(1)) < 0) continue;
            int raw = p.charAt(0) - '0', h = idOf(p.charAt(1));
            int nap = parseNap(p);
            boolean deducted = parseLeaveDeducted(p);
            int k = normKind(raw), st = normStatus(raw, parseStatus(p));
            // only the token itself is read here. A row that carries a status is answered too, and answered() is
            // where that is decided: it is a read rule, so no saved row is rewritten to carry a flag it never had
            boolean ans = parseAnswered(p);
            if (!off(k) && !active[h]) continue;
            // C became the night and leave became an off day, so this entry may now name a shift the day already
            // holds. The two were the same shift, so it folds into the one already there and keeps both sets of
            // marks. Two entries that were written as they are stay as they are.
            int same = -1;
            for (int i = 0; i < r.size(); i++) {
                int[] x = r.get(i);
                if (x[0] == k && x[1] == h && (retired(raw) || remapped.get(i))) { same = i; break; }
            }
            if (same >= 0) {
                r.get(same)[2] |= st;
                if (nap >= 0) r.get(same)[3] = nap;
                if (ans) r.set(same, withAnswer(r.get(same), true));
                // the deducted flag rides at the end of an entry, and the fold kept the marks and dropped it: a leave
                // folded into the same shift without the flag counted as a leave he had already used
                if (deducted && !leaveDeducted(r.get(same))) r.set(same, withDeducted(r.get(same)));
                continue;
            }
            int[] e = deducted ? new int[]{k, h, st, nap, LEAVE_DEDUCTED} : new int[]{k, h, st, nap};
            r.add(ans ? withAnswer(e, true) : e);
            remapped.add(retired(raw));
        }
        return r;
    }

    static String encode(List<int[]> l) {
        StringBuilder sb = new StringBuilder();
        for (int[] s : l) {
            if (sb.length() > 0) sb.append(',');
            sb.append(s[0]).append(idChar(s[1]));
            int st = s.length > 2 ? (s[2] & 63) : 0;
            if (st > 0) sb.append(st < 10 ? "0" + st : String.valueOf(st));
            // the nap is the optional fourth token: n0 and n1 are the two halves of the night, and nothing at all
            // means it is off, so a day written by 4.4.3 and older still reads exactly as it did
            int nap = s.length > 3 ? s[3] : -1;
            if (nap >= 0) sb.append('n').append(nap);
            // the leave flag rides on the end of the same entry, so it travels with the day into every backup
            if (s.length > 4 && s[4] == LEAVE_DEDUCTED) sb.append('x');
            // the answer, on the end of the same entry: «في الميعاد» is an answer that leaves no mark, and this is
            // the only thing that tells it apart from a shift nobody touched. Only an entry that actually carries
            // the flag writes it, so a day saved by an older build keeps its exact spelling
            if (s.length > 5 && s[5] == ANSWERED) sb.append('a');
        }
        return sb.toString();
    }

    // ---- the nap («التشفت»): a three hour window inside a night shift, chosen per shift ----
    /** nap 0 is 12 to 3, nap 1 is 3 to 6, -1 is off. */
    static final int NAP_HOURS = 3;

    /** The nap token of one entry, or -1 when it has none. */
    static int parseNap(String p) {
        if (p == null) return -1;
        int n = p.indexOf('n', 2);
        if (n < 0 || n + 1 >= p.length() || !dig(p.charAt(n + 1))) return -1;
        int v = p.charAt(n + 1) - '0';
        return v == 0 || v == 1 ? v : -1;
    }

    static int napOf(int[] s) { return s != null && s.length > 3 ? s[3] : -1; }

    // ---- the leave flag: whether a leave day is counted in the target or has to be made up ----
    /** A leave day he does not have to make up: it is in the target, which is what he chose by default. */
    static final int LEAVE_COUNTED = 0, LEAVE_DEDUCTED = 1;
    /**
     * Whether this entry's leave is deducted from the target. It is written as a trailing x, so a day saved by an
     * older build reads exactly as it did: no x means the leave counts, which is the default he set.
     */
    static int leaveFlagOf(int[] s) { return s != null && s.length > 4 ? s[4] : LEAVE_COUNTED; }
    static boolean leaveDeducted(int[] s) { return leaveFlagOf(s) == LEAVE_DEDUCTED; }
    /** The entry with its leave flag set, keeping everything else on it. */
    static int[] withLeaveFlag(int[] s, int flag) {
        int[] e = new int[]{s[0], s[1], s.length > 2 ? s[2] : 0, s.length > 3 ? s[3] : -1, flag};
        return answered(s) ? withAnswer(e, true) : e;
    }
    static boolean parseLeaveDeducted(String p) { return p != null && p.indexOf('x', 2) >= 0; }

    /** The same entry, marked as leave deducted from the target. */
    static int[] withDeducted(int[] s) {
        int[] o = java.util.Arrays.copyOf(s, Math.max(5, s.length));
        o[4] = LEAVE_DEDUCTED;
        return o;
    }


    // ---- the answer flag: whether he has answered this shift at all ----
    /**
     * «في الميعاد» leaves no mark of its own, so a shift answered that way looked exactly like a shift nobody had
     * touched - and the end-of-month review listed it as unanswered. The flag is written as a trailing a on the same
     * entry, so it travels with the day into every backup. A row that already carries a status was answered before
     * the flag existed, so it reads back as answered without being rewritten.
     */
    static final int ANSWERED = 1;
    /** The flag as it is written on the row itself, with no read-back: what the writer stores. */
    static boolean answerFlag(int[] s) { return s != null && s.length > 5 && s[5] == ANSWERED; }
    /** Whether he has answered the shift: the flag, or any status, which was an answer before the flag existed. */
    static boolean answered(int[] s) {
        if (s == null) return false;
        return answerFlag(s) || (s.length > 2 && (s[2] & 63) != 0);
    }
    static boolean parseAnswered(String p) { return p != null && p.indexOf('a', 2) >= 0; }
    /** The entry with its answer recorded, keeping the status, the nap and the leave flag it already had. */
    static int[] withAnswer(int[] s, boolean on) {
        int k = s[0], h = s[1], st = s.length > 2 ? s[2] : 0, nap = s.length > 3 ? s[3] : -1, flag = leaveFlagOf(s);
        if (on) return new int[]{k, h, st, nap, flag, ANSWERED};
        return flag == LEAVE_DEDUCTED ? new int[]{k, h, st, nap, flag} : new int[]{k, h, st, nap};
    }
    /**
     * A work shift that has begun and that nobody has answered: the screens say «مش متأكد» rather than lighting
     * «في الميعاد». A shift that has not started is never unknown - there is nothing to answer yet.
     */
    static boolean unknown(int[] s, long now, long startMs) {
        return s != null && !off(s[0]) && now >= startMs && !answered(s);
    }

    /** Only a shift that runs into the night has a nap: night, X, AC and BC. Day, A, B and off do not. */
    static boolean napAllowed(int kind) { return nightType(kind); }

    /** Minutes past the shift day's midnight when the nap starts: 12 to 3 is 1440 to 1620, 3 to 6 is 1620 to 1800. */
    static int napStartMin(int nap) { return 1440 + (nap == 1 ? 180 : 0); }

    static int napEndMin(int nap) { return napStartMin(nap) + NAP_HOURS * 60; }

    /** The nap as it is written on a day: the entry with its nap set, or a fresh entry when it has none yet. */
    static int[] withNap(int[] s, int nap) {
        // the leave make-up flag lives in the fifth slot: rebuilding the entry without it turned a deducted leave
        // into a plain one every time he tapped the nap on a night shift
        int[] e = s.length > 4 ? new int[]{s[0], s[1], s.length > 2 ? s[2] : 0, nap, s[4]}
                : new int[]{s[0], s[1], s.length > 2 ? s[2] : 0, nap};
        return answered(s) ? withAnswer(e, true) : e;
    }

    /**
     * True when putting (kind, hosp) on a day that currently holds l would remove something
     * (and with it that shift's attendance status and note). Mirrors DataLayer.putShift:
     * the same shift again changes nothing; off/leave replace everything; a work shift
     * replaces off/leave and any shift of the same hospital.
     */
    static boolean replaces(List<int[]> l, int kind, int hosp) {
        for (int[] x : l) if (x[0] == kind && x[1] == hosp && !off(kind)) return false;
        for (int[] x : l) if (off(kind) || off(x[0]) || x[1] == hosp) return true;
        return false;
    }

    /**
     * Smallest gap (minutes) between two work shifts on the same day, or -1 when fewer than two. A shift he did not
     * work is not a shift: leave and absence are skipped the same way an off day is (the rule restGapMin already
     * keeps), or a day holding a leave plus a shift warned about short rest between a shift and a shift that never
     * happened.
     */
    static int sameDayRestMin(List<int[]> l) {
        int best = -1;
        for (int i = 0; i < l.size(); i++) {
            if (off(l.get(i)[0]) || noWork(l.get(i).length > 2 ? l.get(i)[2] : 0)) continue;
            for (int j = i + 1; j < l.size(); j++) {
                if (off(l.get(j)[0]) || noWork(l.get(j).length > 2 ? l.get(j)[2] : 0)) continue;
                int[] a = l.get(i), b = l.get(j);
                int[] first = START_MIN[a[0]] <= START_MIN[b[0]] ? a : b, second = first == a ? b : a;
                int gap = Math.max(0, START_MIN[second[0]] - END_MIN[first[0]]);
                if (best < 0 || gap < best) best = gap;
            }
        }
        return best;
    }

    /** The same gap in whole hours (rounded down), for the callers that only print a number of hours. */
    static int sameDayRest(List<int[]> l) { int m = sameDayRestMin(l); return m < 0 ? -1 : m / 60; }

    /**
     * Minutes of rest between yesterday's last shift and today's first one, measured with the real clock times,
     * or -1 when either day has no work shift. A shift that runs past midnight is counted from the next morning
     * (its end is already above 1440). Never negative: an overlap is zero rest, not a negative gap.
     */
    static int restGapMin(List<int[]> yesterday, List<int[]> today) {
        int end = -1, start = Integer.MAX_VALUE;
        // a night he did not work is not a night: leave and absence are skipped the same way an off day is, or the
        // gap is measured from a shift that never happened and reads as no rest at all
        for (int[] x : yesterday) if (!off(x[0]) && !noWork(x.length > 2 ? x[2] : 0)) end = Math.max(end, END_MIN[x[0]]);
        for (int[] x : today) if (!off(x[0]) && !noWork(x.length > 2 ? x[2] : 0)) start = Math.min(start, START_MIN[x[0]]);
        if (end < 0 || start == Integer.MAX_VALUE) return -1;
        return Math.max(0, 1440 + start - end);
    }

    /** The same gap in whole hours (rounded down), for the callers that only print a number of hours. */
    static int restGap(List<int[]> yesterday, List<int[]> today) {
        int m = restGapMin(yesterday, today);
        return m < 0 ? -1 : m / 60;
    }
}
