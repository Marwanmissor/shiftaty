package com.marwan.shifts;

import android.app.AlertDialog;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/** Tab 2: the month grid. Actual roster or wishes, selection mode, hospital filter. */
class CalendarScreen extends Screen {
    CalendarScreen(MainActivity a) { super(a); }

    @Override void build(LinearLayout root) {
        Calendar td = a.today(), ps = a.periodStart(), pe = a.periodEnd();
        List<View> actions = new ArrayList<>();
        TextView selb = iconBtn(a.selMode ? "✕" : "☑", a.selMode ? Loc.s(R.string.s0) : Loc.s(R.string.s1), v -> { a.selMode = !a.selMode; a.selected.clear(); a.render(); });
        if (a.selMode) selb.setTextColor(MainActivity.MAG);
        TextView exp = iconBtn("⇪",Loc.s(R.string.k0), v -> a.exportDialog());
        actions.add(selb); actions.add(exp);
        if (a.reqMode) actions.add(iconBtn("🗑",Loc.s(R.string.k1), v -> clearWishes()));
        root.addView(header(a.reqMode ? Loc.s(R.string.s2) : Loc.s(R.string.s3),Loc.s(R.string.k2), actions.toArray(new View[0])));

        Glass.Segment seg = new Glass.Segment(a, new String[]{Loc.s(R.string.k3),Loc.s(R.string.k4)}, new int[]{MainActivity.CYAN, MainActivity.MAG}, a.reqMode ? 1 : 0, i -> {
            a.animNext = true; a.reqMode = i == 1; a.periodOffset = i == 1 ? 1 : 0; a.selected.clear(); a.render();
        });
        root.addView(seg, lp(-1, dp(48), 10));
        root.addView(periodNav(ps, pe), lp(-1, -2, 10));

        LinearLayout cal = a.card(0);
        cal.setPadding(dp(8), dp(12), dp(8), dp(10));
        LinearLayout hdr = new LinearLayout(a);
        for (int i = 0; i < 7; i++) {
            TextView t = a.tv(MainActivity.DAYS_SHORT[i], 13, i == 6 ? MainActivity.AMBER : MainActivity.MUTED, true);
            t.setGravity(Gravity.CENTER);
            // the same margins the day cells use, or the weekday row and the grid sit on two different grids
            LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, -2, 1);
            hp.setMargins(dp(2), dp(2), dp(2), dp(6));
            hdr.addView(t, hp);
        }
        cal.addView(hdr);
        int lead = (ps.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        List<Calendar> days = new ArrayList<>();
        Calendar cc = (Calendar) ps.clone();
        while (!cc.after(pe)) { days.add((Calendar) cc.clone()); cc.add(Calendar.DAY_OF_MONTH, 1); }
        int idx = -lead, rowN = 0;
        while (idx < days.size()) {
            LinearLayout row = new LinearLayout(a);
            for (int col = 0; col < 7; col++, idx++) {
                if (idx < 0 || idx >= days.size()) row.addView(new View(a), cellLp());
                else {
                    View cell = cell(days.get(idx), td);
                    row.addView(cell, cellLp());
                    // a wave of pop-ins from the first cell
                    if (a.curAnim) Glass.pop(cell, 120 + rowN * 45 + col * 28);
                }
            }
            cal.addView(row);
            rowN++;
        }
        root.addView(cal);

        // hospital filter chips
        LinearLayout lg = new LinearLayout(a);
        lg.setGravity(Gravity.CENTER);
        lg.setPadding(0, dp(12), 0, 0);
        for (int i : a.hids()) {
            final int h0 = i;
            boolean hidden = a.sp.getString("hfilt", "").indexOf((char) ('0' + i)) >= 0;
            TextView t = a.tv((hidden ? "○ " : "● ") + a.hospName(i), 13, a.hospText(i), true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(14), dp(9), dp(14), dp(9));
            t.setBackground(hidden ? Glass.faint(18) : Glass.surface(18, a.hospColor(i), 0.5f));
            t.setAlpha(hidden ? 0.55f : 1f);
            t.setOnClickListener(v -> {
                String f = a.sp.getString("hfilt", "");
                char ch = (char) ('0' + h0);
                f = f.indexOf(ch) >= 0 ? f.replace(String.valueOf(ch), "") : f + ch;
                a.sp.edit().putString("hfilt", f).apply();
                a.render();
            });
            a.pressFx(t);
            // the two chips share the row and shrink their text rather than the row: a long hospital name used to
            // squeeze its neighbour to one character per line, which is a column of letters, not a name
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            if (android.os.Build.VERSION.SDK_INT >= 26)
                t.setAutoSizeTextTypeUniformWithConfiguration(9, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            p.setMargins(dp(4), 0, dp(4), 0);
            lg.addView(t, p);
        }
        root.addView(lg);
        TextView hint = a.tv(a.selMode ? Loc.s(R.string.s4) : Loc.s(R.string.s5), 12, MainActivity.MUTED, false);
        hint.setGravity(Gravity.CENTER); hint.setPadding(0, dp(10), 0, 0);
        root.addView(hint);
        if (a.selMode) selectionBar();
        if (!a.reqMode) maybePattern(td, ps);
    }

    // ---------- the learned pattern ----------

    /** The month this screen has already offered in this session, so a rebuild cannot ask twice. */
    String asked;

    /**
     * Offers the learned pattern once, at the start of a month, over the month screen. It never writes anything on
     * its own: the sheet is the only place that fills, and only when he taps.
     */
    void maybePattern(Calendar td, Calendar ps) {
        if (!a.sp.getBoolean("patOn", true)) return;
        if (ps.get(Calendar.YEAR) != td.get(Calendar.YEAR) || ps.get(Calendar.MONTH) != td.get(Calendar.MONTH)) return;
        final String mk = Sync.monthKey(ps);
        if (mk.equals(a.sp.getString("patDismissMonth", "")) || mk.equals(asked)) return;
        if (td.get(Calendar.DAY_OF_MONTH) > 10) return;          // the start of the month, not the middle of it
        List<String> empty = new ArrayList<>();
        Calendar c = (Calendar) ps.clone();
        while (c.get(Calendar.MONTH) == ps.get(Calendar.MONTH) && c.get(Calendar.YEAR) == ps.get(Calendar.YEAR)) {
            String k = MainActivity.key(c);
            if (a.shiftsOnL("d_", k).isEmpty()) empty.add(k);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        if (empty.isEmpty()) return;
        String[] w = PatternLearn.window(mk);
        List<PatternLearn.Day> days = new ArrayList<>();
        Calendar wc = PatternLearn.cal(w[0]);
        int n = PatternLearn.daysBetween(w[0], w[1]);
        for (int i = 0; i <= n; i++, wc.add(Calendar.DAY_OF_MONTH, 1)) {
            String k = PatternLearn.key(wc);
            for (int[] x : a.shiftsOnL("d_", k))
                if (!MainActivity.off(x[0])) days.add(new PatternLearn.Day(k, x[0], x[1], x.length > 2 ? x[2] : 0));
        }
        PatternLearn.Result r = PatternLearn.learn(days, mk, empty);
        if (!r.ok || r.fill == 0) return;
        asked = mk;
        patternSheet(r, mk, ps);
    }

    /** «٣ ديسمبر» from a day key. */
    String dayShort(String k) {
        String[] p = k.split("-");
        if (p.length < 3) return k;
        try { return MainActivity.ar(Integer.parseInt(p[2])) + " " + MainActivity.MONTHS[Integer.parseInt(p[1]) - 1]; }
        catch (RuntimeException e) { return k; }
    }

    View fig(String label, String value) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView v = a.tv(value, UiKit.T_TITLE, MainActivity.TXT, true);
        v.setGravity(Gravity.CENTER);
        TextView l = a.tv(label, UiKit.T_MICRO, MainActivity.MUTED, false);
        l.setGravity(Gravity.CENTER);
        col.addView(v);
        col.addView(l);
        return col;
    }

    void patternSheet(final PatternLearn.Result r, final String mk, Calendar ps) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        android.graphics.drawable.GradientDrawable sheet = new android.graphics.drawable.GradientDrawable();
        sheet.setColor(UiKit.CARD);
        sheet.setCornerRadius(dp(26));
        sheet.setStroke(Math.max(1, dp(1)), MainActivity.MAG);
        box.setBackground(sheet);
        box.setPadding(dp(16), dp(14), dp(16), dp(14));
        box.addView(a.tv(Loc.f(R.string.pat_title, MainActivity.MONTHS[ps.get(Calendar.MONTH)]), UiKit.T_TITLE, MainActivity.MAG, true));
        TextView learned = a.tv(Loc.s(R.string.pat_learned), UiKit.T_MICRO, MainActivity.MUTED, false);
        learned.setPadding(0, dp(3), 0, 0);
        box.addView(learned);
        TextView cy = a.tv(Loc.f(R.string.pat_cycle, a.numLoc(r.cycle), r.start.length() > 0 ? dayShort(r.start) : "—"), UiKit.T_SMALL, MainActivity.TXT, false);
        cy.setPadding(0, dp(9), 0, 0);
        box.addView(cy);
        LinearLayout row = new LinearLayout(a);
        row.setPadding(0, dp(11), 0, 0);
        row.addView(fig(Loc.s(R.string.pat_match), a.numLoc(Math.round(r.match * 100)) + "%"), a.weight());
        row.addView(fig(Loc.s(R.string.pat_fill_days), Loc.plural(r.fill, R.string.day_1, R.string.day_2, R.string.day_few, R.string.day_many)), a.weight());
        row.addView(fig(Loc.s(R.string.pat_unsure), Loc.plural(r.unsure, R.string.day_1, R.string.day_2, R.string.day_few, R.string.day_many)), a.weight());
        box.addView(row);
        LinearLayout br = new LinearLayout(a);
        br.setPadding(0, dp(12), 0, 0);
        TextView fill = a.pill(Loc.s(R.string.pat_fill), MainActivity.GREEN, true);
        fill.setMinimumHeight(dp(40));
        fill.setOnClickListener(v -> fillPattern(r, mk));
        TextView no = a.pill(Loc.s(R.string.pat_not_now), MainActivity.MUTED, false);
        no.setMinimumHeight(dp(40));
        no.setOnClickListener(v -> { a.sp.edit().putString("patDismissMonth", mk).apply(); a.render(); });
        br.addView(fill, a.weight());
        br.addView(no, a.weight());
        box.addView(br);
        TextView note = a.tv(Loc.s(R.string.pat_undo_note), UiKit.T_MICRO, MainActivity.MUTED, false);
        note.setPadding(0, dp(8), 0, 0);
        box.addView(note);
        a.setOverlay(box, 74);
    }

