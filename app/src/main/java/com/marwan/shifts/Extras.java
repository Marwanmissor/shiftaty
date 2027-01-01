package com.marwan.shifts;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

class Extras {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    /** The warning card's own open state: a field, so it survives a rebuild of the screen. */
    boolean fatOpen;
    final MainActivity a;
    Extras(MainActivity a) { this.a = a; }

    static final int RED = 0xFFFF5470;

    // ---------- helpers ----------
    static String en(int n) { return String.valueOf(n); }
    static String money(double v) {
        long r = Math.round(v);
        String s = String.valueOf(Math.abs(r)); StringBuilder o = new StringBuilder();
        for (int i = 0; i < s.length(); i++) { if (i > 0 && (s.length() - i) % 3 == 0) o.append(Loc.en ? ',' : '٬'); o.append(s.charAt(i)); }
        return arDigits((r < 0 ? "-" : "") + o);
    }
    /** The other way: Latin digits and a point, for the pages that print Latin digits on every line. */
    static String latinDigits(String s) {
        StringBuilder o = new StringBuilder();
        for (char ch : s.toCharArray()) o.append(ch >= '\u0660' && ch <= '\u0669' ? (char) ('0' + ch - '\u0660') : ch == '\u066B' ? '.' : ch);
        return o.toString();
    }
    static String arDigits(String s) {
        if (Loc.en) return s;
        StringBuilder o = new StringBuilder();
        for (char ch : s.toCharArray()) o.append(ch >= '0' && ch <= '9' ? (char) ('٠' + ch - '0') : ch);
        return o.toString();
    }
    String dlabel(Calendar c) {
        int dow = (c.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        return MainActivity.DAYS[dow] + " " + MainActivity.ar(c.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[c.get(Calendar.MONTH)];
    }
    String dlabelEn(Calendar c) {
        int dow = (c.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        return MainActivity.DAYS[dow] + " " + c.get(Calendar.DAY_OF_MONTH) + " " + MainActivity.MONTHS[c.get(Calendar.MONTH)];
    }
    Calendar parseKey(String k) {
        // noon, not midnight: the app's day walks start here, and a midnight cursor repeats or skips a day on the
        // night the clocks go back, so the week the story drew was a day out
        Calendar c = DataLayer.dayCursor(a.today());
        try { c.set(Integer.parseInt(k.substring(0, 4)), Integer.parseInt(k.substring(5, 7)) - 1, Integer.parseInt(k.substring(8, 10))); } catch (Exception ignored) {}
        return c;
    }
    String periodLabel() {
        Calendar ps = a.periodStart(), pe = a.periodEnd();
        return MainActivity.ar(ps.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[ps.get(Calendar.MONTH)] + MainActivity.arrow() + MainActivity.ar(pe.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[pe.get(Calendar.MONTH)] + " " + MainActivity.ar(pe.get(Calendar.YEAR));
    }
    AlertDialog show(LinearLayout box) {
        AlertDialog d = a.styled(box);
        d.show();
        d.getWindow().setLayout(a.dialogWidth(0.92f), -2);
        return d;
    }
    LinearLayout.LayoutParams top(int dpv) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = a.dp(dpv); return p; }
    TextView line(String t, int size, int color, boolean bold, int padTop) {
        TextView v = a.tv(t, size, color, bold); v.setPadding(0, a.dp(padTop), 0, 0); return v;
    }
    /**
     * One number and its name. The tint says what kind of number it is and nothing else: a count of work is neutral,
     * a day that was not worked is muted, and an absence is amber. The value itself always reads in the ink colour,
     * so ten chips side by side no longer look like five different things.
     */
    LinearLayout chip(String val, String label, int tint) {
        LinearLayout b = new LinearLayout(a); b.setOrientation(LinearLayout.VERTICAL); b.setGravity(Gravity.CENTER);
        b.setBackground(a.box(MainActivity.al(0x1C, tint), MainActivity.al(0x55, tint), sk().m.radiusPill)); b.setPadding(a.dp(4), a.dp(8), a.dp(4), a.dp(8));
        TextView x = a.tv(val, 18, sk().txt, true); x.setGravity(Gravity.CENTER);
        TextView l = a.tv(label, 10, sk().muted, false); l.setGravity(Gravity.CENTER);
        b.addView(x); b.addView(l);
        return b;
    }
    void chips(LinearLayout box, String[][] items, int[] cols) {
        LinearLayout row = null;
        for (int i = 0; i < items.length; i++) {
            if (i % 3 == 0) { row = new LinearLayout(a); box.addView(row, top(6)); }
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); p.setMargins(a.dp(3), 0, a.dp(3), 0);
            row.addView(chip(items[i][0], items[i][1], cols[i % cols.length]), p);
        }
        if (items.length % 3 != 0) for (int i = items.length % 3; i < 3; i++) row.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
    }
    TextView closeBtn(final AlertDialog[] d) {
        TextView t = a.pill(Loc.s(R.string.s23), sk().cyan, true);
        t.setOnClickListener(v -> d[0].dismiss());
        return t;
    }
    void share(java.io.File f, String mime, String title) {
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
        i.setType(mime);
        i.putExtra(android.content.Intent.EXTRA_STREAM, android.net.Uri.parse("content://" + a.getPackageName() + ".files/" + f.getName()));
        i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
        // a phone with nothing that can take an image is rare, not impossible, and backup() and the ics export
        // already guard the same call. An uncaught ActivityNotFoundException here is a crash on a share tap.
        try {
            a.startActivity(android.content.Intent.createChooser(i, title));
        } catch (Throwable t) {
            android.widget.Toast.makeText(a, Loc.s(R.string.share_none), android.widget.Toast.LENGTH_LONG).show();
        }
    }
    java.io.File exportDir() { java.io.File d = new java.io.File(a.getCacheDir(), "export"); d.mkdirs(); return d; }
    void err(Exception e) { new Dlg.Builder(a).setMessage(Loc.s(R.string.s22) + e.getMessage()).setPositiveButton(Loc.s(R.string.s23), null).show(); }

    // ---------- stats ----------
    static class St {
        int workDays, off, leave, absent, dayC, nightC, xC, abC, mixC, fri, sat, streak, shifts;
        /**
         * Shifts per hospital and per kind, [hospital][kind]. The counts above are sums over every hospital, which is
         * how the type line came to say one number for a man who counts each hospital on its own: D, N, X, A, B, AC
         * and BC are seven different shifts and he reads them per place, never added together.
         */
        final int[][] kc = new int[DataLayer.MAX_IDS][10];
        String streakTxt = "";
        double planned, done;
        double[] hh = new double[DataLayer.MAX_IDS], hd = new double[DataLayer.MAX_IDS];
        /**
         * The scheduled hours of shifts marked absent, per record. They stay in hh because a shift on the roster is
         * still on the roster and the target is read against it, but nobody works them, so the earnings estimate
         * takes them back out before it prices anything.
         */
        double[] ha = new double[DataLayer.MAX_IDS];
        /**
         * The hours of shifts taken as leave, per record. They are on the roster and on the target, but nobody
         * worked them, so the estimate takes them out beside the absences: leave was being paid.
         */
        double[] hl = new double[DataLayer.MAX_IDS];
        int[] hcnt = new int[DataLayer.MAX_IDS];
        /** Counts per status, in ShiftStore.ST_BIT order. */
        int[] stc = new int[6];
        List<String[]> lates = new ArrayList<>(), deds = new ArrayList<>(), all = new ArrayList<>();
    }
    /**
     * One hospital's shift types as he reads them: the kinds it actually has, named, in the sheet's own order, with
     * nothing added to another hospital's and no kind folded into another. A hospital with no shifts of its own gets
     * an empty string, and the caller leaves its line out.
     */
    String kindsLine(St s, int h) {
        // one record's own shifts, and nothing else (reviewer H1): a hospital's line used to add its track's shifts,
        // and since the track has a line of its own the two lines counted the same shifts twice - month 10 added up
        // to 22 where the roster holds 16. His decision of 23 Dec is that a track counts apart, so it is apart here
        // too, and every record answers with its own figures.
        int[] k = s.kc[h].clone();
        StringBuilder b = new StringBuilder();
        for (int i : new int[]{1, 0, 2, 5, 6, 8, 9}) {
            if (k[i] <= 0) continue;
            if (b.length() > 0) b.append("  ·  ");
            b.append(MainActivity.KIND_NAME[i]).append(" ").append(MainActivity.ar(k[i]));
        }
        return b.toString();
    }

    St stats() { return stats(0); }
    /**
     * The period totals, remembered until the roster, the hospitals or the period itself change. A screen asks for
     * the same three periods several times while it draws, and each answer is a query and a full walk of the month.
     */
    static final java.util.HashMap<String, St> stCache = new java.util.HashMap<>();
    /** The day the cache was filled for: a new day is a new set of keys, and the old set is of no use to anyone. */
    static String stCacheDay = "";
    static String stKey(MainActivity a, int delta) {
        // the day is part of the key: without it, a screen opened after midnight served yesterday's numbers. The
        // started mask is part of it too: a shift that has begun since the last read changes the figures (the ring,
        // the streak, the type counts), and without it stats opened at 07:50 kept an 08:00 shift as not done until
        // midnight
        return delta + ":" + a.periodOffset + ":" + a.startDay() + ":" + DataLayer.dataVer + ":"
                + MainActivity.key(a.today()) + ":" + begunMask(a);
    }

    /** Which of today's shifts have begun, as a mask: one bit per shift kind, so a shift starting mid-session counts. */
    static int begunMask(MainActivity a) {
        int mask = 0;
        try {
            long now = PeriodAgg.now();
            Calendar todayNoon = DataLayer.dayCursor(a.today());
            for (int[] x : a.shiftsOnL("d_", MainActivity.key(a.today()))) {
                int kd = x[0];
                if (kd < 0 || kd > 30) continue;
                if (PeriodAgg.dayBegun(todayNoon, kd, todayNoon, now)) mask |= 1 << kd;
            }
        } catch (Throwable ignored) { }
        return mask;
    }
    /** Stats of the period that is `delta` periods away from the one on screen (actual roster). */
    St stats(int delta) {
        String ck = stKey(a, delta);
        // the key carries the day, so a new day makes every old entry unreachable: they were kept for ever and the
        // map grew by a period set a day. The whole set goes at midnight.
        synchronized (stCache) {
            String day = MainActivity.key(a.today());
            if (!day.equals(stCacheDay)) { stCache.clear(); stCacheDay = day; }
        }
        synchronized (stCache) { St hit = stCache.get(ck); if (hit != null) return hit; }
        St st = new St();
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset + delta), pe = PeriodCalc.end(ps), td = a.today();
        a.prefetch("d_", ps, pe);
        java.util.Map<String, String> notes = a.db().getNotesBetween(MainActivity.key(ps), MainActivity.key(pe));
        // the period ends on its last day at the hour the period started, so a noon cursor compared to it skipped
        // that last day: the bound is the day, not the instant
        Calendar c = DataLayer.dayCursor(ps), last = DataLayer.dayCursor(pe), runStart = null;   // noon, so a DST night cannot repeat or skip a day
        // the same day-shaped comparison against today: a noon cursor is always after today's own midnight, which
        // made today read as a day still ahead and dropped what he worked today from the earned figure
        Calendar todayNoon = DataLayer.dayCursor(td);
        int run = 0;
        while (!c.after(last)) {
            String k = MainActivity.key(c);
            List<int[]> l = a.shiftsOnL("d_", k);
            boolean work = false;
            // a shift still ahead today is not work he has done: the streak below counts days that hold a begun work
            // shift, and an Off, a leave or an absence on the day is not one of them
            boolean begunDay = workedDay(l, c, todayNoon, PeriodAgg.now());
            if (l.isEmpty()) st.off++;
            for (int[] x : l) {
                int kd = x[0];
                int stt = x.length > 2 ? x[2] : 0;
                boolean leave = ShiftStore.isLeave(stt);   // leave is a mark on an off day now, not a type
                if (kd == 3 && !leave) { st.off++; continue; }
                // the note key carries the hospital the same way the roster file does, one character: "0" to "9"
                // then "a" for 10, so a note on the tenth hospital was looked up as "..._010" and never found
                String nt = notes.get(k + "_" + kd + ShiftStore.idChar(x[1]));
                if (nt == null) nt = "";
                String[] rec = {dlabel(c), a.hospName(x[1]), MainActivity.KIND_NAME[kd], ShiftStore.any(stt) ? MainActivity.stText(stt) : "", nt};
                if (leave) {
                    // a leave day, or a scheduled shift taken as leave: counts the hours of the shift it replaced,
                    // or one shift at that hospital when there was no shift to replace.
                    // A shift taken as leave also stays on that hospital's target (PeriodAgg does the same);
                    // a plain leave day belongs to no hospital.
                    int lh = a.leaveHours(kd, x[1]);
                    st.leave++; st.shifts++; st.planned += lh;
                    if (ShiftStore.any(stt) && !ShiftStore.off(kd)) {
                        st.hh[x[1]] += lh;
                        st.hl[x[1]] += lh;
                        // PeriodAgg counts the shift as well as its hours, so the two agree on the shift count
                        st.hcnt[x[1]]++;
                    }
                    // a leave day counts toward the target but nobody attended it
                    if (ShiftStore.any(stt)) countStatus(st, stt, rec);
                    st.all.add(rec);
                    continue;
                }
                int h = MainActivity.KIND_HOURS[kd];
                st.shifts++;
                st.planned += h; st.hh[x[1]] += h; st.hcnt[x[1]]++;
                if (ShiftStore.isAbsent(stt)) {
                    // scheduled but not worked: keeps its scheduled hours, adds nothing to what he attended
                    st.absent++;
                    st.ha[x[1]] += h;
                } else {
                    work = true;
                    // the same rule as PeriodAgg: a shift counts once it has begun, not once its day has come, or
                    // the stats card and the rings would disagree for the whole of today
                    boolean begun = PeriodAgg.dayBegun(c, kd, todayNoon, PeriodAgg.now());
                    if (begun) { st.done += h; st.hd[x[1]] += h; }
                    // only a shift that has begun is one he worked: a day still ahead, and today's shift before its
                    // start, were counted here, so the type counts included shifts he has not reached yet
                    if (begun) {
                        if (kd >= 0 && kd < 10) st.kc[x[1]][kd]++;
                        if (kd == 0 || kd == 5 || kd == 6) st.dayC++; else if (kd == 1) st.nightC++; else if (kd == 2) st.xC++; else st.mixC++;
                    }
                }
                if (ShiftStore.any(stt)) countStatus(st, stt, rec);
                st.all.add(rec);
            }
            // a day still ahead is not a day he worked: counting it put days he has not reached into the weekend
            // tally and into the streak, which is the one figure on that card he checks against the calendar
            if (work && begunDay) {
                st.workDays++;
                int dw = c.get(Calendar.DAY_OF_WEEK);
                if (dw == Calendar.FRIDAY) st.fri++;
                if (dw == Calendar.SATURDAY) st.sat++;
                run++;
                if (run == 1) runStart = (Calendar) c.clone();
                if (run > st.streak) { st.streak = run; st.streakTxt =Loc.f(R.string.k15, dlabel(runStart), dlabel(c)); }
            } else run = 0;
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        // every edit bumps dataVer and adds an entry, and nothing ever took one out: a few edits on a small phone
        // left a St (with its whole period list) per edit for the life of the process
        synchronized (stCache) {
            if (stCache.size() > 8) stCache.clear();
            stCache.put(ck, st);
        }
        return st;
    }

    /** Counts one shift's status: one status per shift, by the same rule as the stats card and the export. */
    void countStatus(St st, int stt, String[] rec) {
        int q0 = ShiftStore.statusOf(stt);
        if (q0 >= 0) st.stc[q0]++;
        if (ShiftStore.has(stt, ShiftStore.ST_LATE)) st.lates.add(rec);
        if (ShiftStore.has(stt, ShiftStore.ST_DEDUCT)) st.deds.add(rec);
    }

    /**
     * True when a day holds a work shift that has begun: the one thing that makes it a day he worked, for the streak
     * and the weekend tally. An Off day, a leave and an absence are not work, and a shift still ahead today has not
     * begun - the Off entry that used to set this before it was skipped is why a leave day held a streak open.
     */
    static boolean workedDay(List<int[]> day, Calendar c, Calendar todayNoon, long now) {
        if (day == null) return false;
        for (int[] x : day) {
            int kd = x[0], stt = x.length > 2 ? x[2] : 0;
            if (kd == 3 || ShiftStore.off(kd) || ShiftStore.isLeave(stt) || ShiftStore.isAbsent(stt)) continue;
            if (PeriodAgg.dayBegun(c, kd, todayNoon, now)) return true;
        }
        return false;
    }

    /** The numbers of one period (shift types, weekend, streak, hospitals, attendance, change vs last period). */
    /**
     * The scheduled figure, one per hospital in that hospital's own unit. A single number here was the period's
     * entries divided by twelve, which added a twelve hour hospital's shifts to an eighteen hour one's.
     */
    String scheduledUnits(St s) {
        StringBuilder b = new StringBuilder();
        for (int h : a.hids()) {
            if (s.hh[h] <= 0) continue;
            if (b.length() > 0) b.append(" \u00b7 ");
            b.append(a.unitNum(DataLayer.unitsOf(s.hh[h], a.unitOf(h))));
        }
        return b.length() == 0 ? "0" : b.toString();
    }

    // ---------- compare requests vs actual ----------
    String labelOf(int[] x) { return a.shiftLabel(x); }
    /**
     * Which of a day's wishes its actual shifts answer, one actual shift per wish: the match used to be a flag that
     * was never consumed, so two identical wishes on one date were both counted as met by a single worked shift and
     * the comparison could say 100% for a wish he never got.
     */
    static boolean[] wishMatches(List<int[]> wishes, List<int[]> actual) {
        boolean[] out = new boolean[wishes.size()];
        boolean[] used = new boolean[actual.size()];
        for (int w = 0; w < wishes.size(); w++) {
            int[] r = wishes.get(w);
            for (int i = 0; i < actual.size(); i++) {
                if (used[i]) continue;
                int[] x = actual.get(i);
                if (x[0] == r[0] && (MainActivity.off(r[0]) || x[1] == r[1])) { used[i] = true; out[w] = true; break; }
            }
        }
        return out;
    }

    void compareDialog() {
        Calendar ps = a.periodStart(), pe = a.periodEnd();
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.s120), 18, sk().mag, true));
        box.addView(a.tv(periodLabel(), 12, sk().muted, false));
        List<String[]> rows = new ArrayList<>();
        int req = 0, ok = 0, extra = 0; boolean anyActual = false;
        Calendar c = DataLayer.dayCursor(ps), last = DataLayer.dayCursor(pe);
        while (!c.after(last)) {
            String k = MainActivity.key(c);
            List<int[]> rl = a.shiftsOnL("r_", k), al = a.shiftsOnL("d_", k);
            if (!al.isEmpty()) anyActual = true;
            boolean[] answered = wishMatches(rl, al);
            int wi = 0;
            for (int[] r : rl) {
                req++;
                boolean m = answered[wi++];
                StringBuilder ab = new StringBuilder();
                for (int[] x : al) { if (ab.length() > 0) ab.append(" + "); ab.append(labelOf(x)); }
                if (m) ok++;
                rows.add(new String[]{m ? "1" : "0", dlabel(c), labelOf(r), ab.length() > 0 ? ab.toString() : Loc.s(R.string.s121)});
            }
            for (int[] x : al) {
                if (MainActivity.off(x[0])) continue;
                boolean asked = false;
                for (int[] r : rl) if (r[0] == x[0] && r[1] == x[1]) asked = true;
                if (!asked) extra++;
            }
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        if (req == 0) {
            box.addView(line(Loc.s(R.string.s122), 14, sk().amber, false, 12));
        } else if (!anyActual) {
            box.addView(line(Loc.s(R.string.s123) + MainActivity.ar(req) + ")", 14, sk().amber, false, 12));
        } else {
            int pct = Math.round(100f * ok / req);
            chips(box, new String[][]{{MainActivity.ar(ok),Loc.s(R.string.k25)}, {MainActivity.ar(req - ok),Loc.s(R.string.k26)}, {Loc.f(R.string.k27, MainActivity.ar(pct)),Loc.s(R.string.k28)}},
                new int[]{sk().green, RED, sk().cyan});
            if (extra > 0) box.addView(line(Loc.s(R.string.s124) + MainActivity.ar(extra) + Loc.s(R.string.s125), 12, sk().muted, false, 10));
            for (String[] r : rows) {
                boolean good = r[0].equals("1");
                LinearLayout row = new LinearLayout(a); row.setOrientation(LinearLayout.VERTICAL);
                row.setBackground(a.box(MainActivity.al(0x18, good ? sk().green : RED), 0, 10)); row.setPadding(a.dp(10), a.dp(6), a.dp(10), a.dp(6));
                row.addView(a.tv((good ? "✓ " : "✗ ") + r[1], 13, good ? sk().greenTxt : RED, true));
                row.addView(a.tv(Loc.s(R.string.s126) + r[2], 12, sk().txt, false));
                if (!good) row.addView(a.tv(Loc.s(R.string.s127) + r[3], 12, sk().muted, false));
                box.addView(row, top(6));
            }
        }
        final AlertDialog[] d = new AlertDialog[1];
        box.addView(closeBtn(d), top(14));
        d[0] = show(box);
    }

    // ---------- swaps ----------
    org.json.JSONArray swaps() {
        try { return new org.json.JSONArray(a.sp.getString("swaps", "[]")); } catch (Exception e) { return new org.json.JSONArray(); }
    }
    void swapsDialog() {
        final LinearLayout box = a.dialogBox();
        final AlertDialog[] d = new AlertDialog[1];
        d[0] = a.styled(box);
        buildSwaps(box, d, new int[]{0}, new String[]{MainActivity.key(a.today())});
        d[0].show();
        d[0].getWindow().setLayout(a.dialogWidth(0.92f), -2);
        d[0].getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | android.view.WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
    }
    void buildSwaps(final LinearLayout box, final AlertDialog[] d, final int[] dir, final String[] date) {
        box.removeAllViews();
        box.addView(a.tv(Loc.s(R.string.s128), 18, sk().cyan, true));
        final org.json.JSONArray arr = swaps();
        java.util.TreeMap<String, Integer> bal = new java.util.TreeMap<>();
        for (int i = 0; i < arr.length(); i++) {
            org.json.JSONArray e = arr.optJSONArray(i); if (e == null) continue;
            String who = e.optString(2, "").trim();
            if (who.length() == 0) who = "—";
            Integer cur = bal.get(who);
            bal.put(who, (cur == null ? 0 : cur) + (e.optInt(0) == 0 ? 1 : -1));
        }
        for (java.util.Map.Entry<String, Integer> e : bal.entrySet()) {
            int v = e.getValue();
            if (v == 0) continue;
            box.addView(line(v > 0 ? "● " + e.getKey() + Loc.s(R.string.s129) + MainActivity.ar(v) + UiKit.dayWord(v) : Loc.s(R.string.s130) + e.getKey() + Loc.s(R.string.s131) + MainActivity.ar(-v) + UiKit.dayWord(-v), 13, v > 0 ? sk().green : sk().amber, true, 6));
        }
        LinearLayout dr = new LinearLayout(a);
        final TextView p0 = a.pill(Loc.s(R.string.s132), sk().cyan, dir[0] == 0), p1 = a.pill(Loc.s(R.string.s133), sk().mag, dir[0] == 1);
        dr.addView(p0, a.weight()); dr.addView(p1, a.weight());
        box.addView(dr, top(10));
        final EditText who = a.field("", false); who.setHint(Loc.s(R.string.s134)); who.setHintTextColor(sk().muted);
        final EditText note = a.field("", false); note.setHint(Loc.s(R.string.s135)); note.setHintTextColor(sk().muted);
        box.addView(who, top(8)); box.addView(note, top(6));
        Calendar dc = parseKey(date[0]);
        final TextView dt = a.pill(dlabel(dc), sk().cyan, false);
        dt.setOnClickListener(v -> {
            Calendar q = parseKey(date[0]);
            // registered before it is shown: a picker is a window of its own, and the lock closes what Dlg knows about.
            // Untracked, it stayed on screen over the cover exactly as the photo viewer did before 6e1dfe9
            android.app.DatePickerDialog pick = new android.app.DatePickerDialog(a,
                    (vw, y, m, dd) -> { date[0] = MainActivity.key(y, m, dd); dt.setText(dlabel(parseKey(date[0]))); },
                    q.get(Calendar.YEAR), q.get(Calendar.MONTH), q.get(Calendar.DAY_OF_MONTH));
            Dlg.track(pick);
            pick.show();
        });
        box.addView(dt, top(6));
        p0.setOnClickListener(v -> { dir[0] = 0; a.setPillOn(p0, sk().cyan, true); a.setPillOn(p1, sk().mag, false); });
        p1.setOnClickListener(v -> { dir[0] = 1; a.setPillOn(p1, sk().mag, true); a.setPillOn(p0, sk().cyan, false); });
        TextView add = a.tv(Loc.s(R.string.s136), 15, a.btnInk(sk().green), true);
        add.setGravity(Gravity.CENTER); add.setBackground(a.btn(sk().green)); add.setPadding(a.dp(8), a.dp(11), a.dp(8), a.dp(11));
        add.setOnClickListener(v -> {
            String w = who.getText().toString().trim(); if (w.length() > 40) w = w.substring(0, 40);
            String n = note.getText().toString().trim(); if (n.length() > 80) n = n.substring(0, 80);
            if (w.length() == 0) { who.setError(Loc.s(R.string.s137)); return; }
            try {
                org.json.JSONArray e = new org.json.JSONArray(); e.put(dir[0]).put(date[0]).put(w).put(n);
                List<org.json.JSONArray> l = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) if (arr.optJSONArray(i) != null) l.add(arr.optJSONArray(i));
                l.add(e);
                java.util.Collections.sort(l, (x, y) -> x.optString(1).compareTo(y.optString(1)));
                while (l.size() > 300) l.remove(0);
                org.json.JSONArray out = new org.json.JSONArray(); for (org.json.JSONArray z : l) out.put(z);
                a.sp.edit().putString("swaps", out.toString()).apply();
            } catch (Exception ex) { err(ex); return; }
            buildSwaps(box, d, dir, date);
        });
        box.addView(add, top(8));
        box.addView(line(Loc.s(R.string.s138), 12, sk().muted, false, 14));
        if (arr.length() == 0) box.addView(line(Loc.s(R.string.s139), 13, sk().muted, false, 6));
        for (int i = arr.length() - 1; i >= 0; i--) {
            final int fi = i;
            org.json.JSONArray e = arr.optJSONArray(i); if (e == null) continue;
            boolean took = e.optInt(0) == 0;
            LinearLayout row = new LinearLayout(a); row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(a.box(MainActivity.al(0x18, took ? sk().cyan : sk().mag), 0, 10)); row.setPaddingRelative(a.dp(10), a.dp(6), a.dp(6), a.dp(6));
            LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL);
            col.addView(a.tv((took ? Loc.s(R.string.s140) : Loc.s(R.string.s141)) + e.optString(2), 14, took ? sk().cyan : sk().mag, true));
            String sub = dlabel(parseKey(e.optString(1))) + (e.optString(3).length() > 0 ? " • " + e.optString(3) : "");
            col.addView(a.tv(sub, 11, sk().muted, false));
            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
            TextView x = a.tv("✕", 16, RED, true); x.setPadding(a.dp(10), a.dp(4), a.dp(10), a.dp(4));
            x.setGravity(Gravity.CENTER); x.setMinWidth(a.dp(48)); x.setMinHeight(a.dp(48));
            x.setOnClickListener(v -> new Dlg.Builder(a).setMessage(Loc.s(R.string.s142)).setPositiveButton(Loc.s(R.string.s55), (dd, w2) -> {
                try {
                    org.json.JSONArray out = new org.json.JSONArray();
                    for (int q = 0; q < arr.length(); q++) if (q != fi) out.put(arr.get(q));
                    a.sp.edit().putString("swaps", out.toString()).apply();
                } catch (Exception ex) { err(ex); }
                buildSwaps(box, d, dir, date);
            }).setNegativeButton(Loc.s(R.string.s8), null).show());
            row.addView(x);
            box.addView(row, top(6));
        }
        box.addView(closeBtn(d), top(14));
    }

    // ---------- leave ----------
    int leaveUsed(int year, List<String> dates) {
        int n = 0;
        // the roster on screen only: a leave taken in another roster was raising this balance
        for (String k : a.db().leaveDates(year, a.records())) { n++; if (dates != null) dates.add(k); }
        return n;
    }
    int leaveTotal() { return a.sp.getInt("leaveTotal", 0); }
    void leaveDialog() {
        final LinearLayout box = a.dialogBox();
        final AlertDialog[] d = new AlertDialog[1];
        d[0] = a.styled(box);
        buildLeave(box, d, new int[]{a.today().get(Calendar.YEAR)});
        d[0].show();
        d[0].getWindow().setLayout(a.dialogWidth(0.92f), -2);
        d[0].getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | android.view.WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
    }
    void buildLeave(final LinearLayout box, final AlertDialog[] d, final int[] yr) {
        box.removeAllViews();
        box.addView(a.tv(Loc.s(R.string.s143), 18, sk().amberTxt, true));
        LinearLayout nav = new LinearLayout(a); nav.setGravity(Gravity.CENTER_VERTICAL);
        TextView pv = a.tv("‹", 26, sk().cyan, true); pv.setPadding(a.dp(14), 0, a.dp(14), 0);
        TextView nx = a.tv("›", 26, sk().cyan, true); nx.setPadding(a.dp(14), 0, a.dp(14), 0);
        pv.setOnClickListener(v -> { yr[0]--; buildLeave(box, d, yr); });
        nx.setOnClickListener(v -> { yr[0]++; buildLeave(box, d, yr); });
        TextView ylab = a.tv(Loc.s(R.string.s144) + MainActivity.ar(yr[0]), 16, sk().txt, true); ylab.setGravity(Gravity.CENTER);
        nav.addView(pv); nav.addView(ylab, new LinearLayout.LayoutParams(0, -2, 1)); nav.addView(nx);
        box.addView(nav, top(6));
        List<String> dates = new ArrayList<>();
        int used = leaveUsed(yr[0], dates), tot = leaveTotal();
        if (tot > 0) {
            int rem = tot - used;
            chips(box, new String[][]{{MainActivity.ar(tot),Loc.s(R.string.k29)}, {MainActivity.ar(used),Loc.s(R.string.k30)}, {MainActivity.ar(rem), rem < 0 ? Loc.s(R.string.s145) : Loc.s(R.string.s146)}},
                new int[]{sk().cyan, sk().amber, rem < 0 ? RED : sk().green});
            box.addView(a.bar(used, used, tot));
        } else {
            box.addView(line(Loc.s(R.string.s147) + MainActivity.ar(used) + Loc.s(R.string.s148), 13, sk().muted, false, 8));
        }
        box.addView(line(Loc.s(R.string.s149), 12, sk().muted, false, 10));
        final EditText e = a.field(tot > 0 ? MainActivity.ar(tot) : "", true);
        box.addView(e, a.gap());
        TextView sv = a.pill(Loc.s(R.string.s150), sk().green, true);
        sv.setOnClickListener(v -> {
            // the year's leave allowance: a value that is not a whole number of days is refused, not read as zero,
            // and 0 is still a real answer when he clears the box
            String typedDays = e.getText().toString().trim();
            int t = 0;
            if (!typedDays.isEmpty()) {
                // days, not shifts: the month's fifty-shift ceiling has nothing to do with a year's leave balance
                // zero is a real answer here: typing 0 is how he clears the balance, and the parser that bounds a
                // month's target refuses zero by design
                TargetCount days = TargetCount.parseAllowZero(typedDays, 365);
                if (days == null || days.value() < 0 || days.value() > 365 || days.value() != Math.rint(days.value())) {
                    a.refuse(e, Loc.s(R.string.days_bad));
                    return;
                }
                t = (int) days.value();
            }
            a.sp.edit().putInt("leaveTotal", t).apply();
            a.render();
            buildLeave(box, d, yr);
        });
        box.addView(sv);
        if (!dates.isEmpty()) {
            box.addView(line(Loc.s(R.string.s151), 12, sk().muted, false, 12));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < dates.size(); i++) { if (i > 0) sb.append(" • "); Calendar c = parseKey(dates.get(i)); sb.append(MainActivity.ar(c.get(Calendar.DAY_OF_MONTH))).append(" ").append(MainActivity.MONTHS[c.get(Calendar.MONTH)]); }
            box.addView(line(sb.toString(), 13, sk().txt, false, 4));
        }
        box.addView(closeBtn(d), top(14));
    }

    // ---------- earnings ----------
    double rateOf(String key) { try { return Double.parseDouble(a.sp.getString(key, "").trim()); } catch (Exception e) { return 0; } }
    /**
     * What one shift pays at a hospital: its own rate, or the general one. A track is paid like its hospital, so the
     * lookup walks to the parent — otherwise a track line printed zero beside a hospital that has its own price.
     */
    double perShift(int h) {
        double r = rateOf("rate_" + a.parentOf(h));
        if (r > 0) return r;
        double g = rateOf("rate");
        // the general price is stated for twelve hours, so a hospital whose shift is eighteen pays one and a half
        // of it and one whose shift is twenty-four pays two: the number follows the unit the field names
        return g > 0 ? g * a.unitOf(h) / 12.0 : 0;
    }
    /**
     * The money a period's hours are worth at one hospital: the shifts they make in that hospital's own unit, times
     * its rate. An X at a twelve hour hospital is two shifts and pays two rates.
     */
    double pay(double hours, int h) { return DataLayer.unitsOf(hours, a.unitOf(h)) * perShift(h); }
    /**
     * Whether there is anything to price at all. A period with no contract hospital has no estimate, whatever the
     * general price says: the sheet and the report used to print a row of zeros for money that cannot exist.
     */
    boolean hasRates() {
        // one path: a place is priced when it is paid per shift and something actually pays there, which is the same
        // pair of questions every line and the total below ask. It used to walk to the parent in one branch and not
        // in the other, so a track could make this answer disagree with the lines it guards.
        for (int h : a.hospitals()) if (a.paidPerShift(h) && perShift(h) > 0) return true;
        return false;
    }
    /**
     * One record's hours: the hospital's own, or a track's own. A hospital and its second track count apart (his
     * decision, 23 Dec), so nothing is folded in here; the surfaces print one row per record instead.
     */
    double hoursAt(St s, int h) { return s.hh[h]; }
    /** One record's hours with the shifts marked absent taken out: what the estimate's lines may price. */
    double earnableAt(St s, int h) { return earnableRecord(s, h); }
    /**
     * One record's own hours with its absent shifts taken out. The total walks every record it prices, so it must not
     * fold the tracks in as well: a place's figure is earned by the place plus its tracks, not by each of them twice.
     */
    double earnableRecord(St s, int h) { return s.hh[h] - s.ha[h] - s.hl[h]; }
    double[] earn(St s) {
        double plan = 0, done = 0;
        // a hospital on a monthly salary has no shift price, so its shifts stay out of the estimate
        // a shift marked absent is not paid: it is still on the roster and still counts toward the target, but the
        // estimate used to pay for it, which made the card promise money for a shift he had already recorded as lost
        for (int h : a.hids()) { if (!a.paidPerShift(h)) continue; plan += pay(earnableRecord(s, h), h); done += pay(s.hd[h], h); }
        return new double[]{plan, done};
    }
    void earningsDialog() {
        final LinearLayout box = a.dialogBox();
        final AlertDialog[] d = new AlertDialog[1];
        d[0] = a.styled(box);
        buildEarn(box, d);
        d[0].show();
        d[0].getWindow().setLayout(a.dialogWidth(0.92f), -2);
        d[0].getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | android.view.WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
    }
    EditText decField(String v) {
        EditText e = a.field(v, false);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setFilters(new android.text.InputFilter[]{a.numberOnly(e, true)});
        e.setTag("fraction");
        return e;
    }
    void buildEarn(final LinearLayout box, final AlertDialog[] d) {
        box.removeAllViews();
        box.addView(a.tv(Loc.s(R.string.s152), 18, sk().greenTxt, true));
        box.addView(a.tv(Loc.s(R.string.s153), 12, sk().muted, false));
        // the general price is stated at the base unit, and each hospital's own field names that hospital's unit as
        // it stands in Settings this moment: a shift is 12, 18 or 24 hours there, and a price without its unit is
        // a number that means nothing
        box.addView(line(Loc.f(R.string.earn_unit_price, Loc.num(12)), 12, sk().muted, false, 10));
        final EditText g = decField(a.sp.getString("rate", "")); box.addView(g, a.gap());
        box.addView(line(Loc.s(R.string.s157), 12, sk().muted, false, 4));
        final EditText[] he = new EditText[DataLayer.MAX_IDS];
        java.util.List<Integer> paid = new java.util.ArrayList<>(), gov = new java.util.ArrayList<>();
        java.util.List<Integer> priced = new java.util.ArrayList<>();
        // the price field belongs to the hospital, not to a track (reviewer H3, his decision 24 Dec: hide it). A
        // track is paid like its hospital, and perShift already walks to the parent, so a field under a track took a
        // number nothing ever read. The estimate's line stays per record: a track's own shifts are priced, at its
        // hospital's rate, and the lines still add up to the figure above them.
        for (int h : a.records()) {
            // a hospital on a monthly salary gets no price field and no line in the estimate, and it is named
            // below rather than dropped without a word
            if (!a.paidPerShift(h)) { gov.add(h); continue; }
            paid.add(h);
            if (a.isTrack(h)) continue;
            priced.add(h);
            box.addView(line(Loc.f(R.string.earn_hosp_price, a.hospName(h), Loc.num(a.unitOf(h))), 12, a.hospText(h), true, 4));
            he[h] = decField(a.sp.getString("rate_" + h, "")); box.addView(he[h], a.gap());
        }
        for (int h : gov) box.addView(line(Loc.f(R.string.earn_gov_out, a.hospName(h)), 11, sk().muted, false, 4));
        // what the figure is made of, in shifts and never in hours
        box.addView(line(Loc.s(R.string.earn_rule), 11, sk().muted, false, 10));
        // nothing on a per-shift price means nothing to estimate: one line says so rather than a row of zeros
        if (paid.isEmpty()) box.addView(line(Loc.s(R.string.earn_none_paid), 11, sk().muted, false, 10));
        // one button: it saves what is typed and closes the sheet. A second «تمام» that saved nothing read as the
        // same act and threw away whatever had just been typed
        TextView sv = a.pill(Loc.s(R.string.s27), sk().green, true);
        sv.setOnClickListener(v -> {
            // a price that cannot be read is refused on its own box: it used to come back as an empty one, and «حفظ»
            // threw away the price that was already saved
            if (badPrice(g)) return;
            for (int h : priced) if (badPrice(he[h])) return;
            SharedPreferences.Editor ed = a.sp.edit();
            String gv = cleanNum(g.getText().toString());
            boolean cleared = gv.length() == 0;
            if (cleared) ed.remove("rate"); else ed.putString("rate", gv);
            for (int h : priced) {
                String hv = cleanNum(he[h].getText().toString());
                if (hv.length() == 0) { ed.remove("rate_" + h); cleared = true; }
                else ed.putString("rate_" + h, hv);
            }
            ed.apply();
            // a price that is gone takes with it any pay type that was only ever inferred from it
            if (cleared) a.forgetInferredPay();
            if (d[0] != null) d[0].dismiss();
            a.render();
        });
        box.addView(sv, top(4));
        if (!paid.isEmpty() && hasRates()) {
            St s = stats(); double[] e = earn(s);
            box.addView(line(Loc.s(R.string.s158) + periodLabel(), 12, sk().muted, false, 14));
            chips(box, new String[][]{{money(e[0]),Loc.s(R.string.k31)}, {money(e[1]),Loc.s(R.string.k32)}}, new int[]{sk().green, sk().cyan});
            // each paid hospital's roster in its own shifts, times what one shift pays there
            for (int h : paid) box.addView(line("● " + Loc.f(R.string.earn_line, a.hospName(h), a.duAt(earnableAt(s, h), h),
                    arDigits(trim(perShift(h))), money(pay(earnableAt(s, h), h)), Loc.s(R.string.s160)), 13, a.hospText(h), true, 6));
        }
    }
    static String trim(double v) { return v == Math.floor(v) ? String.valueOf((long) v) : String.format(java.util.Locale.US, "%.2f", v); }
    /** Something is typed and it is not a price; zero is how a price is taken away, so it passes. */
    private boolean badPrice(EditText e) {
        String s = e.getText().toString().trim();
        if (s.isEmpty() || parseNum(s) == 0 || cleanNum(s).length() > 0) return false;
        a.refuse(e, Loc.s(R.string.price_bad));
        return true;
    }

    static String cleanNum(String s) {
        double v = parseNum(s);
        if (Double.isNaN(v) || v <= 0 || v > 1000000) return "";
        return trim(v);
    }

    // ---------- calendar (.ics) ----------
    /** Sends this period and the next to the phone's calendar app: one event per worked stretch, all-day events for leave. */
    void icsExport() {
        try {
            Calendar ps = PeriodCalc.start(a.today(), a.startDay(), 0), pe = PeriodCalc.end(PeriodCalc.start(a.today(), a.startDay(), 1));
            a.prefetch("d_", ps, pe);
            String now = new java.text.SimpleDateFormat("yyyyMMdd'T'HHmmss", java.util.Locale.US).format(new java.util.Date());
            Ics.Builder b = new Ics.Builder(Loc.s(R.string.app_name), now);
            Calendar c = DataLayer.dayCursor(ps), last = DataLayer.dayCursor(pe);
            // one all-day leave event per date, as the balance counts it: two shifts on one date both marked leave
            // wrote the same event twice
            java.util.Set<String> leaveDone = new java.util.HashSet<>();
            while (!c.after(last)) {
                String k = MainActivity.key(c);
                for (int[] x : a.shiftsOnL("d_", k)) {
                    int st = x.length > 2 ? x[2] : 0;
                    if (ShiftStore.isLeave(st)) { if (leaveDone.add(k)) b.allDay(k, MainActivity.ST_NAME[3]); continue; }   // leave stays in the calendar
                    if (x[0] == 3 || ShiftStore.isAbsent(st)) continue;
                    String summary = MainActivity.KIND_NAME[x[0]] + " • " + a.hospName(x[1]);
                    String note = a.note(k, x);
                    // the event's own identity travels with it: the shift kind and the hospital, so a re-export
                    // updates the calendar instead of renumbering every later event
                    String id = x[0] + "-" + x[1];
                    for (long[] sp : ShiftTimes.spans(x[0], 0)) b.timed(k, (int) sp[0], (int) sp[1], summary, note, id);
                }
                c.add(Calendar.DAY_OF_MONTH, 1);
            }
            if (b.count() == 0) { Toast.makeText(a, Loc.s(R.string.ics_empty), Toast.LENGTH_LONG).show(); return; }
            java.io.File f = new java.io.File(exportDir(), "roster-calendar.ics");
            java.io.FileOutputStream os = new java.io.FileOutputStream(f);
            os.write(b.build().getBytes("UTF-8")); os.close();
            share(f, "text/calendar", Loc.s(R.string.ics_share));
        } catch (Exception e) { err(e); }
    }

    // ---------- report PDF ----------
    /**
     * Off-device the framework has no PDF writer, so a render test sets this and each page is drawn onto a bitmap
     * instead of a PdfDocument page, through exactly the same drawing calls. Null in the app.
     */
    static java.util.List<Bitmap> pdfShots;
    Bitmap shotPage;
    class Doc {
        final android.graphics.pdf.PdfDocument doc = new android.graphics.pdf.PdfDocument();
        android.graphics.pdf.PdfDocument.Page pg; Canvas cv; float y; int no = 0;
        final float W = 595, H = 842, m = 36;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        void page() {
            if (pg != null) { footer(); doc.finishPage(pg); }
            if (shotPage != null) { pdfShots.add(shotPage); shotPage = null; }
            no++;
            if (pdfShots != null) {
                shotPage = Bitmap.createBitmap(595, 842, Bitmap.Config.ARGB_8888);
                cv = new Canvas(shotPage); cv.drawColor(Color.WHITE); y = m;
                return;
            }
            pg = doc.startPage(new android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, no).create());
            cv = pg.getCanvas(); cv.drawColor(Color.WHITE); y = m;
        }
        void footer() {
            p.setStyle(Paint.Style.FILL); p.setFakeBoldText(false); p.setColor(0xFF9CA3AF); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(8);
            cv.drawText(Loc.s(R.string.s164) + MainActivity.ar(no), W / 2, H - 18, p);
        }
        void ensure(float h) { if (y + h > H - m - 6) page(); }
        void text(String t, float size, int color, boolean bold, Paint.Align al, float gapAfter) {
            ensure(size * 1.4f);
            // the page reads in the app's own direction: every heading used to be right-aligned, so an English
            // report came out right to left with its columns mirrored
            Paint.Align dir = Extras.pageAlign(al);
            p.setStyle(Paint.Style.FILL); p.setFakeBoldText(bold); p.setColor(color); p.setTextAlign(dir);
            float x = dir == Paint.Align.CENTER ? W / 2 : dir == Paint.Align.RIGHT ? W - m : m;
            float s = size; p.setTextSize(s);
            while (p.measureText(t) > W - 2 * m && s > 5) { s -= 0.5f; p.setTextSize(s); }
            cv.drawText(t, x, y + size, p);
            y += size * 1.35f + gapAfter;
        }
        void row(String[] cells, float[] w, float h, int fill, int color, boolean bold) {
            row(cells, w, h, fill, color, bold, 9);
        }
        /** The same row with its own type size: a lone zero at nine points reads as a full stop. */
        void row(String[] cells, float[] w, float h, int fill, int color, boolean bold, float size) {
            ensure(h);
            // the first column sits on the reading edge and the rest follow it, in either language
            float tw = W - 2 * m, x = Loc.rtl ? W - m : m;
            if (fill != 0) { p.setStyle(Paint.Style.FILL); p.setColor(fill); cv.drawRect(m, y, W - m, y + h, p); }
            for (int i = 0; i < cells.length; i++) {
                float cw = tw * w[i];
                p.setStyle(Paint.Style.FILL); p.setFakeBoldText(bold); p.setColor(color);
                p.setTextAlign(i == 0 ? (Loc.rtl ? Paint.Align.RIGHT : Paint.Align.LEFT) : Paint.Align.CENTER);
                float s = size; p.setTextSize(s);
                String t = cells[i] == null ? "" : cells[i];
                while (p.measureText(t) > cw - 8 && s > 5) { s -= 0.5f; p.setTextSize(s); }
                float cx = i == 0 ? (Loc.rtl ? x - 5 : x + 5) : (Loc.rtl ? x - cw / 2 : x + cw / 2);
                cv.drawText(t, cx, y + h / 2 + s * 0.35f, p);
                x += Loc.rtl ? -cw : cw;
            }
            p.setColor(0xFFE5E7EB); p.setStyle(Paint.Style.FILL); cv.drawRect(m, y + h - 0.6f, W - m, y + h, p);
            y += h;
        }
    }

    /**
     * One record's line in the report's hospital table: the roster and the attended out of Attendance, the same two
     * figures the Today card prints, then the base the money is priced on and the money itself.
     */
    String[] pdfHospitalRow(PeriodAgg g, St s, int h, boolean money) {
        Attendance at = Attendance.of(a, g, h);
        double earnable = earnableAt(s, h);
        // roster and attended are already counts of shift units: duNumAt divided them by the hospital's unit a
        // second time, so a month of fifteen shifts printed 1.3 (the third review, item 1)
        String roster = DataLayer.unitNum(at.roster), attended = DataLayer.unitNum(at.attended);
        boolean paid = a.paidPerShift(h);
        return money
                ? new String[]{a.hospName(h), roster, attended, a.duNumAt(earnable, h), paid ? money2(pay(earnable, h)) : "—"}
                : new String[]{a.hospName(h), roster, attended};
    }

    void reportPdf() {
        a.work(() -> reportPdfBuild(), r -> share((java.io.File) r, "application/pdf", Loc.s(R.string.s165)));
    }
    /**
     * The alignment a heading is drawn with: the page reads in the app's own direction, so a heading asked for on the
     * right is drawn on the right in Arabic and on the left in English. One rule for every heading on the report, so
     * no section can be the one that stayed right-aligned in an English page.
     */
    /**
     * Where the report's hospital colour bar starts: centred on the page. It used to start at the text block's edge
     * (W/2 - 60), which put a 300-wide bar ninety points right of centre - lopsided in English, where the text block
     * starts on the left. My call in his absence (24 December, through the main agent); one word from him puts it back.
     */
    static float barLeft(float pageWidth) { return pageWidth / 2 - 150; }

    /** One hospital's slice of that bar, so the bar ends exactly where its key ends. */
    static float barSegment(int hospitals) { return 300f / Math.max(1, hospitals); }

    static Paint.Align pageAlign(Paint.Align al) {
        if (Loc.rtl || al == Paint.Align.CENTER) return al;
        return al == Paint.Align.RIGHT ? Paint.Align.LEFT : Paint.Align.RIGHT;
    }

    java.io.File reportPdfBuild() throws Exception {
        {
            St s = stats();
            Doc D = new Doc(); D.page();
            Calendar ps = a.periodStart();
            String title =Loc.f(R.string.k33, MainActivity.MONTHS[ps.get(Calendar.MONTH)], MainActivity.ar(ps.get(Calendar.YEAR)));
            D.text(title, 22, 0xFF101828, true, Paint.Align.CENTER, 2);
            // the word between the two dates needs its spaces: the arrow carries them and the word does not, so the
            // English page read «1 Decemberto31 December 2026»
            String between = " " + Loc.s(R.string.s166) + " ";
            D.text(periodLabel().replace(MainActivity.arrow(), between).replace("→", between), 10, 0xFF6B7280, false, Paint.Align.CENTER, 8);
            // the bar starts where the page's own text block starts and every segment is the same width: it began
            // at W/2 - 150 and ended at W/2 + 240, so it ran off its own key by sixty pixels (the third review, item 9)
            float bw = barSegment(a.hids().size());
            for (int i = 0; i < a.hids().size(); i++) { D.p.setColor(a.hospColor(a.hids().get(i))); D.p.setStyle(Paint.Style.FILL); D.cv.drawRect(barLeft(D.W) + i * bw, D.y, barLeft(D.W) + (i + 1) * bw, D.y + 3, D.p); }
            // the bar is a key only if it says which hospital each colour is: the report has no cards under it
            D.p.setFakeBoldText(false); D.p.setColor(0xFF374151); D.p.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < a.hids().size(); i++) {
                String nm = a.hospName(a.hids().get(i));
                float fs = 7; D.p.setTextSize(fs);
                while (D.p.measureText(nm) > bw - 4 && fs > 4) { fs -= 0.5f; D.p.setTextSize(fs); }
                D.cv.drawText(nm, barLeft(D.W) + i * bw + bw / 2, D.y + 13, D.p);
            }
            D.y += 24;
            float[] sw = {0.6f, 0.4f};
            D.text(Loc.s(R.string.s167), 13, 0xFF101828, true, Paint.Align.RIGHT, 2);
            // one row per hospital, its own kinds only: the report printed one row summed over every hospital and
            // named it with the four kinds it happened to have slots for, so A and B were counted as D
            boolean anyKinds = false;
            for (int h : a.records()) {
                String kinds = kindsLine(s, h);
                if (kinds.length() == 0) continue;
                D.row(new String[]{a.hospName(h), kinds}, sw, 20, 0, 0xFF111827, false);
                anyKinds = true;
            }
            if (!anyKinds) D.row(new String[]{Loc.s(R.string.k39), MainActivity.ar(0)}, sw, 20, 0, 0xFF111827, false);
            D.row(new String[]{Loc.s(R.string.k40), MainActivity.ar(s.fri) + " / " + MainActivity.ar(s.sat)}, sw, 20, 0, 0xFF111827, false);
            D.row(new String[]{Loc.s(R.string.k41), MainActivity.ar(s.streak)}, sw, 20, 0, 0xFF111827, false);
            D.row(new String[]{Loc.f(R.string.k42, Loc.s(R.string.word_off), Loc.s(R.string.word_leave), Loc.s(R.string.word_absent)), MainActivity.ar(s.off) + " / " + MainActivity.ar(s.leave) + " / " + MainActivity.ar(s.absent)}, sw, 20, 0, 0xFF111827, false);
            D.y += 10;
            boolean money = hasRates();
            D.text(Loc.s(R.string.s110), 13, 0xFF101828, true, Paint.Align.RIGHT, 2);
            // each hospital in its own shift units, roster then attended: no hours (decision 1)
            // «في الروستر» is the roster and «حضرت» is the attended, both from Attendance (reviewer H5): the roster
            // column used to print the money's base, which takes leave and absence out, so a month with one leave
            // printed 12 where Today said 15 for the same roster. The base the money is priced on keeps its own
            // column and its own title.
            String[] hh = money
                    ? new String[]{Loc.s(R.string.k12), Loc.s(R.string.k20), Loc.s(R.string.k44), Loc.s(R.string.k_earnbase), Loc.s(R.string.k45)}
                    : new String[]{Loc.s(R.string.k12), Loc.s(R.string.k20), Loc.s(R.string.k44)};
            float[] hw = money ? new float[]{0.26f, 0.18f, 0.18f, 0.19f, 0.19f} : new float[]{0.40f, 0.30f, 0.30f};
            D.row(hh, hw, 22, 0xFFF3F4F6, 0xFF374151, true);
            double totPlan = 0;
            PeriodAgg gp = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
            // one row per record: a hospital and its second track count apart, each priced on its own line
            for (int h : a.records()) {
                String[] r = pdfHospitalRow(gp, s, h, money);
                D.row(r, hw, 22, a.mix(a.hospColor(h), 0.85f), 0xFF111827, false);
                // the document prices what the card prices: the hours marked absent are not earnable, and the PDF
                // was paying for them while the screen did not, so a month with an absence printed two different
                // money figures for the same month (DeepSeek's finding 1)
                if (a.paidPerShift(h)) totPlan += pay(earnableAt(s, h), h);
            }
            // two hospitals' shifts do not add up into one count, so only the money has a total
            if (money) D.row(new String[]{Loc.s(R.string.k46), "—", "—", "—", money2(totPlan)}, hw, 22, 0xFFF3F4F6, 0xFF111827, true);
            D.y += 10;
            D.text(Loc.s(R.string.s168), 13, 0xFF101828, true, Paint.Align.RIGHT, 2);
            float[] q3 = {1f / 3f, 1f / 3f, 1f / 3f};
            D.row(new String[]{Loc.s(R.string.k47),Loc.s(R.string.k48),Loc.s(R.string.k49)}, q3, 20, 0xFFF3F4F6, 0xFF374151, true);
            D.row(new String[]{MainActivity.ar(s.stc[0]), MainActivity.ar(s.stc[1]), MainActivity.ar(s.stc[2])}, q3, 24, 0, 0xFF111827, true, 11);
            float[] q2 = {0.5f, 0.5f};
            D.row(new String[]{Loc.s(R.string.k51),Loc.s(R.string.k52)}, q2, 20, 0xFFF3F4F6, 0xFF374151, true);
            D.row(new String[]{MainActivity.ar(s.stc[3]), MainActivity.ar(s.stc[4])}, q2, 24, 0, 0xFF111827, true, 11);
            D.y += 10;
            float[] lw = {0.28f, 0.24f, 0.14f, 0.34f};
            D.text(Loc.s(R.string.s169) + MainActivity.ar(s.lates.size()) + ")", 13, 0xFFB45309, true, Paint.Align.RIGHT, 2);
            if (s.lates.isEmpty()) D.text(Loc.s(R.string.s170), 10, 0xFF6B7280, false, Paint.Align.RIGHT, 2);
            else { D.row(new String[]{Loc.s(R.string.k53),Loc.s(R.string.k12),Loc.s(R.string.k54),Loc.s(R.string.k55)}, lw, 20, 0xFFFEF3C7, 0xFF78350F, true); for (String[] r : s.lates) D.row(new String[]{r[0], r[1], r[2], r[4].length() > 0 ? r[4] : Loc.s(R.string.no_time_recorded)}, lw, 20, 0, 0xFF111827, false); }
            D.y += 10;
            D.text(Loc.s(R.string.s171) + MainActivity.ar(s.deds.size()) + ")", 13, 0xFFB91C1C, true, Paint.Align.RIGHT, 2);
            if (s.deds.isEmpty()) D.text(Loc.s(R.string.s172), 10, 0xFF6B7280, false, Paint.Align.RIGHT, 2);
            else { D.row(new String[]{Loc.s(R.string.k53),Loc.s(R.string.k12),Loc.s(R.string.k54),Loc.s(R.string.k56)}, lw, 20, 0xFFFEE2E2, 0xFF7F1D1D, true); for (String[] r : s.deds) D.row(new String[]{r[0], r[1], r[2], r[4]}, lw, 20, 0, 0xFF111827, false); }
            D.y += 10;
            D.ensure(60);
            D.text(Loc.s(R.string.s173), 13, 0xFF101828, true, Paint.Align.RIGHT, 2);
            D.row(new String[]{Loc.s(R.string.k53),Loc.s(R.string.k12),Loc.s(R.string.k54),Loc.s(R.string.k57)}, lw, 20, 0xFFF3F4F6, 0xFF374151, true);
            for (String[] r : s.all) D.row(new String[]{r[0], r[1], r[2], r[3]}, lw, 19, 0, 0xFF111827, false);
            D.footer();
            if (pdfShots != null) { if (shotPage != null) pdfShots.add(shotPage); return null; }
            D.doc.finishPage(D.pg);
            java.io.File f = new java.io.File(exportDir(), "report-" + ps.get(Calendar.YEAR) + "-" + (ps.get(Calendar.MONTH) + 1) + ".pdf");
            java.io.FileOutputStream o = new java.io.FileOutputStream(f); D.doc.writeTo(o); o.close(); D.doc.close();
            return f;
        }
    }
    String money2(double v) { return MainActivity.ar((int) Math.round(v)); }

    // ---------- story ----------
    Calendar weekStart(int off) {
        Calendar c = DataLayer.dayCursor(a.today());
        c.add(Calendar.DAY_OF_MONTH, -((c.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7) + off * 7);
        return c;
    }
    /** The half-scale preview on screen. Held so the last one can be released before the next is drawn. */
    Bitmap storyPrev;
    /** The third pill: the month's roster story instead of a week. Kept here so a rebuild keeps the choice. */
    boolean storyMonth;
    /** The month's roster as a 1080 by 1920 story, drawn by RosterPaint so it matches the page. */
    Bitmap storyMonthBitmap(float scale) {
        Bitmap bm = Bitmap.createBitmap((int) (1080 * scale), (int) (1920 * scale), Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        cv.scale(scale, scale);
        RosterPaint.story(cv, RosterPaint.of(a), new int[]{sk().bg, sk().txt, sk().cyan});
        return bm;
    }

    /**
     * The week's own figures for the story, from the same aggregation the PDF card prints: summing each shift's
     * length was neither the roster count nor what he attended, so one week read 3 where the card said 1 of 4 (R-17).
     *
     * The plan counts the roster it holds and the actual week prints the card's own attended line - and each reads
     * its own layer. The plan story used to aggregate the actual roster, so a picture headed «وضع الخطة» carried
     * the figures of the roster he is living (Gemini, 90).
     */
    String storyWeekLine(int off, boolean req) {
        Calendar ws = weekStart(off), we = (Calendar) ws.clone(); we.add(Calendar.DAY_OF_MONTH, 6);
        PeriodAgg wg = PeriodAgg.of(a, ws, we, a.today(), req ? "r_" : "d_");
        StringBuilder wk = new StringBuilder();
        for (int h : a.records()) {
            Attendance at = Attendance.of(a, wg, h);
            if (!at.hasRoster()) continue;
            if (wk.length() > 0) wk.append(" \u00B7 ");
            wk.append(a.hospNameShort(h)).append(' ')
              .append(req ? DataLayer.shiftsCount(at.roster) : DataLayer.attendedLine(at));
        }
        return Loc.f(R.string.k59, wk.length() > 0 ? wk.toString() : DataLayer.shiftsCount(0)) + " \u00B7 " + Loc.s(req ? R.string.mode_plan : R.string.mode_actual);
    }

    Bitmap storyBitmap(int off, boolean req, float scale) {
        int W = 1080, H = 1920;
        Bitmap bm = Bitmap.createBitmap((int) (W * scale), (int) (H * scale), Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        cv.scale(scale, scale);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        cv.drawColor(sk().bg);
        int[] gc = {sk().cyan, sk().mag, sk().aur3};
        float[][] gp = {{120, 160, 760}, {1000, 900, 700}, {200, 1750, 800}};
        for (int i = 0; i < 3; i++) {
            int c = gc[i] & 0xFFFFFF;
            p.setShader(new android.graphics.RadialGradient(gp[i][0], gp[i][1], gp[i][2], (0x55 << 24) | c, c, android.graphics.Shader.TileMode.CLAMP));
            cv.drawCircle(gp[i][0], gp[i][1], gp[i][2], p);
        }
        p.setShader(null);
        Calendar ws = weekStart(off), we = (Calendar) ws.clone(); we.add(Calendar.DAY_OF_MONTH, 6);
        p.setTextAlign(Paint.Align.CENTER); p.setStyle(Paint.Style.FILL); p.setFakeBoldText(true);
        p.setShader(new android.graphics.LinearGradient(W / 2 - 220, 0, W / 2 + 220, 0, new int[]{sk().cyan, 0xFFB388FF, sk().mag}, null, android.graphics.Shader.TileMode.CLAMP));
        a.fitText(cv, p,Loc.s(R.string.k58), W / 2, 150, 700, 110);
        p.setShader(null);
        p.setColor(sk().txt); p.setFakeBoldText(true);
        a.fitText(cv, p, req ? Loc.s(R.string.s174) : Loc.s(R.string.s175), W / 2, 245, 800, 54);
        p.setColor(sk().muted); p.setFakeBoldText(false);
        a.fitText(cv, p, MainActivity.ar(ws.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[ws.get(Calendar.MONTH)] + MainActivity.arrow() + MainActivity.ar(we.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[we.get(Calendar.MONTH)], W / 2, 315, 800, 38);
        Calendar td = a.today();
        // the day name leads the row in the app's own reading direction: on the right in Arabic, on the left in
        // English, with the shift cards filling the rest
        boolean rtl = Loc.rtl;
        String pf = req ? "r_" : "d_";
        float y0 = 380, rowH = 182, gap = 14;
        for (int i = 0; i < 7; i++) {
            Calendar c = (Calendar) ws.clone(); c.add(Calendar.DAY_OF_MONTH, i);
            List<int[]> l = a.shiftsOnL(pf, MainActivity.key(c));
            boolean isToday = MainActivity.key(c).equals(MainActivity.key(td));
            float top = y0 + i * (rowH + gap);
            RectF r = new RectF(60, top, W - 60, top + rowH);
            p.setStyle(Paint.Style.FILL); p.setColor(MainActivity.al(0xBB, sk().card));
            cv.drawRoundRect(r, 44, 44, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(isToday ? 5 : 2); p.setColor(isToday ? sk().cyan : MainActivity.al(0x44, sk().cyan));
            cv.drawRoundRect(r, 44, 44, p);
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setFakeBoldText(true); p.setColor(isToday ? sk().cyan : sk().txt);
            float dx = rtl ? W - 60 - 130 : 60 + 130;
            a.fitText(cv, p, MainActivity.DAYS[i], dx, top + 68, 230, 52);
            p.setFakeBoldText(false); p.setColor(sk().muted);
            a.fitText(cv, p, MainActivity.ar(c.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[c.get(Calendar.MONTH)], dx, top + 125, 230, 34);
            float ax0 = rtl ? 90 : 60 + 270, ax1 = rtl ? W - 60 - 270 : W - 90;
            int n = l.size();
            if (n == 0) {
                p.setColor(MainActivity.al(0x88, sk().muted)); p.setFakeBoldText(false);
                a.fitText(cv, p, req ? "—" : Loc.s(R.string.s13), (ax0 + ax1) / 2, top + rowH / 2, 200, 50);
            } else {
                boolean horiz = n <= 2;
                for (int q = 0; q < n; q++) {
                    int[] x = l.get(q);
                    // the same rule the export uses, so the picture and the sheet say the same number: the plan
                    // counts a scheduled absence, the actual roster counts what was worked
                    // each hospital in its own shift units; a plain leave day belongs to no hospital (K-7)
                    float cx0, cx1, cy0, cy1;
                    if (horiz) { float cw = (ax1 - ax0 - (n - 1) * 14) / n; cx0 = rtl ? ax1 - q * (cw + 14) - cw : ax0 + q * (cw + 14); cx1 = cx0 + cw; cy0 = top + 28; cy1 = top + rowH - 28; }
                    else { float ch = (rowH - 24 - (n - 1) * 8) / n; cx0 = ax0; cx1 = ax1; cy0 = top + 12 + q * (ch + 8); cy1 = cy0 + ch; }
                    int col = a.sc(x);
                    p.setStyle(Paint.Style.FILL); p.setColor(col);
                    cv.drawRoundRect(new RectF(cx0, cy0, cx1, cy1), 30, 30, p);
                    p.setColor(UiKit.contrast(0xFF0B1020, col) >= UiKit.contrast(Color.WHITE, col) ? 0xFF0B1020 : Color.WHITE); p.setFakeBoldText(true);
                    String t = MainActivity.off(x[0]) ? MainActivity.KIND_NAME[x[0]] : MainActivity.KIND_NAME[x[0]] + " ● " + a.hospName(x[1]);
                    // the story is a picture he forwards: a night he worked and a night he took as leave read the same
                    int stx = x.length > 2 ? x[2] : 0;
                    if (ShiftStore.isLeave(stx)) t += " (" + Loc.s(R.string.word_leave) + ")";
                    else if (ShiftStore.isAbsent(stx)) t += " (" + Loc.s(R.string.word_absent) + ")";
                    a.fitText(cv, p, t, (cx0 + cx1) / 2, (cy0 + cy1) / 2, cx1 - cx0 - 24, horiz ? 40 : 34);
                }
            }
        }
        p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER);
        p.setColor(sk().txt); p.setFakeBoldText(true);
        // the week's own figures, from the same aggregation the PDF card prints: summing each shift's length was
        // neither the roster count nor what he attended, so one week read 3 where the card said 1 of 4 (R-17).
        // The plan counts the roster it holds; the actual week prints the card's own attended line.
        a.fitText(cv, p, storyWeekLine(off, req), W / 2, 1750, 900, 44);
        p.setColor(MainActivity.al(0xAA, sk().muted)); p.setFakeBoldText(false);
        a.fitText(cv, p,Loc.s(R.string.k58), W / 2, 1830, 400, 32);
        return bm;
    }
    void storyDialog() {
        final LinearLayout box = a.dialogBox();
        final AlertDialog[] d = new AlertDialog[1];
        d[0] = a.styled(box);
        buildStory(box, d, new int[]{0}, new boolean[]{false});
        // the preview is a half-size bitmap per rebuild, and nothing released the last one when the sheet closed
        d[0].setOnDismissListener(x -> {
            if (storyPrev != null && !storyPrev.isRecycled()) storyPrev.recycle();
            storyPrev = null;
        });
        d[0].show();
        d[0].getWindow().setLayout(a.dialogWidth(0.92f), -2);
    }
    void buildStory(final LinearLayout box, final AlertDialog[] d, final int[] off, final boolean[] req) {
        box.removeAllViews();
        box.addView(a.tv(Loc.s(R.string.s176), 18, sk().mag, true));
        LinearLayout nav = new LinearLayout(a); nav.setGravity(Gravity.CENTER_VERTICAL);
        TextView pv = a.tv("‹", 28, sk().cyan, true); pv.setPadding(a.dp(16), 0, a.dp(16), 0);
        TextView nx = a.tv("›", 28, sk().cyan, true); nx.setPadding(a.dp(16), 0, a.dp(16), 0);
        pv.setOnClickListener(v -> { off[0]--; buildStory(box, d, off, req); });
        nx.setOnClickListener(v -> { off[0]++; buildStory(box, d, off, req); });
        Calendar ws = weekStart(off[0]), we = (Calendar) ws.clone(); we.add(Calendar.DAY_OF_MONTH, 6);
        TextView lab = a.tv(MainActivity.ar(ws.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[ws.get(Calendar.MONTH)] + MainActivity.arrow() + MainActivity.ar(we.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[we.get(Calendar.MONTH)], 14, sk().txt, true);
        lab.setGravity(Gravity.CENTER);
        nav.addView(pv); nav.addView(lab, new LinearLayout.LayoutParams(0, -2, 1)); nav.addView(nx);
        box.addView(nav, top(4));
        LinearLayout tg = new LinearLayout(a);
        TextView t1 = a.pill(Loc.s(R.string.s3), sk().cyan, !req[0] && !storyMonth), t2 = a.pill(Loc.s(R.string.s177), sk().mag, req[0] && !storyMonth);
        TextView t3 = a.pill(Loc.s(R.string.wire_month_story), sk().green, storyMonth);
        t1.setOnClickListener(v -> { req[0] = false; storyMonth = false; buildStory(box, d, off, req); });
        t2.setOnClickListener(v -> { req[0] = true; storyMonth = false; buildStory(box, d, off, req); });
        // the month story ignores the week arrows: it always draws the period the app is showing
        t3.setOnClickListener(v -> { storyMonth = true; buildStory(box, d, off, req); });
        tg.addView(t1, a.weight()); tg.addView(t2, a.weight()); tg.addView(t3, a.weight());
        box.addView(tg, top(4));
        try {
            // the dialog is rebuilt on every arrow and every toggle: release the preview it replaces, or a few
            // taps leave a handful of half-size bitmaps waiting for the collector
            if (storyPrev != null && !storyPrev.isRecycled()) storyPrev.recycle();
            final boolean sm = storyMonth;
            final Bitmap bm = sm ? storyMonthBitmap(0.5f) : storyBitmap(off[0], req[0], 0.5f);
            storyPrev = bm;
            final int so = off[0]; final boolean sr = req[0];
            ImageView iv = new ImageView(a);
            iv.setImageBitmap(bm); iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            int hpx = (int) (a.getResources().getDisplayMetrics().heightPixels * 0.55f);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, hpx); ip.topMargin = a.dp(8);
            box.addView(iv, ip);
            TextView sh = a.pill(Loc.s(R.string.s178), sk().green, true);
            sh.setOnClickListener(v -> {
                a.work(() -> {
                    Bitmap full = sm ? storyMonthBitmap(1f) : storyBitmap(so, sr, 1f);
                    java.io.File f = new java.io.File(exportDir(), (sm ? "month-story-" : "story-") + MainActivity.key(a.today()) + ".png");
                    java.io.FileOutputStream o = new java.io.FileOutputStream(f); full.compress(Bitmap.CompressFormat.PNG, 100, o); o.close();
                    full.recycle();
                    return f;
                }, r -> share((java.io.File) r, "image/png", Loc.s(R.string.s179)));
            });
            box.addView(sh, top(8));
        } catch (Throwable e) {
            box.addView(line(Loc.s(R.string.s180) + e.getMessage(), 13, RED, false, 8));
        }
        box.addView(closeBtn(d), top(8));
    }

    // ---------- home ----------
    /** Money and leave summaries, shown on the Today screen when they are set up. */
    /** Comparison card: average shifts per cycle, the hospital used most, leave and absence. */
    View compareCard() {
        St s = stats(), pv = stats(-1), p2 = stats(-2);
        int n = 0;
        // counted in shifts, not in hours turned into units: the log beside this card counts shifts, and the two
        // disagreed on the same screen - four shifts there, three here, because an X was two units and an A or a B
        // was half of one
        double[] tot = new double[DataLayer.MAX_IDS];
        // the divisor is each record's own: a cycle used to count for every hospital the moment any hospital had
        // shifts in it, so a place that worked one of two cycles had its total halved - Air Force read 10.5 with 21
        // in this cycle and 17 in the last one, while Sednaoui, working both, read its true average (video 4, item 1)
        int[] cyc = new int[DataLayer.MAX_IDS];
        // a cycle counts when a hospital has shifts in it. It used to count on the period's shift tally, and a plain
        // leave day raises that tally (it counts one shift of the target it covers), so a cycle that was nothing but
        // leave counted as a cycle with shifts and then printed no hospital under the caption: a heading with no
        // figure, and an average pulled down by days he did not work anywhere
        St[] three = {s, pv, p2};
        int only = -1;   // which cycle the figures come from when just one of them carries shifts
        for (int i = 0; i < three.length; i++) {
            St x = three[i];
            double at = 0;
            for (int h : a.hospitals()) {
                at += x.hcnt[h];
                for (int t : a.tracksOf(h)) at += x.hcnt[t];
            }
            if (at <= 0) continue;
            n++;
            only = i;
            // every record, tracks included: a.hids() is every record in the roster, a track among them, and the
            // line below is one per place and adds its track's own total once - so this fills the array the line
            // reads, and the place's figure is the hospital's own plus its track's, counted once
            for (int h : a.hids()) {
                // in the hospital's own units, the way he counts a shift: hours over that hospital's unit, never
                // hours and never a raw shift count - the against-last-period card beside this one counts that way,
                // and the two numbers on one screen have to be the same quantity (his standing rule)
                double u = DataLayer.unitsOf(hoursAt(x, h), a.unitOf(h));
                tot[h] += u;
                if (u > 0) cyc[h]++;
            }
        }
        // a period with no shifts anywhere still has something to say when it holds leave or absence, and nothing at
        // all to say when it does not
        if (n == 0 && s.leave + s.absent == 0) return null;
        LinearLayout c = a.card(0);
        c.addView(a.tv(Loc.s(R.string.cmp_title), 13, sk().muted, true));
        // the average per cycle, each hospital in its own shift units: two hospitals' shifts do not add into one
        // count, and hours are not shown (decision 1)
        // one place per line under the caption, the way the attendance log reads, instead of one run-on line of
        // places and counts
        // the caption says which of the two things the number is: with one cycle that carried shifts there is no
        // average to speak of, and calling four shifts "an average" is a promise the number does not keep
        // Arabic wants the dual at two: «متوسط على مدى دورتين», not «٢ دورات»
        // the caption goes with the figures under it: with no cycle carrying a shift there is no number to head
        // the caption names the cycle the figures come from. At the start of a new cycle this one has no shifts and
        // the previous one does, so the count was one and the previous cycle's figures printed as "this cycle" for
        // the first days of every cycle
        if (n > 0) {
            String cap = n > 2 ? Loc.f(R.string.s303, MainActivity.ar(n))
                    : n == 2 ? Loc.s(R.string.s304)
                    : only == 0 ? Loc.s(R.string.s302)
                    : only == 1 ? Loc.s(R.string.cmp_cycle_prev)
                    : Loc.s(R.string.cmp_cycle_prev2);
            c.addView(a.tv(cap, 12, sk().muted, false));
        }
        // said once for the card, and only when a place worked fewer cycles than the card covers: a thin average is
        // visible rather than silent, and the common case keeps the card as it was
        boolean thin = false;
        for (int h : a.records()) if (tot[h] > 0 && cyc[h] > 0 && cyc[h] < n) thin = true;
        if (thin) {
            TextView note = a.tv(Loc.s(R.string.cmp_thin), 11, sk().muted, false);
            note.setPadding(0, a.dp(4), 0, 0);
            Loc.direction(note);
            c.addView(note);
        }
        for (int h : a.records()) {
            // one line per record, its own figure (reviewer H2): a hospital's line used to add its track's total,
            // which contradicted his decision of 23 Dec that a track counts apart, and printed the track's shifts
            // twice once the track had a line of its own
            double count = tot[h];
            if (count <= 0) continue;
            double div = cyc[h] > 0 ? cyc[h] : 1;   // the cycles this record itself carried shifts in
            // the same name the attendance log above uses: a bare letter under a block that spells the hospital out
            // reads like a different hospital
            TextView pl = a.tv(a.hospName(h) + "  " + a.unitNum(count / div), 13, sk().cyan, true);
            pl.setPadding(0, a.dp(3), 0, 0);
            c.addView(pl);
        }
        // the same figure the workload tiles show: shifts of 12 hours for that hospital, halves included
        int best = -1; double bc = 0;
        for (int h : a.records()) { double at = tot[h]; if (at > bc) { bc = at; best = h; } }
        if (best >= 0) c.addView(cmpRow(Loc.s(R.string.cmp_top), Loc.f(R.string.cmp_top_val, a.hospName(best), a.unitNum(bc)), a.hospText(best)));
        // each count says what it is: a bare "2 / 0" flips its meaning in a right-to-left line
        String la = Loc.f(R.string.cmp_leave_val, MainActivity.ar(s.leave), MainActivity.ar(s.absent));
        if (pv.leave + pv.absent > 0) la += "  " + Loc.f(R.string.cmp_prev_val, MainActivity.ar(pv.leave), MainActivity.ar(pv.absent));
        c.addView(cmpRow(Loc.s(R.string.cmp_leave), la, sk().txt));
        // the calculator is gone: the card states the month, it is not a door to a second set of figures
        return c;
    }

    /** A span of minutes the way a person says it: «ساعتين و٣٠ دقيقة», «٤٥ دقيقة», «ساعة». */
    String clashSpan(int minutes) {
        int h = minutes / 60, m = minutes % 60;
        String hs = h == 0 ? null : h == 1 ? Loc.s(R.string.clash_h1) : h == 2 ? Loc.s(R.string.clash_h2)
                : Loc.f(R.string.clash_hn, Extras.arDigits(String.valueOf(h)));
        String ms = m == 0 ? null : Loc.f(R.string.clash_m, Extras.arDigits(String.valueOf(m)));
        if (hs == null) return ms == null ? Loc.f(R.string.clash_m, Extras.arDigits("0")) : ms;
        return ms == null ? hs : Loc.f(R.string.clash_hm, hs, ms);
    }

    /** One warning in words: who, and how much they overlap or how little is between them. */
    String clashLine(DataLayer.Clash c) {
        String a1 = a.hospName(c.hidA), b1 = a.hospName(c.hidB);
        if (!c.overlaps()) {
            // what happened, in the order it happened, with the days named: a night on one date and a shift at the
            // other hospital on another is a travel warning, not two shifts on one day. The old line said
            // «بين صيدناوي والجوي ٤٥ دقيقة بس», which read as a same-day clash he did not have.
            String days = Loc.f(R.string.clash_gap_days,
                    UiKit.KIND_NAME[c.kindA], a1, dayWord(c.dayA),
                    UiKit.KIND_NAME[c.kindB], b1, dayWord(c.dayB));
            // zero is not «٠ دقيقة بس»: nobody says that, and it is the case he complained about - the night hands
            // over at the minute the other shift starts, so there is no time between them at all
            return days + " " + (c.gap <= 0 ? Loc.s(R.string.clash_gap_zero)
                    : Loc.f(R.string.clash_gap_mins, clashSpan(c.gap)));
        }
        // an overlap is the same day by definition, and it says so plainly
        return Loc.f(R.string.clash_overlap, a1, b1, clashSpan(c.overlap));
    }

    /** «٢١ يناير» from a day key, for a sentence that names the day it means. */
    String dayWord(String key) {
        try {
            String[] p = key.split("-");
            int m = Integer.parseInt(p[1]);
            return MainActivity.ar(Integer.parseInt(p[2])) + " " + MainActivity.MONTHS[m - 1];
        } catch (Throwable t) { return ""; }
    }

    /**
     * The calculator's content, on its own: the dialog fills its sheet with this, and the documentation's
     * screenshot renders the same content over the day screen. A null dialog means nothing to dismiss.
     */
    void calcInto(LinearLayout box, final AlertDialog dlg) {
        box.addView(a.tv(Loc.s(R.string.calc_title), 19, sk().cyan, true));
        // one line per hospital: the roster against that hospital's own target. It used to take a number of leave
        // days and add them to every hospital, and answer «فاضل للتارجت»: a plain leave day belongs to no hospital
        // (K-7), and a count of what is left is not a figure this app gives (rule 1).
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), a.today());
        // one line per record, tracks included (reviewer low list): a hospital and its second track count apart, and a
        // calculator that named only the hospital left the track's own coverage out of the list he came to read
        for (int h : a.records()) {
            Attendance at = Attendance.of(a, g, h);
            TextView nm = a.tv("● " + a.hospName(h), 14, a.hospText(h), true);
            nm.setPadding(0, a.dp(10), 0, 0);
            box.addView(nm);
            box.addView(a.tv(DataLayer.coverageLine(at), 14, DataLayer.coverageColor(at), false));
        }
        box.addView(a.note(Loc.s(R.string.calc_swap_hint)));
        TextView close = a.tv(Loc.s(R.string.s23), 15, a.btnInk(sk().cyan), true);
        close.setGravity(Gravity.CENTER);
        close.setBackground(a.btn(sk().cyan));
        close.setPadding(a.dp(8), a.dp(12), a.dp(8), a.dp(12));
        close.setOnClickListener(v -> { if (dlg != null) dlg.dismiss(); });
        box.addView(close);
    }

    /** A number typed with Arabic-Indic digits or a decimal comma still parses. NaN-safe: bad input is NaN. */
    static double parseNum(String s) {
        StringBuilder o = new StringBuilder();
        for (char ch : s.trim().toCharArray()) {
            if (ch >= '\u0660' && ch <= '\u0669') o.append((char) ('0' + ch - '\u0660'));
            else if (ch >= '\u06F0' && ch <= '\u06F9') o.append((char) ('0' + ch - '\u06F0'));
            else if (ch == '\u066B' || ch == ',') o.append('.');
            else if (ch != '\u066C' && ch != ' ') o.append(ch);
        }
        try { return Double.parseDouble(o.toString()); } catch (Exception e) { return Double.NaN; }
    }

    /**
     * A figure over its caption, never beside it. Side by side, the caption and the figure were laid out in a row
     * whose caption could be squeezed to no width: in English the two printed on top of each other ("A 3 · B 2Average
     * shifts per cycle"), while Arabic happened to have room. Stacked, no font size and no language can make them
     * collide, and the figure keeps the first line it had.
     */
    private View cmpRow(String label, String value, int color) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(0, a.dp(8), 0, 0);
        TextView v = a.tv(value, 14, color, true);
        v.setMaxLines(1);
        r.addView(v);
        TextView c = a.tv(label, 12, sk().muted, false);
        c.setPadding(0, a.dp(2), 0, 0);
        r.addView(c);
        return r;
    }

    void addInfoCards(LinearLayout root) {
        View cmp = compareCard();
        if (cmp != null) root.addView(cmp);
        if (hasRates() && !a.reqMode) {
            St s = stats(); double[] e = earn(s);
            LinearLayout c = a.card(0);
            c.addView(a.tv(Loc.s(R.string.s181), 12, sk().muted, false));
            // the same rule as the comparison rows: the figure on its own line, the caption under it
            LinearLayout r = new LinearLayout(a); r.setOrientation(LinearLayout.VERTICAL); r.setPadding(0, a.dp(6), 0, 0);
            TextView big = a.tv(money(e[0]) + Loc.s(R.string.s160), 24, sk().greenTxt, true);
            big.setMaxLines(1);
            r.addView(big);
            r.addView(a.tv(Loc.s(R.string.s182) + money(e[1]) + Loc.s(R.string.s160), 12, sk().muted, false));
            // what the number is and is not: a figure with no scope reads as what he will be paid
            TextView scope = a.tv(Loc.s(R.string.earn_scope), 11, sk().muted, false);
            scope.setPadding(0, a.dp(4), 0, 0);
            r.addView(scope);
            c.addView(r);
            c.setOnClickListener(v -> earningsDialog()); a.pressFx(c);
            root.addView(c);
        }
        if (leaveTotal() > 0 && !a.reqMode) {
            int yr = a.today().get(Calendar.YEAR);
            int used = leaveUsed(yr, null), rem = leaveTotal() - used;
            LinearLayout c = a.card(0);
            c.addView(a.tv(Loc.s(R.string.s183) + MainActivity.ar(yr) + Loc.s(R.string.s184) + MainActivity.ar(rem) + Loc.s(R.string.s185) + MainActivity.ar(leaveTotal()), 14, rem < 0 ? RED : sk().amberTxt, true));
            c.setOnClickListener(v -> leaveDialog()); a.pressFx(c);
            root.addView(c);
        }
    }

    // ---------- fatigue ----------
    static boolean nightType(int kind) { return ShiftStore.nightType(kind); }
    String dl(Calendar c) { return MainActivity.ar(c.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[c.get(Calendar.MONTH)]; }
    /**
     * The work days the fatigue analysis reads, with the day before the period first so a night that runs into it
     * still counts as a night he worked. Off days and leave are dropped: a day he was not on shift is rest.
     */
    List<List<int[]>> fatigueDays(Calendar ps, Calendar pe) {
        Calendar from = (Calendar) ps.clone(); from.add(Calendar.DAY_OF_MONTH, -1);
        List<List<int[]>> days = new ArrayList<>();
        Calendar c = DataLayer.dayCursor(from), last = DataLayer.dayCursor(pe);
        while (!c.after(last)) {
            List<int[]> l = new ArrayList<>();
            for (int[] x : a.shiftsOnL("d_", MainActivity.key(c)))
                if (!MainActivity.off(x[0]) && !(x.length > 2 && ShiftStore.noWork(x[2]))) l.add(x);
            days.add(l);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return days;
    }

    /** One analysis for the warning card and the rest chip, so the two can never disagree about the same roster. */
    List<Fatigue.Warn> fatigueWarns(Calendar ps, Calendar pe) { return Fatigue.analyze(fatigueDays(ps, pe)); }

    View fatigueCard(Calendar ps, Calendar pe) {
        if (a.reqMode) return null;
        List<String> w = new ArrayList<>();
        Calendar from = (Calendar) ps.clone(); from.add(Calendar.DAY_OF_MONTH, -1);
        List<Calendar> cals = new ArrayList<>();
        Calendar c = DataLayer.dayCursor(from), last = DataLayer.dayCursor(pe);
        while (!c.after(last)) { cals.add((Calendar) c.clone()); c.add(Calendar.DAY_OF_MONTH, 1); }
        for (Fatigue.Warn f : fatigueWarns(ps, pe)) {
            if (f.type == Fatigue.REST && f.from == f.to) w.add(Loc.f(R.string.k200, dl(cals.get(f.from))));   // a warning, no figure (decision 1)
            else if (f.type == Fatigue.REST) w.add(Loc.f(R.string.k201, dl(cals.get(f.from)), dl(cals.get(f.to))));
            else w.add(Loc.f(R.string.k202, MainActivity.ar(f.value), dl(cals.get(f.from)), dl(cals.get(f.to))));
        }
        int clashDays = 0;
        Calendar cc = (Calendar) ps.clone();
        while (!cc.after(pe)) { if (a.clashOn(MainActivity.key(cc))) clashDays++; cc.add(Calendar.DAY_OF_MONTH, 1); }
        if (clashDays > 0) w.add(Loc.s(R.string.clash) + " (" + MainActivity.ar(clashDays) + ")");
        if (w.isEmpty()) return null;
        final LinearLayout card = a.card(sk().amber);
        final TextView head = a.tv("", 14, sk().amberTxt, true);
        head.setMinimumHeight(a.dp(48)); head.setGravity(Gravity.CENTER_VERTICAL);
        final LinearLayout body = new LinearLayout(a); body.setOrientation(LinearLayout.VERTICAL);
        for (String s : w) { TextView t = a.tv("• " + s, 13, sk().txt, false); t.setPadding(0, a.dp(3), 0, a.dp(3)); body.addView(t); }
        final String title =Loc.f(R.string.k62, MainActivity.ar(w.size()));
        head.setText(title + (fatOpen ? "  ▴" : "  ▾"));
        body.setVisibility(fatOpen ? View.VISIBLE : View.GONE);
        head.setOnClickListener(v -> { fatOpen = !fatOpen; body.setVisibility(fatOpen ? View.VISIBLE : View.GONE); head.setText(title + (fatOpen ? "  ▴" : "  ▾")); });
        card.addView(head); card.addView(body);
        return card;
    }

    // ---------- copy ----------
    void copyDialog() {
        final LinearLayout box = a.dialogBox();
        final AlertDialog[] d = new AlertDialog[1];
        d[0] = a.styled(box);
        box.addView(a.tv(Loc.s(R.string.s186), 18, sk().mag, true));
        box.addView(a.tv(Loc.s(R.string.s187) + (a.reqMode ? Loc.s(R.string.s177) : Loc.s(R.string.s3)) + Loc.s(R.string.s188), 12, sk().muted, false));
        Calendar ps = a.periodStart(), pe = a.periodEnd(), td = a.today();
        Calendar ws = (!td.before(ps) && !td.after(pe)) ? (Calendar) td.clone() : (Calendar) ps.clone();
        ws.add(Calendar.DAY_OF_MONTH, -((ws.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7));
        final Calendar src = ws;
        Calendar we = (Calendar) ws.clone(); we.add(Calendar.DAY_OF_MONTH, 6);
        box.addView(a.tv(Loc.s(R.string.s189) + dl(ws) + Loc.s(R.string.s88) + dl(we) + Loc.s(R.string.s190), 13, sk().txt, true), top(12));
        final EditText nEt = a.field(MainActivity.ar(3), true); box.addView(nEt, top(4));
        TextView go1 = a.pill(Loc.s(R.string.s191), sk().cyan, true);
        go1.setOnClickListener(v -> {
            // a length that is not 1..6 is refused with the reason instead of being read as one and drawn as a
            // pattern he never asked for
            TargetCount len = TargetCount.parse(nEt.getText().toString());
            if (len == null || len.value() < 1 || len.value() > 6) { a.refuse(nEt, Loc.s(R.string.len_bad)); return; }
            int n = (int) len.value();
            final int fn = n;
            d[0].dismiss();
            new Dlg.Builder(a).setMessage(Loc.s(R.string.s192) + MainActivity.ar(fn) + Loc.s(R.string.s193))
                .setPositiveButton(Loc.s(R.string.s194), (dd, w) -> copyWeek(src, fn)).setNegativeButton(Loc.s(R.string.s8), null).show();
        });
        box.addView(go1, top(6));
        box.addView(a.tv(Loc.s(R.string.s195), 13, sk().txt, true), top(14));
        TextView go2 = a.pill(Loc.s(R.string.s196), sk().mag, true);
        go2.setOnClickListener(v -> {
            d[0].dismiss();
            new CopyPrev(a).show();
        });
        box.addView(go2, top(6));
        box.addView(closeBtn(d), top(10));
        d[0].show();
        d[0].getWindow().setLayout(a.dialogWidth(0.92f), -2);
        d[0].getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | android.view.WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
    }
    // pairs of (source key, target key); applies and offers undo
    void applyCopy(List<String[]> pairs, String msg) { applyCopy(pairs, null, msg); }

    /**
     * The copy the preview showed: only the hospitals he ticked. The preview filtered them and the apply did not, so
     * ticking one hospital and copying landed every hospital's shifts on the month.
     */
    void applyCopy(List<String[]> pairs, java.util.Set<Integer> hosp, String msg) {
        List<String> touched = new ArrayList<>();
        for (String[] p : pairs) touched.add(p[1]);
        if (touched.isEmpty()) { Toast.makeText(a,Loc.s(R.string.k63), Toast.LENGTH_SHORT).show(); return; }
        final java.util.LinkedHashMap<String, String> snap = a.snapDays(touched);
        final List<String> days = touched;
        // whether every hospital of last month is in the choice: the copy reports the fact and keep() decides what a
        // rest day means for it (the sealed plan item on CopyPrev.keep)
        final boolean everyHospital = hosp != null && !hosp.isEmpty()
                && new java.util.HashSet<>(hosp).containsAll(new CopyPrev(a).hospitalsInPrev());
        a.beginBatch();
        try { for (String[] p : pairs) {
            List<int[]> l = CopyPrev.keep(a.shiftsOn(p[0]), hosp, everyHospital);
            List<int[]> dest = a.shiftsOn(p[1]);
            // the copy writes the shifts it brings and nothing else: a shift on that day at a hospital he did not
            // tick is not part of the copy, so it stays, and so does its note. The whole day used to be replaced,
            // which deleted another hospital's shift and every note on the day from a button he presses casually.
            List<int[]> out = dest;
            for (int[] s : l) out = fillDay(out, s[0], s[1]);
            for (int[] x : dest) if (!copyBrings(out, x)) a.delNote(p[1], x);
            a.saveShifts(p[1], out, false);
        } } catch (RuntimeException bx) { a.batchFail(); throw bx; } finally { a.endBatch(); }
        a.syncOut(); a.render();
        a.showUndo(msg, () -> a.restoreSnap(snap, days));
    }
    /**
     * Fills one day at one hospital, the one rule every way of filling days uses (reviewer H4).
     *
     * A hospital holds one shift a day, so the shift being written replaces whatever that hospital already had on
     * the day. Before this, copying a D onto a day holding an N kept both and the day counted two, and a pattern left
     * an Off day beside the new shift whenever the hospital's id was not 0.
     *
     * A shift he has already answered is a record rather than a plan: it stays, whatever its kind, and the new one is
     * not written over it. A rest day is the day itself, so it clears every hospital on it - except the answers, which
     * are the one thing a fill never deletes.
     */
    static List<int[]> fillDay(List<int[]> dest, int kind, int hosp) {
        List<int[]> out = new ArrayList<>();
        if (ShiftStore.off(kind)) {
            // a rest day is the day itself and clears every hospital on it - but an answer is a record, and the line
            // below says a record stays whatever its kind. Writing the rest over the day deleted attendance he had
            // already marked from a copy, a wish or a quick entry, and took its note with it.
            for (int[] x : dest) if (copyRecorded(x)) out.add(x);
            if (out.isEmpty()) out.add(new int[]{kind, 0, 0});
            return out;
        }
        // a shift he has already said something about is not overwritten by a copy, and the rest of the day still
        // goes in: returning here dropped every entry after it, so a day with an answered shift for one hospital and
        // a shift for another lost the second hospital's shift and its note (Gemini on 03c92bb, 26 December)
        boolean kept = false;
        for (int[] x : dest) {
            // a rest is not a second shift: it goes when the day is filled, whatever hospital the new shift names.
            // It used to stay beside the new shift whenever the hospital's id was not 0, because a rest is stored
            // against hospital 0 and the old test was «is this another hospital's shift».
            if (ShiftStore.off(x[0])) continue;
            if (x[1] != hosp) out.add(x);
            else if (copyRecorded(x)) { out.add(x); kept = true; }
        }
        if (!kept) out.add(new int[]{kind, hosp, 0});
        return out;
    }

    /** True when a list already holds this shift: same kind at the same hospital. */
    static boolean copyBrings(List<int[]> l, int[] x) {
        for (int[] s : l) if (s[0] == x[0] && s[1] == x[1]) return true;
        return false;
    }
    /** A shift he has already said something about: a status, or the answer that leaves no mark. */
    static boolean copyRecorded(int[] s) {
        return s != null && ((s.length > 2 && (s[2] & 63) != 0) || ShiftStore.answerFlag(s));
    }

    // past days of the actual roster hold recorded attendance and deductions: copying never touches them
    boolean locked(Calendar t) { return !a.reqMode && t.before(a.today()); }
    void copyWeek(Calendar src, int n) {
        Calendar pe = a.periodEnd();
        List<String[]> pairs = new ArrayList<>();
        for (int j = 1; j <= n; j++)
            for (int i = 0; i < 7; i++) {
                Calendar s = (Calendar) src.clone(); s.add(Calendar.DAY_OF_MONTH, i);
                Calendar t = (Calendar) s.clone(); t.add(Calendar.DAY_OF_MONTH, 7 * j);
                if (t.after(pe) || locked(t)) continue;
                if (a.shiftsOn(MainActivity.key(s)).isEmpty()) continue;
                pairs.add(new String[]{MainActivity.key(s), MainActivity.key(t)});
            }
        applyCopy(pairs,Loc.f(R.string.k204, MainActivity.ar(pairs.size())));
    }
}
