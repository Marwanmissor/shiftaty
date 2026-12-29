package com.marwan.shifts;

import android.app.AlertDialog;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Small helpers shown on the home screen: attendance chips, forecast, backup reminder, empty period, repeating pattern. */
class Quick {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    final MainActivity a;
    final Extras ex;
    Quick(MainActivity a, Extras ex) { this.a = a; this.ex = ex; }

    static final long DAY_MS = 24L * 3600L * 1000L;
    /** Whether the attendance buttons are unfolded; remembered while the app is open. */
    static boolean attOpen = false;

    // ---------- today's attendance, one tap ----------
    /**
     * Adds the attendance row under each of today's work shifts (actual roster only).
     * حضر بدري and مشي تمام are independent toggles, so both can be on; the rest replace each other.
     * إجازة and غياب sit on their own row: the shift was scheduled but not worked.
     */
    TextView statePill(final Calendar d, final String k, final int kind, final int hosp, int cur, final int q, int size, int minH) {
        final int bit = ShiftStore.ST_BIT[q];
        TextView p = a.pill(MainActivity.ST_NAME[q], MainActivity.ST_COL[q], ShiftStore.has(cur, bit));
        p.setTextSize(size); p.setPadding(a.dp(2), a.dp(6), a.dp(2), a.dp(6)); p.setMinimumHeight(a.dp(minH));
        p.setContentDescription(Loc.s(R.string.s217) + MainActivity.ST_NAME[q]);
        p.setOnClickListener(v -> toggleStatus(d, k, kind, hosp, bit));
        return p;
    }

    /**
     * «في الميعاد»: the answer that clears every mark, written the same way the notification's on-time action writes
     * it. The five answers read the same in the notification and on the screen, and they leave the same row.
     */
    void clearStatus(Calendar d, String k, int kind, int hosp) {
        List<int[]> l = a.shiftsOnL("d_", k);
        for (int i = 0; i < l.size(); i++) {
            int[] x = l.get(i);
            if (x[0] != kind || x[1] != hosp) continue;
            // «في الميعاد» is an answer like the other four, but it leaves no mark: without the answer flag the row
            // was indistinguishable from a shift nobody had touched, and the month review counted it as unanswered
            if ((x.length > 2 ? x[2] : 0) == 0 && ShiftStore.answered(x)) return;   // already answered on time
            int[] e = new int[]{kind, hosp, 0, x.length > 3 ? x[3] : -1, ShiftStore.leaveFlagOf(x)};
            l.set(i, ShiftStore.withAnswer(e, true));
            a.saveShifts(k, l);
            a.render();
            return;
        }
    }

    void toggleStatus(Calendar d, String k, int kind, int hosp, int bit) {
        List<int[]> l = a.shiftsOnL("d_", k);
        for (int i = 0; i < l.size(); i++) {
            int[] x = l.get(i);
            if (x[0] != kind || x[1] != hosp) continue;
            int cur = x.length > 2 ? x[2] : 0;
            int next = ShiftStore.toggle(cur, bit);
            // every tap on an answer records the answer itself, so «حضرت بدري» and then off again still reads as
            // answered rather than as a shift nobody touched
            int[] e = new int[]{kind, hosp, next, x.length > 3 ? x[3] : -1, ShiftStore.leaveFlagOf(x)};
            l.set(i, ShiftStore.withAnswer(e, true));
            a.saveShifts(k, l);
            a.render();
            if (ShiftStore.has(next, ShiftStore.ST_DEDUCT) && !ShiftStore.has(cur, ShiftStore.ST_DEDUCT)) a.noteDialog(d, k, new int[]{kind, hosp, next});
            return;
        }
    }


    // ---------- empty period ----------
    // ---------- backup reminder ----------
    // ---------- repeating pattern ----------
    static final String DEFAULT_PATTERN = "0:0,1:0,-1:0,-1:0";

    String slotText(int kind, int hosp) {
        if (kind == PatternStore.SKIP) return Loc.s(R.string.s230);
        if (ShiftStore.off(kind) || a.hids().size() < 2) return MainActivity.KIND_NAME[kind];
        return MainActivity.KIND_NAME[kind] + "\n" + MainActivity.ar(hosp + 1);
    }

    /** The hospitals in order, each followed by its second track when it has one: the records a shift can be entered with. */
    static List<Integer> hospitalChips(DataLayer a) {
        List<Integer> r = new ArrayList<>();
        for (int h : a.hospitals()) {
            r.add(h);
            if (a.trackOf(h) >= 0) r.add(a.trackOf(h));
        }
        return r;
    }

