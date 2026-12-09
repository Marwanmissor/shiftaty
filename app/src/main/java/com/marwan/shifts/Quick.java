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
    void attendance(LinearLayout nc, final Calendar d) {
        if (a.reqMode) return;
        final String k = MainActivity.key(d);
        List<int[]> l = a.shiftsOnL("d_", k);
        int work = 0;
        for (int[] s : l) if (!ShiftStore.off(s[0])) work++;
        for (int[] s : l) {
            if (ShiftStore.off(s[0])) continue;
            final int kind = s[0], hosp = s[1], cur = s.length > 2 ? s[2] : 0;
            if (work > 1) {
                TextView lb = a.tv(MainActivity.KIND_NAME[kind] + " ● " + a.hospName(hosp), 11, MainActivity.MUTED, false);
                lb.setPadding(0, a.dp(6), 0, 0);
                nc.addView(lb);
            }
            // one quiet line (what is marked now); the five buttons open under it on tap
            LinearLayout head = new LinearLayout(a);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.setMinimumHeight(a.dp(44));
            head.addView(a.tv(Loc.s(R.string.att_title), 12, MainActivity.MUTED, true), new LinearLayout.LayoutParams(0, -2, 1));
            head.addView(a.tv(cur != 0 ? MainActivity.stText(cur) : Loc.s(R.string.att_tap), 12, cur != 0 ? MainActivity.CYAN : MainActivity.MUTED, cur != 0));
            final TextView chev = a.tv(attOpen ? "▴" : "▾", 14, MainActivity.MUTED, true);
            chev.setPadding(a.dp(8), 0, 0, 0);
            head.addView(chev);
            nc.addView(head);
            final LinearLayout pills = new LinearLayout(a);
            pills.setOrientation(LinearLayout.VERTICAL);
            LinearLayout row = new LinearLayout(a);
            for (int q = 0; q < 3 && q < MainActivity.ST_NAME.length; q++) row.addView(statePill(d, k, kind, hosp, cur, q, 12, 40), a.weight());
            pills.addView(row);
            LinearLayout row2 = new LinearLayout(a);
            for (int q = 3; q < MainActivity.ST_NAME.length; q++) row2.addView(statePill(d, k, kind, hosp, cur, q, 12, 40), a.weight());
            pills.addView(row2);
            pills.setVisibility(attOpen ? View.VISIBLE : View.GONE);
            nc.addView(pills);
            head.setOnClickListener(v -> {
                attOpen = !attOpen;
                pills.setVisibility(attOpen ? View.VISIBLE : View.GONE);
                chev.setText(attOpen ? "▴" : "▾");
            });
            head.setContentDescription(Loc.s(R.string.att_title));
        }
    }

    TextView statePill(final Calendar d, final String k, final int kind, final int hosp, int cur, final int q, int size, int minH) {
        final int bit = ShiftStore.ST_BIT[q];
        TextView p = a.pill(MainActivity.ST_NAME[q], MainActivity.ST_COL[q], ShiftStore.has(cur, bit));
        p.setTextSize(size); p.setPadding(a.dp(2), a.dp(6), a.dp(2), a.dp(6)); p.setMinimumHeight(a.dp(minH));
        p.setContentDescription(Loc.s(R.string.s217) + MainActivity.ST_NAME[q]);
        p.setOnClickListener(v -> toggleStatus(d, k, kind, hosp, bit));
        return p;
    }

    void toggleStatus(Calendar d, String k, int kind, int hosp, int bit) {
        List<int[]> l = a.shiftsOnL("d_", k);
        for (int i = 0; i < l.size(); i++) {
            int[] x = l.get(i);
            if (x[0] != kind || x[1] != hosp) continue;
            int cur = x.length > 2 ? x[2] : 0;
            int next = ShiftStore.toggle(cur, bit);
            l.set(i, new int[]{kind, hosp, next, x.length > 3 ? x[3] : -1});
            a.saveShifts(k, l);
            a.render();
            if (ShiftStore.has(next, ShiftStore.ST_DEDUCT) && !ShiftStore.has(cur, ShiftStore.ST_DEDUCT)) a.noteDialog(d, k, new int[]{kind, hosp, next});
            return;
        }
    }

    // ---------- forecast ----------
    /** One line about what is left of the current period, or null when it does not apply. */
    String forecast(Calendar td, Calendar pe, double planned, int tg) {
        if (a.reqMode || a.periodOffset != 0) return null;
        double rem = tg - planned;
        if (rem <= 0) return null;
        int left = 0, free = 0, slots = 0;
        Calendar c = (Calendar) td.clone(); c.add(Calendar.DAY_OF_MONTH, 1);
        while (!c.after(pe)) {
            left++;
            int sz = a.shiftsOnL("d_", MainActivity.key(c)).size();
            if (sz == 0) free++;
            slots += Math.max(0, 2 - sz);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        if (left == 0) return Loc.s(R.string.s218);
        int need = (int) Math.ceil(rem / 12.0);
        return Loc.s(R.string.s219) + MainActivity.ar(left) + Loc.s(R.string.s220) + MainActivity.ar(free) + Loc.s(R.string.s221) + MainActivity.ar(need) + Loc.s(R.string.s222) + (need > slots ? Loc.s(R.string.s223) : "");
    }

    // ---------- empty period ----------
    /** Offer to copy the previous period when this one has nothing in it. */
    View emptyCard(Calendar pe, Calendar td, int shiftsInPeriod) {
        if (shiftsInPeriod > 0) return null;
        if (!a.reqMode && pe.before(td)) return null; // past periods of the actual roster are not editable by copying
        Calendar prev = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1), prevEnd = PeriodCalc.end(prev);
        a.prefetch(a.pre(), prev, prevEnd);
        boolean any = false;
        Calendar c = (Calendar) prev.clone();
        while (!c.after(prevEnd) && !any) { if (!a.shiftsOnL(a.pre(), MainActivity.key(c)).isEmpty()) any = true; c.add(Calendar.DAY_OF_MONTH, 1); }
        if (!any) return null;
        LinearLayout card = a.card(0);
        card.addView(a.tv(Loc.s(R.string.s224), 14, MainActivity.AMBER, true));
        card.addView(a.tv(Loc.s(R.string.s225), 12, MainActivity.MUTED, false));
        TextView go = a.pill(Loc.s(R.string.s196), MainActivity.CYAN, true);
        go.setOnClickListener(v -> new AlertDialog.Builder(a).setMessage(Loc.s(R.string.s197))
            .setPositiveButton(Loc.s(R.string.s194), (dd, w) -> ex.copyPrev()).setNegativeButton(Loc.s(R.string.s8), null).show());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = a.dp(8);
        card.addView(go, lp);
        return card;
    }

    // ---------- backup reminder ----------
    /** Amber card when there is data and no backup was shared for 30 days. "lastBackup" starts counting at the first launch that knows about it. */
    View backupNudge() {
        if (a.reqMode) return null;
        long now = System.currentTimeMillis();
        long last = a.sp.getLong("lastBackup", 0);
        if (last == 0) { a.sp.edit().putLong("lastBackup", now).apply(); return null; }
        if (now - last < 30 * DAY_MS || now < a.sp.getLong("nudgeUntil", 0)) return null;
        if (!a.db().hasAnyShift()) return null;
        final LinearLayout card = a.card(0);
        card.setBackground(a.glass(MainActivity.al(0xB3, MainActivity.CARD), 20, MainActivity.AMBER, MainActivity.al(0x22, MainActivity.AMBER)));
        long days = (now - last) / DAY_MS;
        card.addView(a.tv(Loc.s(R.string.s226) + MainActivity.ar((int) days) + Loc.s(R.string.s10), 14, MainActivity.AMBER, true));
        card.addView(a.tv(Loc.s(R.string.s227), 12, MainActivity.MUTED, false));
        LinearLayout row = new LinearLayout(a);
        row.setPadding(0, a.dp(8), 0, 0);
        TextView go = a.pill(Loc.s(R.string.s228), MainActivity.AMBER, true);
        go.setOnClickListener(v -> a.backup());
        TextView later = a.pill(Loc.s(R.string.s229), MainActivity.AMBER, false);
        later.setOnClickListener(v -> { a.sp.edit().putLong("nudgeUntil", System.currentTimeMillis() + 14 * DAY_MS).apply(); a.render(); });
        row.addView(go, a.weight()); row.addView(later, a.weight());
        card.addView(row);
        return card;
    }

    // ---------- repeating pattern ----------
    static final String DEFAULT_PATTERN = "0:0,1:0,-1:0,-1:0";

    String slotText(int kind, int hosp) {
        if (kind == PatternStore.SKIP) return Loc.s(R.string.s230);
        if (ShiftStore.off(kind) || a.hids().size() < 2) return MainActivity.KIND_NAME[kind];
        return MainActivity.KIND_NAME[kind] + "\n" + MainActivity.ar(hosp + 1);
    }

    void patternDialog() {
        int[][] saved = PatternStore.decode(a.sp.getString("pattern", DEFAULT_PATTERN));
        if (saved == null) saved = PatternStore.decode(DEFAULT_PATTERN);
        final int[] kinds = new int[PatternStore.MAX], hosps = new int[PatternStore.MAX];
        final int[] len = {saved[0].length};
        List<Integer> hs = a.hids();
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
            box.addView(a.tv(Loc.s(R.string.s231), 19, MainActivity.CYAN, true));
            box.addView(a.tv(Loc.s(R.string.s232), 12, MainActivity.MUTED, false));
            LinearLayout grid = null;
            for (int i = 0; i < len[0]; i++) {
                if (i % 4 == 0) { grid = new LinearLayout(a); LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2); gl.topMargin = a.dp(8); box.addView(grid, gl); }
                final int fi = i;
                boolean skip = kinds[i] == PatternStore.SKIP;
                int col = skip ? MainActivity.MUTED : ShiftStore.off(kinds[i]) ? MainActivity.AMBER : a.hospColor(hosps[i]);
                TextView cell = a.pill(slotText(kinds[i], hosps[i]), col, !skip);
                cell.setMinimumHeight(a.dp(56));
                cell.setContentDescription(Loc.s(R.string.s233) + MainActivity.ar(i + 1) + Loc.s(R.string.s234) + (skip ? Loc.s(R.string.s230) : MainActivity.KIND_NAME[kinds[i]]));
                cell.setOnClickListener(v -> { kinds[fi] = PatternStore.next(kinds[fi]); redraw[0].run(); });
                cell.setOnLongClickListener(v -> {
                    List<Integer> h2 = a.hids();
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
            TextView minus = a.pill("−", MainActivity.CYAN, false), plus = a.pill("+", MainActivity.CYAN, false);
            minus.setOnClickListener(v -> { if (len[0] > 1) { len[0]--; redraw[0].run(); } });
            plus.setOnClickListener(v -> { if (len[0] < PatternStore.MAX) { len[0]++; redraw[0].run(); } });
            minus.setContentDescription(Loc.s(R.string.s235)); plus.setContentDescription(Loc.s(R.string.s236));
            TextView ll = a.tv(Loc.s(R.string.s237) + MainActivity.ar(len[0]) + Loc.s(R.string.s109), 14, MainActivity.TXT, true);
            ll.setGravity(Gravity.CENTER);
            lr.addView(minus, new LinearLayout.LayoutParams(a.dp(64), -2));
            lr.addView(ll, new LinearLayout.LayoutParams(0, -2, 1));
            lr.addView(plus, new LinearLayout.LayoutParams(a.dp(64), -2));
            box.addView(lr, top(12));
            TextView sd = a.pill(Loc.s(R.string.s238) + ex.dlabel(start[0]), MainActivity.MAG, false);
            sd.setOnClickListener(v -> new android.app.DatePickerDialog(a, (dp, y, m, dd) -> { start[0].set(y, m, dd); redraw[0].run(); },
                start[0].get(Calendar.YEAR), start[0].get(Calendar.MONTH), start[0].get(Calendar.DAY_OF_MONTH)).show());
            box.addView(sd, top(10));
            box.addView(a.tv(Loc.s(R.string.s239) + MainActivity.ar(PeriodCalc.end(ps).get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[PeriodCalc.end(ps).get(Calendar.MONTH)] + Loc.s(R.string.s240), 11, MainActivity.MUTED, false), top(6));
            TextView go = a.tv(Loc.s(R.string.s241), 16, android.graphics.Color.BLACK, true);
            go.setGravity(Gravity.CENTER); go.setBackground(a.btn(MainActivity.CYAN)); go.setPadding(a.dp(8), a.dp(14), a.dp(8), a.dp(14));
            go.setOnClickListener(v -> { dlg.dismiss(); applyPattern(kinds, hosps, len[0], start[0]); });
            box.addView(go, top(12));
            TextView fill = a.tv(Loc.s(R.string.smart_fill), 14, MainActivity.CYAN, true);
            fill.setGravity(Gravity.CENTER);
            fill.setBackground(Glass.surface(16, MainActivity.CYAN, 0.35f));
            fill.setPadding(a.dp(8), a.dp(12), a.dp(8), a.dp(12));
            fill.setOnClickListener(v -> { dlg.dismiss(); applyPattern(kinds, hosps, len[0], start[0], true); });
            box.addView(fill, top(8));
        };
        redraw[0].run();
        dlg.show();
        dlg.getWindow().setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.92), -2);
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
        Calendar t = (Calendar) start.clone();
        for (int i = 0; !t.after(pe); i++, t.add(Calendar.DAY_OF_MONTH, 1)) {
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
                for (int[] x : a.shiftsOn(k)) a.delNote(k, x);
                int slot = slots.get(i);
                List<int[]> l = new ArrayList<>();
                if (kinds[slot] != PatternStore.SKIP) l.add(new int[]{kinds[slot], ShiftStore.off(kinds[slot]) ? 0 : hosps[slot], 0});
                a.saveShifts(k, l, false);
            }
        } catch (RuntimeException bx) { a.batchFail(); throw bx; } finally { a.endBatch(); }
        a.syncOut(); a.render();
        String msg = (fillEmptyOnly ? Loc.s(R.string.smart_fill_done) : Loc.s(R.string.s242)) + MainActivity.ar(keys.size()) + Loc.s(R.string.s10);
        a.showUndo(msg, () -> a.restoreSnap(snap, days));
    }
}