    /** Writes the empty days the cycle names, as one change, with the whole month restorable in one tap. */
    void fillPattern(final PatternLearn.Result r, final String mk) {
        final List<String> days0 = new ArrayList<>(r.fills.keySet());
        final java.util.LinkedHashMap<String, String> snap = a.snapDays(days0);
        a.beginBatch();
        try {
            for (java.util.Map.Entry<String, int[]> e : r.fills.entrySet()) {
                List<int[]> l = a.shiftsOnL("d_", e.getKey());
                a.putShift(e.getKey(), l, e.getValue()[0], e.getValue()[1]);
                a.saveShifts(e.getKey(), l, false);
            }
        } catch (RuntimeException bx) { a.batchFail(); throw bx; } finally { a.endBatch(); }
        a.syncOut();
        a.sp.edit().putString("patDismissMonth", mk).apply();
        a.render();
        a.showUndo(Loc.f(R.string.pat_filled, Loc.plural(days0.size(), R.string.day_1, R.string.day_2, R.string.day_few, R.string.day_many)),
                () -> a.restoreSnap(snap, days0));
    }

    void clearWishes() {
        new AlertDialog.Builder(a).setMessage(Loc.s(R.string.s6))
            .setPositiveButton(Loc.s(R.string.s7), (dd, w) -> {
                Calendar c = a.periodStart(), e = a.periodEnd();
                a.beginBatch();
                try { while (!c.after(e)) { a.db().putRaw("r_" + MainActivity.key(c), null); c.add(Calendar.DAY_OF_MONTH, 1); } }
                catch (RuntimeException bx) { a.batchFail(); throw bx; } finally { a.endBatch(); }
                a.selected.clear(); a.render();
            }).setNegativeButton(Loc.s(R.string.s8), null).show();
    }

