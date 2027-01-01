package com.marwan.shifts;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/**
 * Reads the roster he already wrote and finds the cycle in it: a run of day/night/off that repeats. Nothing here
 * touches Android, the database or the screen, so the arithmetic can be tested on its own.
 *
 * The rule the whole feature rests on: this only ever proposes. It fills days that are empty, never overwrites a
 * shift that exists, and never deletes one.
 */
final class PatternLearn {
    private PatternLearn() {}

    static final int MIN_CYCLE = 2, MAX_CYCLE = 8;
    /** Below this there is not enough roster to call anything a pattern. */
    static final int MIN_DAYS = 45;
    /** A cycle has to explain this much of the roster before it is offered. */
    static final double MIN_MATCH = 0.7;
    /** A slot counts as a kind only when that kind holds this much of the slot. */
    static final double SLOT_CONFIDENCE = 0.7;

    /** One day of the roster as the learner sees it. */
    static final class Day {
        final String key; final int kind, hosp, status;
        Day(String key, int kind, int hosp, int status) { this.key = key; this.kind = kind; this.hosp = hosp; this.status = status; }
        /** A day he actually worked or was scheduled for: leave and absence are not shifts of the pattern. */
        boolean worked() { return !ShiftStore.off(kind) && !ShiftStore.noWork(status); }
    }

    static final class Result {
        boolean ok;
        /** Why it was refused: "days", "months" or "match". Empty when ok. */
        String why = "";
        int cycle, offset;
        int[] slotKind = new int[0], slotHosp = new int[0];
        double match;
        int fill, unsure;
        /** The first day of the target month that lands on the start of the cycle. */
        String start = "";
        int learnedDays;
        /** Days of the window that hold two different shifts: they are not learned, and the sheet never fills them. */
        int mixed;
        /** Day key to {kind, hospital} for the empty days the sheet would write. */
        final LinkedHashMap<String, int[]> fills = new LinkedHashMap<>();
    }

