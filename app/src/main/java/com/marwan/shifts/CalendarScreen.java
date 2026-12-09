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
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.setMargins(dp(4), 0, dp(4), 0);
            lg.addView(t, p);
        }
        root.addView(lg);
        TextView hint = a.tv(a.selMode ? Loc.s(R.string.s4) : Loc.s(R.string.s5), 12, MainActivity.MUTED, false);
        hint.setGravity(Gravity.CENTER); hint.setPadding(0, dp(10), 0, 0);
        root.addView(hint);
        if (a.selMode) selectionBar();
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
            c.setBackground(bg);
            c.setPadding(dp(1), dp(7), dp(1), dp(2));
            c.addView(a.cellText(dn, 17, ink, true));
            if (l.isEmpty() && !a.reqMode && !hidAny) c.addView(a.cellText(Loc.s(R.string.s13), 11, MainActivity.al(0xCC, MainActivity.MUTED), false));
            if (!l.isEmpty()) {
                int[] x = l.get(0);
                c.addView(a.cellText(a.kindLbl(x), 13, ink, true));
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