    /** Floating glass bar above the tab bar while days are selected. */
    void selectionBar() {
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(Glass.surface(28, MainActivity.CYAN, 1f));
        bar.setPadding(dp(8), dp(8), dp(8), dp(8));
        TextView add = a.pill(Loc.s(R.string.s9) + MainActivity.ar(a.selected.size()) + Loc.s(R.string.s10), MainActivity.CYAN, true);
        add.setOnClickListener(v -> { if (a.selected.isEmpty()) return; a.bulkDialog(); });
        TextView del = a.pill(Loc.s(R.string.s11), 0xFFFF5470, false);
        del.setOnClickListener(v -> {
            if (a.selected.isEmpty()) return;
            final List<String> days0 = new ArrayList<>(a.selected);
            final java.util.LinkedHashMap<String, String> snap = a.snapDays(days0);
            a.beginBatch();
            try {
                for (String k : days0) { for (int[] x : a.shiftsOn(k)) a.delNote(k, x); a.saveShifts(k, new ArrayList<int[]>(), false); }
            } catch (RuntimeException bx) { a.batchFail(); throw bx; } finally { a.endBatch(); }
            a.syncOut();
            a.selected.clear(); a.render();
            a.showUndo(Loc.s(R.string.s12) + MainActivity.ar(days0.size()) + Loc.s(R.string.s10), () -> a.restoreSnap(snap, days0));
        });
        bar.addView(add, a.weight()); bar.addView(del, a.weight());
        a.setOverlay(bar, 98);
    }