    void patternDialog() {
        int[][] saved = PatternStore.decode(a.sp.getString("pattern", DEFAULT_PATTERN));
        if (saved == null) saved = PatternStore.decode(DEFAULT_PATTERN);
        final int[] kinds = new int[PatternStore.MAX], hosps = new int[PatternStore.MAX];
        final int[] len = {saved[0].length};
        List<Integer> hs = hospitalChips(a);
        for (int i = 0; i < PatternStore.MAX; i++) {
            kinds[i] = i < len[0] ? saved[0][i] : PatternStore.SKIP;
            hosps[i] = i < len[0] ? saved[1][i] : 0;
            if (!hs.contains(hosps[i])) hosps[i] = hs.isEmpty() ? 0 : hs.get(0);
        }
        final Calendar ps = a.periodStart(), td = a.today();
        final Calendar[] start = {(Calendar) (!a.reqMode && !td.before(ps) && !td.after(a.periodEnd()) ? td : ps).clone()};

        final LinearLayout box = a.dialogBox();
        final AlertDialog dlg = a.styled(box);
        final Runnable[] redraw = new Runnable[1];
        redraw[0] = () -> {
            box.removeAllViews();
            box.addView(a.tv(Loc.s(R.string.s231), 19, sk().cyan, true));
            box.addView(a.tv(Loc.s(R.string.s232), 12, sk().muted, false));
            LinearLayout grid = null;
            for (int i = 0; i < len[0]; i++) {
                if (i % 4 == 0) { grid = new LinearLayout(a); LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2); gl.topMargin = a.dp(8); box.addView(grid, gl); }
                final int fi = i;
                boolean skip = kinds[i] == PatternStore.SKIP;
                int col = skip ? sk().muted : ShiftStore.off(kinds[i]) ? sk().amber : a.hospColor(hosps[i]);
                TextView cell = a.pill(slotText(kinds[i], hosps[i]), col, !skip);
                cell.setMinimumHeight(a.dp(56));
                cell.setContentDescription(Loc.s(R.string.s233) + MainActivity.ar(i + 1) + Loc.s(R.string.s234) + (skip ? Loc.s(R.string.s230) : MainActivity.KIND_NAME[kinds[i]]));
                cell.setOnClickListener(v -> { kinds[fi] = PatternStore.next(kinds[fi]); redraw[0].run(); });
                cell.setOnLongClickListener(v -> {
                    List<Integer> h2 = hospitalChips(a);
                    if (h2.size() < 2 || kinds[fi] == PatternStore.SKIP || ShiftStore.off(kinds[fi])) return true;
                    int pos = h2.indexOf(hosps[fi]);
                    hosps[fi] = h2.get((pos + 1) % h2.size());
                    redraw[0].run();
                    return true;
                });
                grid.addView(cell, a.weight());
            }
            LinearLayout lr = new LinearLayout(a);
            lr.setGravity(Gravity.CENTER_VERTICAL);
            TextView minus = a.pill("−", sk().cyan, false), plus = a.pill("+", sk().cyan, false);
            minus.setOnClickListener(v -> { if (len[0] > 1) { len[0]--; redraw[0].run(); } });
            plus.setOnClickListener(v -> { if (len[0] < PatternStore.MAX) { len[0]++; redraw[0].run(); } });
            minus.setContentDescription(Loc.s(R.string.s235)); plus.setContentDescription(Loc.s(R.string.s236));
            TextView ll = a.tv(Loc.s(R.string.s237) + MainActivity.ar(len[0]) + Loc.s(R.string.s109), 14, sk().txt, true);
            ll.setGravity(Gravity.CENTER);
            lr.addView(minus, new LinearLayout.LayoutParams(a.dp(64), -2));
            lr.addView(ll, new LinearLayout.LayoutParams(0, -2, 1));
            lr.addView(plus, new LinearLayout.LayoutParams(a.dp(64), -2));
            box.addView(lr, top(12));
            TextView sd = a.pill(Loc.s(R.string.s238) + ex.dlabel(start[0]), sk().mag, false);
            sd.setOnClickListener(v -> {
                // a picker is a window of its own: untracked it stayed on screen over the lock's cover, the way the
                // photo viewer did before it was registered (the second review)
                android.app.DatePickerDialog pick = new android.app.DatePickerDialog(a,
                        (dp, y, m, dd) -> { start[0].set(y, m, dd); redraw[0].run(); },
                        start[0].get(Calendar.YEAR), start[0].get(Calendar.MONTH), start[0].get(Calendar.DAY_OF_MONTH));
                Dlg.track(pick);
                pick.show();
            });
            box.addView(sd, top(10));
            box.addView(a.tv(Loc.s(R.string.s239) + MainActivity.ar(PeriodCalc.end(ps).get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[PeriodCalc.end(ps).get(Calendar.MONTH)] + Loc.s(R.string.s240), 11, sk().muted, false), top(6));
            TextView go = a.tv(Loc.s(R.string.s241), 16, a.btnInk(sk().cyan), true);
            go.setGravity(Gravity.CENTER); go.setBackground(a.btn(sk().cyan)); go.setPadding(a.dp(8), a.dp(14), a.dp(8), a.dp(14));
            go.setOnClickListener(v -> { dlg.dismiss(); applyPattern(kinds, hosps, len[0], start[0]); });
            box.addView(go, top(12));
            TextView fill = a.tv(Loc.s(R.string.smart_fill), 14, sk().cyan, true);
            fill.setGravity(Gravity.CENTER);
            fill.setBackground(Glass.surface(16, sk().cyan, 0.35f));
            fill.setPadding(a.dp(8), a.dp(12), a.dp(8), a.dp(12));
            fill.setOnClickListener(v -> { dlg.dismiss(); applyPattern(kinds, hosps, len[0], start[0], true); });
            box.addView(fill, top(8));
        };
        redraw[0].run();
        dlg.show();
        dlg.getWindow().setLayout(a.dialogWidth(0.92f), -2);
        dlg.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | android.view.WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
    }

