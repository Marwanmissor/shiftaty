package com.marwan.shifts;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * «انسخ روستر الشهر اللي فات», the way he described it: the month on screen, pre-filled from last month, editable
 * before it is saved, and matched by weekday rather than by day of the month.
 *
 * The preview is the calendar's own month card - the same weekday row, the same cells, the same hospital colours, the
 * same legend and type scale - because a screen of this app looks like this app. Nothing here draws a day; the card
 * does, in preview mode, from the shifts a day would take instead of the shifts it holds.
 *
 * The match is by weekday and every day of that weekday takes it, which is how he described it: «لو خمس تلاتات أو خمس
 * جمعات ياخدوا نفس النمط». Where last month's days of one weekday were not all the same, the pattern that held on
 * most of them wins and a tie goes to the latest; a day with nothing recorded does not vote, so one unrecorded
 * Tuesday does not turn the other three into Off.
 */
final class CopyPrev {

    private final MainActivity a;

    CopyPrev(MainActivity a) { this.a = a; }

    /** A day that would take a shift: the source day it comes from and the day it lands on. */
    static final class Pair {
        final Calendar src, dst;
        final List<int[]> shifts;
        Pair(Calendar src, Calendar dst, List<int[]> shifts) { this.src = src; this.dst = dst; this.shifts = shifts; }
    }

    /**
     * The month before the one on screen, laid onto this one by weekday. Nothing is offered for a day that has
     * already gone by in the actual roster: copying never writes a day that holds recorded attendance.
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
                List<int[]> shifts = a.shiftsOn(MainActivity.key(d));
                // a day with nothing on it says nothing about the weekday: one unrecorded Tuesday does not turn the
                // other three into Off. Only days that hold something are weighed.
                if (shifts.isEmpty()) continue;
                String sig = ShiftStore.encode(shifts);
                Integer n = seen.get(sig);
                seen.put(sig, n == null ? 1 : n + 1);
                latest.put(sig, d);
            }
            String best = null;
            int bestN = -1;
            for (Map.Entry<String, Integer> s2 : seen.entrySet()) {
                if (s2.getValue() > bestN || (s2.getValue() == bestN && latest.get(s2.getKey())
                        .after(latest.get(best)))) { best = s2.getKey(); bestN = s2.getValue(); }
            }
            if (best != null) rep.put(e.getKey(), latest.get(best));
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

    /** The preview, and the save that applies it: the app's own bottom sheet, with the calendar's own month card. */
    android.app.AlertDialog show() {
        final List<Pair> pairs = pairs();
        if (pairs.isEmpty()) {
            android.widget.Toast.makeText(a, Loc.s(R.string.k63), android.widget.Toast.LENGTH_SHORT).show();
            return null;
        }
        final Map<String, List<int[]>> pv = new HashMap<>();
        for (Pair p : pairs) pv.put(MainActivity.key(p.dst), p.shifts);
        final Set<String> out = new HashSet<>();

        // the sheet's own box, docked at the foot of the screen and rounded at the top corners only, like the day sheet
        final LinearLayout box = a.dialogBox();
        android.graphics.drawable.GradientDrawable ground = new android.graphics.drawable.GradientDrawable();
        ground.setColor(UiKit.CARD);
        ground.setCornerRadii(new float[]{a.dp(26), a.dp(26), a.dp(26), a.dp(26), 0, 0, 0, 0});
        ground.setStroke(a.dp(1), UiKit.LINE);
        box.setBackground(ground);
        box.setPadding(a.dp(18), a.dp(10), a.dp(18), a.dp(18) + a.insetBottom);

        // the grabber, then one title line and one hint line, tight under it and centred: nothing else in the head
        View grab = new View(a);
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setColor(UiKit.al(0x40, MainActivity.MUTED));
        gd.setCornerRadius(a.dp(2));
        grab.setBackground(gd);
        LinearLayout grabRow = new LinearLayout(a);
        grabRow.setGravity(Gravity.CENTER_HORIZONTAL);
        grabRow.setPadding(0, 0, 0, a.dp(12));
        grabRow.addView(grab, new LinearLayout.LayoutParams(a.dp(36), a.dp(4)));
        box.addView(grabRow);

        TextView title = a.tv(Loc.s(R.string.copy_prev_title), UiKit.T_TITLE, MainActivity.TXT, true);
        title.setGravity(Gravity.CENTER);
        Loc.direction(title);
        box.addView(title);
        TextView hint = a.tv(Loc.s(R.string.copy_prev_head), UiKit.T_SMALL, MainActivity.MUTED, false);
        hint.setGravity(Gravity.CENTER);
        Loc.direction(hint);
        hint.setPadding(0, a.dp(6), 0, a.dp(14));
        box.addView(hint);

        // the calendar's own month card, in preview mode: the same cells the screen draws
        final CalendarScreen cs = new CalendarScreen(a);
        cs.pv = pv;
        cs.pvOut = out;
        final LinearLayout holder = new LinearLayout(a);
        holder.setOrientation(LinearLayout.VERTICAL);
        final Calendar ps = a.periodStart(), pe = a.periodEnd(), td = a.today();
        final TextView count = a.tv("", UiKit.T_SMALL, MainActivity.TXT, true);
        count.setGravity(Gravity.CENTER);
        Loc.direction(count);
        count.setPadding(0, a.dp(12), 0, a.dp(12));
        cs.pvRedraw = () -> {
            holder.removeAllViews();
            holder.addView(cs.monthCard(ps, pe, td));
            holder.addView(cs.marksKey());
            // how many days he is about to write, before he writes them
            count.setText(Loc.f(R.string.copy_prev_count, DataLayer.daysWord(pairs.size() - out.size())));
        };
        cs.pvRedraw.run();
        box.addView(holder);
        box.addView(count);

        // the bar he named: إلغاء as a text button, انسخ as the full-width primary
        final android.app.AlertDialog[] self = new android.app.AlertDialog[1];
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView cancel = a.tv(Loc.s(R.string.copy_prev_cancel), UiKit.T_SMALL, MainActivity.MUTED, true);
        cancel.setPadding(a.dp(4), a.dp(12), a.dp(14), a.dp(12));
        cancel.setOnClickListener(v -> self[0].dismiss());
        a.pressFx(cancel);
        bar.addView(cancel, new LinearLayout.LayoutParams(-2, -2));
        TextView copy = a.pill(Loc.s(R.string.s194), MainActivity.CYAN, true);
        copy.setGravity(Gravity.CENTER);
        copy.setOnClickListener(v -> {
            List<String[]> keep = new ArrayList<>();
            for (Pair p : pairs)
                if (!out.contains(MainActivity.key(p.dst)))
                    keep.add(new String[]{MainActivity.key(p.src), MainActivity.key(p.dst)});
            if (keep.isEmpty()) {
                android.widget.Toast.makeText(a, Loc.s(R.string.k63), android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            self[0].dismiss();
            a.ex.applyCopy(keep, Loc.f(R.string.k205, MainActivity.ar(keep.size())));
        });
        a.pressFx(copy);
        bar.addView(copy, new LinearLayout.LayoutParams(0, a.dp(48), 1));
        box.addView(bar);

        self[0] = a.styled(box);
        android.view.Window dw = self[0].getWindow();
        dw.setLayout(-1, -2);
        android.view.WindowManager.LayoutParams dlp = dw.getAttributes();
        dlp.y = 0;
        dw.setAttributes(dlp);
        return self[0];
    }
}
