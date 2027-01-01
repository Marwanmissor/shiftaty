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

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }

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
    List<Pair> pairs() { return pairs(null); }

    /**
     * The hospitals last month's roster actually holds, in the order the app lists them. Only these are offered: a
     * hospital that was never rostered last month has nothing to copy, and offering it would be a dead choice.
     */
    List<Integer> hospitalsInPrev() {
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1), pe = PeriodCalc.end(ps);
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        // noon, like every other walk over the roster: a midnight cursor repeats or skips a day on the night the
        // clocks change, and the last day of the month fell out of the count
        Calendar c = DataLayer.dayCursor(ps), last = DataLayer.dayCursor(pe);
        while (!c.after(last)) {
            for (int[] x : a.shiftsOn(MainActivity.key(c))) if (!MainActivity.off(x[0])) seen.add(x[1]);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        // every record, tracks included (reviewer M5): a second track holds its own shifts, so walking the hospitals
        // alone left last month's track out of the choice and its days uncopied. hospName names the track after its
        // hospital, so two records do not read as one name twice.
        List<Integer> out = new ArrayList<>();
        for (int h : a.records()) if (seen.contains(h)) out.add(h);
        return out;
    }

    /**
     * The chosen hospitals' roster from last month laid onto this one. A rest day belongs to the roster and not to a
     * hospital, so it travels only with a choice that holds every hospital of last month; a shift travels with its own
     * hospital. Nothing chosen, nothing copied - the month stays empty until he picks one.
     */
    List<Pair> pairs(java.util.Set<Integer> hosp) {
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), a.periodOffset - 1), pe = PeriodCalc.end(ps);
        // whether every hospital of last month is in the choice: build reports the fact, keep() decides what it means
        final boolean all = hosp != null && !hosp.isEmpty()
                && new java.util.HashSet<>(hosp).containsAll(hospitalsInPrev());
        Map<Integer, List<Calendar>> byWeekday = new HashMap<>();
        Calendar c = DataLayer.dayCursor(ps), last = DataLayer.dayCursor(pe);
        while (!c.after(last)) {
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
                List<int[]> shifts = keep(a.shiftsOn(MainActivity.key(d)), hosp, all);
                // a day with nothing on it says nothing about the weekday: one unrecorded Tuesday does not turn the
                // other three into Off. Only days that hold something are weighed.
                if (shifts.isEmpty()) continue;
                // the vote is on the shift and its hospital: late, on time and early are the same night, and counted
                // apart they lost to one odd day
                List<int[]> plain = new ArrayList<>();
                for (int[] x : shifts) plain.add(new int[]{x[0], x[1], 0});
                String sig = ShiftStore.encode(plain);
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
        Calendar t = DataLayer.dayCursor(a.periodStart()), end = DataLayer.dayCursor(a.periodEnd());
        while (!t.after(end)) {
            Calendar src = rep.get(t.get(Calendar.DAY_OF_WEEK));
            if (src != null && !a.ex.locked(t)) {
                List<int[]> l = keep(a.shiftsOn(MainActivity.key(src)), hosp, all);
                if (!l.isEmpty()) out.add(new Pair((Calendar) src.clone(), (Calendar) t.clone(), l));
            }
            t.add(Calendar.DAY_OF_MONTH, 1);
        }
        return out;
    }

    /** A day's shifts as the chosen hospitals see them: their own shifts, and the rest days that belong to the roster. */
    static List<int[]> keep(List<int[]> shifts, java.util.Set<Integer> hosp, boolean everyHospital) {
        if (hosp == null) return shifts;
        // nothing chosen copies nothing: an empty selection kept every Off day of the month, so a copy with no
        // hospital picked still wrote rest days into the new month (the sealed plan item on CopyPrev.keep)
        if (hosp.isEmpty()) return new ArrayList<>();
        List<int[]> out = new ArrayList<>();
        // a rest day belongs to the roster and not to one hospital: it travels with a choice that holds every hospital
        // of last month, and a partial choice copies its own hospitals only (main's decision, 28 December: build
        // reports the fact, this function decides what it means)
        // the two questions are asked apart, because a rest day is stored against record 0 and record 0 is a hospital:
        // asking "is this hospital in the choice" answered yes for every rest day as soon as he ticked the first one
        for (int[] x : shifts) if (MainActivity.off(x[0]) ? everyHospital : hosp.contains(x[1])) out.add(x);
        return out;
    }

    /**
     * Builds the preview sheet and shows it. It used to build the dialog and hand it back, and both callers dropped
     * the answer on the floor: «انسخ روستر الشهر اللي فات» did nothing at all when he tapped it, twice, on 25 December.
     * One call that both builds and shows, so a caller cannot forget the second half again.
     */
    android.app.AlertDialog show() {
        android.app.AlertDialog d = build();
        if (d == null) return null;
        d.show();
        d.getWindow().setLayout(-1, -2);
        return d;
    }

    /** The preview, and the save that applies it: the app's own bottom sheet, with the calendar's own month card. */
    android.app.AlertDialog build() {
        final List<Integer> hs = hospitalsInPrev();
        if (pairs(null).isEmpty()) {
            android.widget.Toast.makeText(a, Loc.s(R.string.k63), android.widget.Toast.LENGTH_SHORT).show();
            return null;
        }
        // which hospitals he is copying: a free choice of one or more, and none of them until he taps one. With a
        // single hospital in last month there is nothing to choose, so that one is on from the start.
        final java.util.Set<Integer> sel = new HashSet<>();
        if (hs.size() == 1) sel.add(hs.get(0));
        final Map<String, List<int[]>> pv = new HashMap<>();
        final Set<String> out = new HashSet<>();

        // the sheet's own box, docked at the foot of the screen and rounded at the top corners only, like the day sheet
        final LinearLayout box = a.dialogBox();
        android.graphics.drawable.GradientDrawable ground = new android.graphics.drawable.GradientDrawable();
        ground.setColor(sk().card);
        ground.setCornerRadii(new float[]{a.dp(26), a.dp(26), a.dp(26), a.dp(26), 0, 0, 0, 0});
        a.edge(ground, 1, sk().line);
        box.setBackground(ground);
        box.setPadding(a.dp(18), a.dp(10), a.dp(18), a.dp(18) + a.insetBottom);

        // the grabber, then one title line and one hint line, tight under it and centred: nothing else in the head
        View grab = new View(a);
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setColor(UiKit.al(0x40, sk().muted));
        gd.setCornerRadius(a.dp(2));
        grab.setBackground(gd);
        LinearLayout grabRow = new LinearLayout(a);
        grabRow.setGravity(Gravity.CENTER_HORIZONTAL);
        grabRow.setPadding(0, 0, 0, a.dp(12));
        grabRow.addView(grab, new LinearLayout.LayoutParams(a.dp(36), a.dp(4)));
        box.addView(grabRow);

        TextView title = a.tv(Loc.s(R.string.copy_prev_title), UiKit.T_TITLE, sk().txt, true);
        title.setGravity(Gravity.CENTER);
        Loc.direction(title);
        box.addView(title);
        TextView hint = a.tv(Loc.s(R.string.copy_prev_head), UiKit.T_SMALL, sk().muted, false);
        hint.setGravity(Gravity.CENTER);
        Loc.direction(hint);
        hint.setPadding(0, a.dp(6), 0, a.dp(12));
        box.addView(hint);

        // one hospital last month needs no question: the head says which one it is
        if (hs.size() == 1) {
            TextView from = a.tv(Loc.f(R.string.copy_prev_from, a.hospName(hs.get(0))), UiKit.T_SMALL,
                    a.hospColor(hs.get(0)), true);
            from.setGravity(Gravity.CENTER);
            Loc.direction(from);
            from.setPadding(0, 0, 0, a.dp(12));
            box.addView(from);
        }

        final CalendarScreen cs = new CalendarScreen(a);
        cs.pv = pv;
        cs.pvOut = out;
        final LinearLayout holder = new LinearLayout(a);
        holder.setOrientation(LinearLayout.VERTICAL);
        final Calendar ps = a.periodStart(), pe = a.periodEnd(), td = a.today();
        final TextView count = a.tv("", UiKit.T_SMALL, sk().txt, true);
        count.setGravity(Gravity.CENTER);
        Loc.direction(count);
        count.setPadding(0, a.dp(12), 0, a.dp(12));

        final List<Pair>[] cur = new List[]{new ArrayList<Pair>()};
        // the primary is built below, after the card, but the count line above it has to be able to dim it
        final TextView[] copyRef = new TextView[1];
        // a tap on a day: the month is already built, so only the card and the count are redrawn
        cs.pvRedraw = () -> {
            holder.removeAllViews();
            holder.addView(cs.monthCard(ps, pe, td));
            holder.addView(cs.marksKey());
            int will = cur[0].size() - out.size();
            // a count of nothing is not a sentence: with nothing chosen the line says what to do, and with every day
            // tapped out it says there is nothing left to write
            count.setText(will > 0 ? Loc.f(R.string.copy_prev_count, DataLayer.daysWord(will))
                    : Loc.s(sel.isEmpty() ? R.string.copy_prev_pick : R.string.copy_prev_none));
            boolean can = will > 0;
            if (copyRef[0] != null) {
                // a button that cannot be pressed must not look like one that can: it goes to an outline with muted
                // ink, not a dimmed copy of the live one
                copyRef[0].setEnabled(can);
                copyRef[0].setClickable(can);
                copyRef[0].setBackground(can ? Glass.accent(16, UiKit.solid(sk().cyan))
                        : a.box(sk().card, sk().line, 16));
                copyRef[0].setTextColor(can ? UiKit.inkOnSolid(UiKit.solid(sk().cyan)) : sk().muted);
            }
        };
        // switching hospital: the month is filled again from that hospital's own last-month pattern
        final Runnable refill = () -> {
            cur[0] = pairs(sel);
            pv.clear();
            out.clear();
            for (Pair p : cur[0]) pv.put(MainActivity.key(p.dst), p.shifts);
            cs.pvRedraw.run();
        };

        // more than one hospital last month, and the question comes before the month it fills: one tap turns a
        // hospital on and lays its days onto the month, another turns it off. Only hospitals that were actually
        // rostered are offered - never every hospital registered in the app.
        final TextView[] pills = new TextView[hs.size()];
        if (hs.size() > 1) {
            LinearLayout pick = new LinearLayout(a);
            pick.setGravity(Gravity.CENTER);
            pick.setPadding(0, 0, 0, a.dp(10));
            for (int i = 0; i < hs.size(); i++) {
                final int which = hs.get(i);
                final int idx = i;
                pills[i] = a.pill(a.hospName(which), a.hospColor(which), false);
                pills[i].setGravity(Gravity.CENTER);
                pills[i].setOnClickListener(v -> {
                    if (!sel.remove(which)) sel.add(which);
                    a.setPillOn(pills[idx], a.hospColor(which), sel.contains(which));
                    refill.run();
                });
                a.pressFx(pills[i]);
                LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(0, -2, 1);
                pp.setMargins(a.dp(3), 0, a.dp(3), 0);
                pick.addView(pills[i], pp);
            }
            box.addView(pick);
        }

        refill.run();
        box.addView(holder);
        box.addView(count);

        // the bar he named: إلغاء as a text button, انسخ as the full-width primary
        final android.app.AlertDialog[] self = new android.app.AlertDialog[1];
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(0, a.dp(8), 0, 0);
        TextView cancel = a.tv(Loc.s(R.string.copy_prev_cancel), UiKit.T_SMALL, sk().muted, true);
        cancel.setPadding(a.dp(4), a.dp(12), a.dp(14), a.dp(12));
        cancel.setOnClickListener(v -> self[0].dismiss());
        a.pressFx(cancel);
        bar.addView(cancel, new LinearLayout.LayoutParams(-2, -2));
        final TextView copy = a.pill(Loc.s(R.string.s194), sk().cyan, true);
        copyRef[0] = copy;
        // the button is built after the month, so its first state is drawn here rather than by the redraw that ran
        // before it existed: with nothing chosen it opens as an outline that cannot be pressed
        cs.pvRedraw.run();
        copy.setGravity(Gravity.CENTER);
        copy.setOnClickListener(v -> {
            if (!v.isEnabled()) return;
            List<String[]> keepOut = new ArrayList<>();
            for (Pair p : cur[0])
                if (!out.contains(MainActivity.key(p.dst)))
                    keepOut.add(new String[]{MainActivity.key(p.src), MainActivity.key(p.dst)});
            if (keepOut.isEmpty()) {
                android.widget.Toast.makeText(a, Loc.s(R.string.k63), android.widget.Toast.LENGTH_SHORT).show();
                return;
            }
            self[0].dismiss();
            a.ex.applyCopy(keepOut, sel, Loc.f(R.string.k205, MainActivity.ar(keepOut.size())));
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