    LinearLayout.LayoutParams top(int dpv) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = a.dp(dpv); return p; }

    void applyPattern(int[] kinds, int[] hosps, int len, Calendar start) {
        applyPattern(kinds, hosps, len, start, false);
    }

    /**
     * Lays the pattern over the period. With fillEmptyOnly only the days that still hold nothing are written,
     * so a roster he already adjusted by hand is left alone; everything else behaves exactly like the normal button.
     */
    void applyPattern(int[] kinds, int[] hosps, int len, Calendar start, boolean fillEmptyOnly) {
        a.sp.edit().putString("pattern", PatternStore.encode(kinds, hosps, len)).apply();
        Calendar ps = a.periodStart(), pe = a.periodEnd();
        List<String> keys = new ArrayList<>();
        List<Integer> slots = new ArrayList<>();
        Calendar t = DataLayer.dayCursor(start);   // noon, so a DST night cannot repeat or skip a day
        Calendar lastDay = DataLayer.dayCursor(pe);   // the last day of the period counts, its midnight does not bound it
        for (int i = 0; !t.after(lastDay); i++, t.add(Calendar.DAY_OF_MONTH, 1)) {
            if (t.before(ps) || ex.locked(t)) continue;
            String dayKey = MainActivity.key(t);
            int slot = PatternStore.slotFor(i, len);
            // the stored day, not the parsed one: a shift at a hospital that is switched off right now still fills it
            boolean taken = a.db().getDay(a.pre(), dayKey).length() > 0;
            if (!PatternStore.fillable(fillEmptyOnly, kinds[slot], taken)) continue;
            keys.add(dayKey);
            slots.add(slot);
        }
        if (keys.isEmpty()) {
            Toast.makeText(a, Loc.s(fillEmptyOnly ? R.string.smart_fill_none : R.string.k68), Toast.LENGTH_LONG).show();
            return;
        }
        final java.util.LinkedHashMap<String, String> snap = a.snapDays(keys);
        final List<String> days = keys;
        a.beginBatch();
        try {
            for (int i = 0; i < keys.size(); i++) {
                String k = keys.get(i);
                int slot = slots.get(i);
                if (kinds[slot] == PatternStore.SKIP) continue;
                int kind = kinds[slot], hosp = ShiftStore.off(kind) ? 0 : hosps[slot];
                List<int[]> dest = a.shiftsOn(k);
                // the pattern writes its own hospital and nothing else, by the same rule the copy uses (reviewer H4):
                // it used to keep whatever that hospital already had - an Off beside the new shift whenever the
                // hospital's id was not 0 - and it dropped a shift he had already answered when its kind differed.
                // A day already holding another hospital's shift keeps it, and a rest day still clears the day.
                List<int[]> out = Extras.fillDay(dest, kind, hosp);
                for (int[] x : dest) if (!Extras.copyBrings(out, x)) a.delNote(k, x);
                a.saveShifts(k, out, false);
            }
        } catch (RuntimeException bx) { a.batchFail(); throw bx; } finally { a.endBatch(); }
        a.syncOut(); a.render();
        String msg = (fillEmptyOnly ? Loc.s(R.string.smart_fill_done) : Loc.s(R.string.s242)) + MainActivity.ar(keys.size()) + UiKit.dayWord(keys.size());
        a.showUndo(msg, () -> a.restoreSnap(snap, days));
    }
}
