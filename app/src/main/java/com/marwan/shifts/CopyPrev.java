package com.marwan.shifts;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * «انسخ روستر الشهر اللي فات», the way he described it: a preview of what would land on this month, editable before
 * it is saved, and matched by weekday rather than by day of the month.
 *
 * The match is by weekday and by which one of that weekday it is: last month's third Tuesday goes to this month's
 * third Tuesday, which may be the 24th where it was the 23rd. A month with five Mondays and a month with four line up
 * for the four they share and the fifth has nothing to land on, so it is left alone rather than piled onto the fourth.
 *
 * The preview is the month itself, a cell per day, carrying the shift it would take. Tapping a day leaves it out; a
 * Tuesday that was a night becomes an Off by one tap. Nothing is written until he saves.
 */
final class CopyPrev {

    private final MainActivity a;

    CopyPrev(MainActivity a) { this.a = a; }

    /** A day that would take a shift: the source day it comes from and the day it lands on. */
    static final class Pair {
        final Calendar src, dst;
        final List<int[]> shifts;
        boolean on = true;
        Pair(Calendar src, Calendar dst, List<int[]> shifts) { this.src = src; this.dst = dst; this.shifts = shifts; }
    }

    /**
     * The month before the one on screen, laid onto this one by weekday.
     *
     * Every day of a weekday takes that weekday's shift, which is how he described it: «لو خمس تلاتات أو خمس جمعات
     * ياخدوا نفس النمط». So a Tuesday in this month takes what Tuesdays were last month, whatever number it falls on.
     * Where last month's Tuesdays were not all the same, the pattern that held on most of them wins, and a tie goes
     * to the latest one - a month where the last two Tuesdays became Off is a month that settled on Off.
     *
     * Nothing is offered for a day that has already gone by in the actual roster: copying never writes a day that
     * holds recorded attendance.
     */
    List<Pair> pairs() {
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1), pe = PeriodCalc.end(ps);
        Map<Integer, List<Calendar>> byWeekday = new HashMap<>();
        Calendar c = (Calendar) ps.clone();
        while (!c.after(pe)) {
            int wd = c.get(Calendar.DAY_OF_WEEK);
            List<Calendar> l = byWeekday.get(wd);
            if (l == null) byWeekday.put(wd, l = new ArrayList<>());
            l.add((Calendar) c.clone());
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        Map<Integer, Calendar> rep = new HashMap<>();
        for (Map.Entry<Integer, List<Calendar>> e : byWeekday.entrySet()) {
            Map<String, Integer> seen = new HashMap<>();
            Map<String, Calendar> latest = new HashMap<>();
            for (Calendar d : e.getValue()) {
                String sig = ShiftStore.encode(a.shiftsOn(MainActivity.key(d)));
                // a day with nothing on it says nothing about the weekday: one unrecorded Tuesday does not turn the
                // other three into Off. Only days that hold something are weighed, and a weekday with none of them
                // is a weekday with nothing to copy.
                if (a.shiftsOn(MainActivity.key(d)).isEmpty()) continue;
                Integer n = seen.get(sig);
                seen.put(sig, n == null ? 1 : n + 1);
                latest.put(sig, d);
            }
            String best = null;
            int bestN = -1;
            if (seen.isEmpty()) continue;
            for (Map.Entry<String, Integer> s2 : seen.entrySet()) {
                if (s2.getValue() > bestN || (s2.getValue() == bestN && latest.get(s2.getKey())
                        .after(latest.get(best)))) { best = s2.getKey(); bestN = s2.getValue(); }
            }
            rep.put(e.getKey(), latest.get(best));
        }
        List<Pair> out = new ArrayList<>();
        Calendar t = (Calendar) a.periodStart().clone(), end = a.periodEnd();
        while (!t.after(end)) {
            Calendar src = rep.get(t.get(Calendar.DAY_OF_WEEK));
            if (src != null && !a.ex.locked(t)) {
                List<int[]> l = a.shiftsOn(MainActivity.key(src));
                if (!l.isEmpty()) out.add(new Pair((Calendar) src.clone(), (Calendar) t.clone(), l));
            }
            t.add(Calendar.DAY_OF_MONTH, 1);
        }
        return out;
    }