    // ---- small date arithmetic, in UTC so a daylight saving change can never move a day ----
    static Calendar cal(String key) {
        String[] p = key.split("-");
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]));
        return c;
    }

    static String key(Calendar c) {
        int y = c.get(Calendar.YEAR), m = c.get(Calendar.MONTH) + 1, d = c.get(Calendar.DAY_OF_MONTH);
        return y + "-" + (m < 10 ? "0" + m : String.valueOf(m)) + "-" + (d < 10 ? "0" + d : String.valueOf(d));
    }

    static String addDays(String key, int n) {
        Calendar c = cal(key);
        c.add(Calendar.DAY_OF_MONTH, n);
        return key(c);
    }

    static String addMonths(String key, int n) {
        Calendar c = cal(key);
        c.add(Calendar.MONTH, n);
        return key(c);
    }

    /**
     * Number of days from a to b (b - a), counted on the local date in UTC. Dividing the difference in millis by a
     * day is not the number of days across a clock change: the day the clock moves is 23 or 25 hours long, so a gap
     * that crossed it came out one short or one long, and the learner read the wrong distance between two shifts.
     */
    static int daysBetween(String a, String b) {
        return TodayScreen.dayIndex(cal(b)) - TodayScreen.dayIndex(cal(a));
    }

    /** The window the learner reads: the three calendar months before the month being filled. */
    static String[] window(String monthKey) {
        String first = addMonths(monthKey + "-01", -3);
        String last = addDays(monthKey + "-01", -1);
        return new String[]{first, last};
    }

    /**
     * @param days     the roster rows for the window, any order
     * @param monthKey the month being filled, "2026-12"
     * @param empty    the day keys of that month that hold nothing yet (the only days it may propose for)
     */
    static Result learn(List<Day> days, String monthKey, List<String> empty) {
        Result r = new Result();
        String[] w = window(monthKey);
        // A day can hold two shifts at two hospitals, which is allowed. Such a day is not a single slot, so it is
        // kept out of the learning rather than being collapsed to whichever row came last: collapsing it taught the
        // cycle one hospital and then wrote that hospital across the whole month.
        Map<String, Day> byKey = new HashMap<>();
        java.util.HashSet<String> mixed = new java.util.HashSet<>();
        for (Day d : days) {
            if (d == null || d.key == null) continue;
            Day prev = byKey.get(d.key);
            if (prev != null && (prev.kind != d.kind || prev.hosp != d.hosp)) { mixed.add(d.key); byKey.remove(d.key); }
            else if (!mixed.contains(d.key)) byKey.put(d.key, d);
        }
        r.mixed = mixed.size();

        // one index per day of the window, so a slot is a position in time and not a position in a sparse list
        int n = daysBetween(w[0], w[1]) + 1;
        Day[] window = new Day[n];
        int learned = 0;
        for (int i = 0; i < n; i++) {
            window[i] = byKey.get(addDays(w[0], i));
            if (window[i] != null) learned++;
        }
        r.learnedDays = learned;

        List<Integer> work = new ArrayList<>();
        for (int i = 0; i < n; i++) if (window[i] != null && window[i].worked()) work.add(i);
        if (learned < MIN_DAYS || work.size() < MIN_DAYS / 2) { r.why = "days"; return r; }
        if (fullMonths(byKey, w[0], w[1]) < 2) { r.why = "months"; return r; }

        double best = -1;
        int bestL = 0, bestOff = 0, bestLoose = Integer.MAX_VALUE;
        int[] bestKind = null, bestHosp = null;
        for (int L = MIN_CYCLE; L <= MAX_CYCLE; L++) {
            for (int off = 0; off < L; off++) {
                int[] kind = new int[L], hosp = new int[L];
                for (int slot = 0; slot < L; slot++) {
                    // the kind that holds this slot, if one holds it clearly enough
                    int[] kindCount = new int[10], hospCount = new int[DataLayer.MAX_IDS];
                    // Every day the slot holds counts, the ones that hold nothing included: a slot with one shift and
                    // eleven Off days is a rest day that once had a shift on it, not a shift that owns the slot.
                    int inSlotAll = 0;
                    for (int i = 0; i < n; i++) {
                        if (window[i] == null || (i + off) % L != slot) continue;
                        inSlotAll++;
                        if (!window[i].worked()) continue;
                        kindCount[window[i].kind]++;
                        hospCount[window[i].hosp]++;
                    }
                    if (inSlotAll == 0) { kind[slot] = -1; hosp[slot] = -1; continue; }
                    int topKind = -1, topKindN = 0;
                    for (int k = 0; k < 10; k++) if (kindCount[k] > topKindN) { topKindN = kindCount[k]; topKind = k; }
                    if (topKindN < SLOT_CONFIDENCE * inSlotAll) { kind[slot] = -1; hosp[slot] = -1; continue; }
                    int topHosp = -1, topHospN = 0;
                    for (int h = 0; h < DataLayer.MAX_IDS; h++) if (hospCount[h] > topHospN) { topHospN = hospCount[h]; topHosp = h; }
                    kind[slot] = topKind;
                    // The hospital needs the same floor the kind has. A fixed kind with a hospital that changes
                    // half the time gives match 1.0 and a hospital that is right half the time, and the fill
                    // writes a whole month in the wrong one. No hospital it is sure of means no fill for that day.
                    hosp[slot] = topHospN >= SLOT_CONFIDENCE * inSlotAll ? topHosp : -1;
                }
                int matched = 0;
                for (int i : work) {
                    if (window[i].kind != kind[(i + off) % L]) continue;
                    // the hospital counts too, when the pattern claims one: a month that alternates between two
                    // hospitals was scoring a perfect match on the kind alone, and the fill then wrote the whole
                    // month into one of them
                    int h = hosp[(i + off) % L];
                    if (h >= 0 && window[i].hosp != h) continue;
                    matched++;
                }
                // A slot that claims no hospital is a slot the cycle cannot name: it matches any hospital, and the
                // fill skips those days. Folding a four-day cycle that alternates two hospitals to two days leaves
                // every shift slot without a hospital, and that fold tied at one with the real cycle and won on being
                // shorter - so the fill would have written a shift every other day instead. On a tie the cycle that
                // names a hospital for more of its shift slots is the one the roster actually shows.
                int loose = 0;
                for (int k = 0; k < L; k++) if (kind[k] >= 0 && hosp[k] < 0) loose++;
                double ratio = work.isEmpty() ? 0 : matched / (double) work.size();
                boolean better = ratio > best + 1e-9
                        || (Math.abs(ratio - best) < 1e-9 && (loose < bestLoose || (loose == bestLoose && L < bestL)));
                if (better) {
                    best = ratio; bestL = L; bestOff = off; bestKind = kind; bestHosp = hosp; bestLoose = loose;
                }
            }
        }
        if (bestL == 0) { r.why = "match"; return r; }
        r.cycle = bestL; r.offset = bestOff; r.match = best; r.slotKind = bestKind; r.slotHosp = bestHosp;
        if (best < MIN_MATCH) { r.why = "match"; return r; }

        int unsure = 0;
        for (int i : work) if (window[i].kind != bestKind[(i + bestOff) % bestL]) unsure++;
        r.unsure = unsure;
        r.ok = true;

        // what the sheet would write: empty days of the month only, and only where the cycle names a shift
        String monthFirst = monthKey + "-01";
        int base = daysBetween(w[0], monthFirst);        // the month's first day, as an index in the window
        if (empty != null) for (String k : empty) {
            if (k == null || !k.startsWith(monthKey)) continue;
            int i = base + daysBetween(monthFirst, k);
            int slot = ((i + bestOff) % bestL + bestL) % bestL;
            int kind = bestKind[slot], hosp = bestHosp[slot];
            if (kind < 0 || ShiftStore.off(kind) || hosp < 0) continue;
            r.fills.put(k, new int[]{kind, hosp});
            if (r.start.length() == 0) r.start = k;
        }
        r.fill = r.fills.size();
        return r;
    }

    /** How many of the window's calendar months hold at least 15 days of roster: one month is not a pattern. */
    static int fullMonths(Map<String, Day> byKey, String from, String to) {
        Map<String, Integer> per = new HashMap<>();
        for (Map.Entry<String, Day> e : byKey.entrySet()) {
            if (e.getKey().compareTo(from) < 0 || e.getKey().compareTo(to) > 0) continue;
            String m = Prayer.monthOf(e.getKey());
            per.put(m, per.containsKey(m) ? per.get(m) + 1 : 1);
        }
        int full = 0;
        for (int c : per.values()) if (c >= 15) full++;
        return full;
    }
}