    LinearLayout.LayoutParams cellLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(56), 1);
        p.setMargins(dp(2), dp(2), dp(2), dp(2));
        return p;
    }

    View cell(Calendar d, Calendar td) {
        final String k = MainActivity.key(d);
        List<int[]> l = new ArrayList<>(a.shiftsOn(k));
        Collections.sort(l, (x, y) -> Integer.compare(x[1], y[1]));
        boolean hidAny = false;
        String hf = a.sp.getString("hfilt", "");
        if (hf.length() > 0) for (int q = l.size() - 1; q >= 0; q--) if (!MainActivity.off(l.get(q)[0]) && hf.indexOf((char) ('0' + l.get(q)[1])) >= 0) { l.remove(q); hidAny = true; }
        boolean isToday = k.equals(MainActivity.key(td));
        boolean clash = a.clashOn(k);
        String dn = (clash ? "\u26a0 " : "") + MainActivity.ar(d.get(Calendar.DAY_OF_MONTH));
        boolean sel = a.selected.contains(k);
        boolean past = d.before(td) && !isToday;
        int wd = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        if (l.size() <= 1) {
            int ink = l.isEmpty() ? (isToday ? MainActivity.txtOn(MainActivity.CYAN) : (past ? MainActivity.MUTED : MainActivity.TXT)) : a.inkOf(l.get(0));
            android.graphics.drawable.Drawable bg = l.isEmpty() ? (wd == 6 ? Glass.surface(16, MainActivity.AMBER, 0f) : Glass.faint(16)) : Glass.accent(16, a.fillOf(l.get(0)));
            // on the sheet themes a day is a pale tint with its own hairline, and today is the dashed one: the
            // colour marks the cell instead of flooding it, which is what keeps a month readable at a glance
            if (UiKit.M.flat) {
                int sc = l.isEmpty() ? MainActivity.LINE : a.fillOf(l.get(0));
                bg = a.tinted(sc, 14, isToday);
                if (!l.isEmpty()) ink = MainActivity.TXT;
            }
            c.setBackground(bg);
            c.setPadding(dp(1), dp(7), dp(1), dp(2));
            c.addView(a.cellText(dn, 17, ink, true));
            if (l.isEmpty() && !a.reqMode && !hidAny) c.addView(a.cellText(Loc.s(R.string.s13), 11, MainActivity.al(0xCC, MainActivity.MUTED), false));
            if (!l.isEmpty()) {
                int[] x = l.get(0);
                c.addView(a.cellText(a.kindLbl(x), 13, UiKit.M.flat ? a.txtOn(a.fillOf(x)) : ink, true));
                if (!MainActivity.off(x[0]) && a.hids().size() > 1) c.addView(a.cellText(MainActivity.ar(x[1] + 1), 10, ink, false));
            }
        } else {
            c.setBackground(Glass.surface(16, MainActivity.CYAN, 0.35f));
            c.setPadding(dp(3), dp(4), dp(3), dp(3));
            TextView num = a.cellText(dn, 14, isToday ? MainActivity.txtOn(MainActivity.CYAN) : MainActivity.TXT, true);
            c.addView(num, new LinearLayout.LayoutParams(-1, 0, 1f));
            int shown2 = Math.min(2, l.size()), more = l.size() - shown2;
            for (int q = 0; q < shown2; q++) {
                int[] x = l.get(q);
                TextView h2 = a.cellText(a.kindLbl(x), 12, a.inkOf(x), true);
                h2.setBackground(Glass.accent(7, a.fillOf(x)));
                LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, 0, 0.8f);
                hp.topMargin = dp(1);
                c.addView(h2, hp);
            }
            if (more > 0) c.addView(a.cellText("+" + MainActivity.ar(more), 11, MainActivity.TXT, true), new LinearLayout.LayoutParams(-1, 0, 0.6f));
        }
        if (sel) c.setBackground(ringed(c.getBackground(), MainActivity.TXT, 16, 2));
        else if (isToday) c.setBackground(ringed(c.getBackground(), MainActivity.CYAN, 16, 2));
        a.pressFx(c);
        if (past && !sel) c.setAlpha(0.62f);
        if (isToday) {
            final android.animation.ObjectAnimator px = android.animation.ObjectAnimator.ofFloat(c, "scaleX", 1f, 1.05f);
            final android.animation.ObjectAnimator py = android.animation.ObjectAnimator.ofFloat(c, "scaleY", 1f, 1.05f);
            for (android.animation.ObjectAnimator o : new android.animation.ObjectAnimator[]{px, py}) {
                o.setStartDelay(1400); o.setDuration(1300); o.setRepeatCount(android.animation.ValueAnimator.INFINITE); o.setRepeatMode(android.animation.ValueAnimator.REVERSE);
                o.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
            }
            c.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View x) {
                    android.os.PowerManager pm = (android.os.PowerManager) x.getContext().getSystemService(android.content.Context.POWER_SERVICE);
                    if ((pm != null && pm.isPowerSaveMode()) || MainActivity.AMOLED) return;   // save battery: no endless pulse
                    x.setLayerType(View.LAYER_TYPE_HARDWARE, null);
                    px.start(); py.start();
                }
                @Override public void onViewDetachedFromWindow(View x) { px.cancel(); py.cancel(); x.setLayerType(View.LAYER_TYPE_NONE, null); }
            });
        }
        StringBuilder desc = new StringBuilder(MainActivity.DAYS[wd] + " " + MainActivity.ar(d.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[d.get(Calendar.MONTH)]);
        if (isToday) desc.append(Loc.s(R.string.s14));
        if (l.isEmpty()) desc.append(a.reqMode ? Loc.s(R.string.s15) : Loc.s(R.string.s16));
        for (int[] x : l) {
            desc.append(Loc.s(R.string.s17)).append(a.shiftLabel(x).replace(" ● ", " - "));
            if (!a.reqMode && x.length > 2 && ShiftStore.any(x[2])) desc.append(" (").append(MainActivity.stText(x[2])).append(")");
        }
        c.setContentDescription(desc.toString());
        final Calendar dd = (Calendar) d.clone();
        a.cellViews.put(k, c);
        c.setOnClickListener(v -> {
            if (a.selMode) { if (!a.selected.remove(k)) a.selected.add(k); a.render(); } else a.dayDialog(dd);
        });
        c.setOnLongClickListener(v -> {
            if (a.selMode) return false;
            a.selMode = true; a.selected.clear(); a.selected.add(k);
            v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            a.render();
            return true;
        });
        return c;
    }
}