    /** The preview, and the save that applies it. */
    void show() {
        final List<Pair> pairs = pairs();
        if (pairs.isEmpty()) {
            android.widget.Toast.makeText(a, Loc.s(R.string.k63), android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(16), a.dp(6), a.dp(16), a.dp(2));
        TextView head = a.tv(Loc.s(R.string.copy_prev_head), 13, MainActivity.MUTED, false);
        Loc.direction(head);
        head.setPadding(0, 0, 0, a.dp(8));
        box.addView(head);

        LinearLayout grid = new LinearLayout(a);
        grid.setOrientation(LinearLayout.VERTICAL);
        box.addView(grid);
        final Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            grid.removeAllViews();
            Map<String, Pair> byKey = new HashMap<>();
            for (Pair p : pairs) byKey.put(MainActivity.key(p.dst), p);
            Calendar t = (Calendar) a.periodStart().clone(), end = a.periodEnd();
            int lead = (t.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
            LinearLayout row = newRow();
            for (int i = 0; i < lead; i++) row.addView(new View(a), cellLp());
            while (!t.after(end)) {
                row.addView(cell(t, byKey.get(MainActivity.key(t)), draw), cellLp());
                if (row.getChildCount() == 7) { grid.addView(row); row = newRow(); }
                t.add(Calendar.DAY_OF_MONTH, 1);
            }
            if (row.getChildCount() > 0) { grid.addView(row); }
        };
        draw[0].run();

        android.app.AlertDialog dlg = new Dlg.Builder(a).setCancelable(true).setView(box)
                .setPositiveButton(Loc.s(R.string.s194), (dd, w) -> {
                    List<String[]> out = new ArrayList<>();
                    for (Pair p : pairs) if (p.on) out.add(new String[]{MainActivity.key(p.src), MainActivity.key(p.dst)});
                    if (out.isEmpty()) { android.widget.Toast.makeText(a, Loc.s(R.string.k63), android.widget.Toast.LENGTH_SHORT).show(); return; }
                    a.ex.applyCopy(out, Loc.f(R.string.k205, MainActivity.ar(out.size())));
                })
                .setNegativeButton(Loc.s(R.string.s8), null).create();
        dlg.show();
        Dlg.track(dlg);
        // the framework's own dialog ground is not this app's: the preview is drawn in the theme's card colour so the
        // inks on it are the ones the rest of the app uses
        dlg.getWindow().setBackgroundDrawable(Glass.surface(20, MainActivity.CARD, 1f));
    }

    LinearLayout newRow() {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    LinearLayout.LayoutParams cellLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, a.dp(48), 1);
        p.setMargins(a.dp(2), a.dp(2), a.dp(2), a.dp(2));
        return p;
    }

    /** One day of the month: the number, and the shift it would take. A tap takes the day out or puts it back. */
    View cell(Calendar day, Pair p, Runnable[] draw) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setBackground(Glass.faint(12));
        TextView num = a.cellText(MainActivity.ar(day.get(Calendar.DAY_OF_MONTH)), 14,
                p == null ? MainActivity.al(0x66, MainActivity.MUTED) : MainActivity.TXT, true);
        c.addView(num);
        if (p != null) {
            int[] x = p.shifts.get(0);
            boolean rest = MainActivity.off(x[0]) && x[0] == 3;
            TextView code = a.cellText(rest && !Loc.en ? Loc.s(R.string.st_rest) : a.kindLbl(x), 11,
                    p.on ? a.scText(x) : MainActivity.al(0x66, MainActivity.MUTED), true);
            c.addView(code);
            c.setAlpha(p.on ? 1f : 0.55f);
            c.setOnClickListener(v -> { p.on = !p.on; draw[0].run(); });
            a.pressFx(c);
        }
        return c;
    }
}
