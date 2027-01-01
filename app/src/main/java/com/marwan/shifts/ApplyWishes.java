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
 * «طبّق رغبات الشهر»: the wishes he wrote for the month, laid onto the actual roster on their own dates.
 *
 * The shape is the copy's shape, not a silent fill: a control on the calendar, a preview of the month that says what
 * it will do, and a write only when he confirms. What it differs in is the matching: the copy takes last month by
 * weekday, this takes the wishes of the same month by their own dates, and it never deletes them - the wishes stay in
 * "r_" so he can compare what he asked for with what he got.
 */
final class ApplyWishes {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }

    private final MainActivity a;

    ApplyWishes(MainActivity a) { this.a = a; }

    /** One day of the month: the actual roster as it stands, and what it would be after the wishes. */
    static final class Day {
        final Calendar date;
        final String key;
        final List<int[]> before, after;
        /** The day already holds an actual shift at a hospital a wish names. */
        final boolean holdsShift;
        /** Why this day cannot be written, or null when it can. */
        String refused;

        Day(Calendar date, String key, List<int[]> before, List<int[]> after, boolean holdsShift) {
            this.date = date; this.key = key; this.before = before; this.after = after; this.holdsShift = holdsShift;
        }

        boolean changed() { return !ShiftStore.encode(before).equals(ShiftStore.encode(after)); }
    }

    /**
     * A past day of the actual roster holds recorded attendance and deductions, and a fill never touches it. The rule
     * is the app's own (a day before today), read here rather than through Extras.locked: that one answers with the
     * tab's layer, and on the wishes tab it says nothing is locked.
     */
    boolean locked(Calendar c) { return c.before(a.today()); }

    /** The records that hold a wish in the month on screen, in the app's order. */
    List<Integer> hospitalsInWishes() {
        Set<Integer> seen = new HashSet<>();
        for (Calendar c = DataLayer.dayCursor(a.periodStart()), e = DataLayer.dayCursor(a.periodEnd());
             !c.after(e); c.add(Calendar.DAY_OF_MONTH, 1))
            for (int[] w : a.shiftsOnL("r_", MainActivity.key(c))) if (!MainActivity.off(w[0])) seen.add(w[1]);
        List<Integer> out = new ArrayList<>();
        for (int h : a.records()) if (seen.contains(h)) out.add(h);
        return out;
    }

    /**
     * The month, day by day: the wishes on their own dates, merged into the actual roster through the one rule every
     * way of filling a day uses ({@link Extras#fillDay}). A day with no wish is not in the list at all, so it cannot be
     * touched; a locked day is not in it either.
     *
     * @param sel     the records to take, or null for every record the wishes hold
     * @param replace whether a wish may replace an actual shift already on its day
     */
    List<Day> days(Set<Integer> sel, boolean replace) {
        List<Integer> held = hospitalsInWishes();
        Set<Integer> take = sel == null ? new HashSet<>(held) : sel;
        // a rest day belongs to the roster, not to one hospital: it travels only with a choice that holds every record
        // the wishes name, the same rule the copy uses, so a partial choice can never wipe another hospital's day. A
        // month whose wishes hold no record at all has nothing to be partial about, so a rest day travels there too -
        // it used to be dropped, and a month of Off wishes came out as an empty list.
        boolean every = held.isEmpty() ? (sel == null || take.isEmpty())
                : (!take.isEmpty() && take.containsAll(held));
        prefetch();
        List<Day> out = new ArrayList<>();
        String prevKey = null;
        List<int[]> prevAfter = null;
        for (Calendar c = DataLayer.dayCursor(a.periodStart()), e = DataLayer.dayCursor(a.periodEnd());
             !c.after(e); c.add(Calendar.DAY_OF_MONTH, 1)) {
            String k = MainActivity.key(c);
            if (locked(c)) {
                // a locked day is never written, but it is still yesterday for the day after it
                prevKey = k;
                prevAfter = a.shiftsOnL("d_", k);
                continue;
            }
            List<int[]> wishes = a.shiftsOnL("r_", k);
            if (wishes.isEmpty()) { prevKey = null; prevAfter = null; continue; }
            List<int[]> before = a.shiftsOnL("d_", k);
            List<int[]> after = new ArrayList<>(before);
            boolean holds = false;
            boolean any = false;
            for (int[] w : wishes) {
                if (MainActivity.off(w[0])) {
                    if (!every) continue;
                    // a rest day clears the whole day, so it is exactly what must not land on a shift he typed
                    // himself: with empty days only it is held back like any other wish, and the day says so
                    if (!before.isEmpty()) {
                        holds = true;
                        if (!replace) continue;
                    }
                    after = Extras.fillDay(after, w[0], w[1]);
                    any = true;
                    continue;
                }
                if (!take.contains(w[1])) continue;
                if (holds(before, w[1])) {
                    holds = true;
                    // an actual shift he put there by hand is not overwritten unless he says so in the preview
                    if (!replace) continue;
                }
                after = Extras.fillDay(after, w[0], w[1]);
                any = true;
            }
            if (!any) { prevKey = null; prevAfter = null; continue; }
            Day d = new Day((Calendar) c.clone(), k, before, after, holds);
            // yesterday as it will be when this day is written: the day before it in this same fill when that day is
            // being written, its own actual shifts otherwise. Two wishes that clash with each other across midnight are
            // a clash the app would warn about, and the check has to see the pair, not one wish against nothing.
            List<int[]> prev = prevKey != null && MainActivity.key(dayBefore(c)).equals(prevKey) && prevAfter != null
                    ? prevAfter : a.shiftsOnL("d_", MainActivity.key(dayBefore(c)));
            if (d.changed() && !a.clashesFor(k, prev, after).isEmpty()) {
                d.refused = Loc.s(R.string.aw_fill_refused);
            }
            out.add(d);
            prevKey = k;
            prevAfter = d.refused == null ? after : before;
        }
        // and the morning after: a night wished on the 2nd was written in front of a D already on the 3rd, because each
        // day was only ever compared with the one before it. Walked backwards, so a day refused here is seen by the
        // day before it as the shifts it still has.
        for (int i = out.size() - 1; i >= 0; i--) {
            Day d = out.get(i);
            if (!d.changed() || d.refused != null) continue;
            Calendar nc = DataLayer.dayCursor((Calendar) d.date.clone());
            nc.add(Calendar.DAY_OF_MONTH, 1);
            String nk = MainActivity.key(nc);
            Day n = i + 1 < out.size() && out.get(i + 1).key.equals(nk) ? out.get(i + 1) : null;
            List<int[]> next = n != null && n.refused == null ? n.after : a.shiftsOnL("d_", nk);
            for (DataLayer.Clash x : a.clashesFor(nk, d.after, next))
                if (!x.dayA.equals(x.dayB)) { d.refused = Loc.s(R.string.aw_fill_refused); break; }
        }
        return out;
    }

    /** The day before this one, as a day cursor, so a clock change cannot make it the same day twice. */
    static Calendar dayBefore(Calendar c) {
        Calendar p = (Calendar) c.clone();
        p.add(Calendar.DAY_OF_MONTH, -1);
        return DataLayer.dayCursor(p);
    }

    /** One range read per layer for the month on screen: the walk asks for one day at a time, and that is 60 to 90
     *  queries for a month on every calendar draw. */
    void prefetch() {
        a.prefetch("r_", a.periodStart(), a.periodEnd());
        a.prefetch("d_", a.periodStart(), a.periodEnd());
    }

    /** True when the day already holds an actual shift at that record. */
    static boolean holds(List<int[]> day, int hosp) {
        for (int[] x : day) if (!MainActivity.off(x[0]) && x[1] == hosp) return true;
        return false;
    }

    /**
     * True when the month on screen holds a wish that could be applied, which is what draws the control. It stops at
     * the first wish day instead of building the whole month twice: this runs on every calendar draw.
     */
    boolean any() {
        prefetch();
        for (Calendar c = DataLayer.dayCursor(a.periodStart()), e = DataLayer.dayCursor(a.periodEnd());
             !c.after(e); c.add(Calendar.DAY_OF_MONTH, 1)) {
            if (locked(c)) continue;
            List<int[]> wishes = a.shiftsOnL("r_", MainActivity.key(c));
            if (wishes.isEmpty()) continue;
            for (int[] w : wishes) {
                if (!MainActivity.off(w[0])) return true;
                // a rest wish is worth applying only to a day that holds something to clear
                if (!a.shiftsOnL("d_", MainActivity.key(c)).isEmpty()) return true;
            }
        }
        return false;
    }

    /**
     * The write: only the days he left in the preview and only the days that can be written, all inside one batch, with
     * the undo held on the days it touched.
     */
    void apply(List<Day> days, Set<String> dropped) {
        List<String> touched = new ArrayList<>();
        for (Day d : days) if (!dropped.contains(d.key) && d.refused == null && d.changed()) touched.add(d.key);
        if (touched.isEmpty()) {
            android.widget.Toast.makeText(a, Loc.s(R.string.aw_fill_nothing), android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        final java.util.LinkedHashMap<String, String> snap = a.snapDays(touched);
        final List<String> undoDays = touched;
        final boolean wasWishes = a.reqMode;
        a.beginBatch();
        try {
            // the layer trap: saveShifts writes a.pre(), which is "r_" while he stands on the wishes tab, and syncOut
            // returns without doing anything there. The fill writes the actual roster, so the layer flag is cleared
            // before the first write and stays cleared: the sheet lands him on the actual roster anyway.
            a.reqMode = false;
            a.calReq = false;   // the calendar's own layer flag, so the screen he lands on is the actual roster
            for (Day d : days) {
                if (dropped.contains(d.key) || d.refused != null || !d.changed()) continue;
                a.saveShifts(d.key, d.after, false);
                // a shift this fill replaced takes its note with it: the note of a deduction he typed for a shift that
                // is no longer there is a leftover the data check reports, and the pattern fill clears it the same way
                for (int[] x : d.before) if (!Extras.copyBrings(d.after, x)) a.delNote(d.key, x);
            }
        } catch (RuntimeException bx) {
            a.reqMode = wasWishes;
            a.batchFail();
            throw bx;
        } finally {
            a.endBatch();
        }
        a.reqMode = false;
        a.selected.clear();
        a.syncOut();
        a.render();
        a.showUndo(Loc.f(R.string.aw_fill_done, MainActivity.ar(undoDays.size())),
                () -> a.restoreSnap(snap, undoDays));
    }

    /** Builds the preview and shows it; one call that both builds and shows, so a caller cannot forget the second half. */
    android.app.AlertDialog show() {
        android.app.AlertDialog d = build();
        if (d == null) return null;
        d.show();
        d.getWindow().setLayout(-1, -2);
        return d;
    }

    /** The preview: the calendar's own month card, the days he can tap out, and the write under it. */
    android.app.AlertDialog build() {
        final List<Integer> hs = hospitalsInWishes();
        final boolean fromWishes = a.reqMode;
        final List<Day> probe = days(null, false);
        if (probe.isEmpty() && days(null, true).isEmpty()) {
            android.widget.Toast.makeText(a, Loc.s(R.string.aw_fill_nothing), android.widget.Toast.LENGTH_SHORT).show();
            return null;
        }
        final Set<Integer> sel = new HashSet<>(hs);
        final Map<String, List<int[]>> pv = new HashMap<>();
        final Set<String> out = new HashSet<>();

        final LinearLayout box = a.dialogBox();
        android.graphics.drawable.GradientDrawable ground = new android.graphics.drawable.GradientDrawable();
        ground.setColor(sk().card);
        ground.setCornerRadii(new float[]{a.dp(26), a.dp(26), a.dp(26), a.dp(26), 0, 0, 0, 0});
        a.edge(ground, 1, sk().line);
        box.setBackground(ground);
        box.setPadding(a.dp(18), a.dp(10), a.dp(18), a.dp(18) + a.insetBottom);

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

        TextView title = a.tv(Loc.s(fromWishes ? R.string.aw_fill_title_plan : R.string.aw_fill_title),
                UiKit.T_TITLE, sk().txt, true);
        title.setGravity(Gravity.CENTER);
        Loc.direction(title);
        box.addView(title);
        TextView hint = a.tv(Loc.s(R.string.aw_fill_head), UiKit.T_SMALL, sk().muted, false);
        hint.setGravity(Gravity.CENTER);
        Loc.direction(hint);
        hint.setPadding(0, a.dp(6), 0, a.dp(12));
        box.addView(hint);

        final CalendarScreen cs = new CalendarScreen(a);
        cs.pv = pv;
        cs.pvOut = out;
        final LinearLayout holder = new LinearLayout(a);
        holder.setOrientation(LinearLayout.VERTICAL);
        final Calendar ps = a.periodStart(), pe = a.periodEnd(), td = a.today();
        final TextView count = a.tv("", UiKit.T_SMALL, sk().txt, true);
        count.setGravity(Gravity.CENTER);
        Loc.direction(count);
        count.setPadding(0, a.dp(10), 0, a.dp(6));
        final TextView refused = a.tv("", UiKit.T_MICRO, sk().amberTxt, false);
        refused.setGravity(Gravity.CENTER);
        Loc.direction(refused);
        refused.setPadding(0, 0, 0, a.dp(8));

        final boolean[] replace = new boolean[]{false};
        final List<Day>[] cur = new List[]{new ArrayList<Day>()};
        final TextView[] goRef = new TextView[1];
        // the choice row is built inside the redraw and its taps redraw the month: one reference, set below, so the
        // row can reach the refill that exists after it
        final Runnable[] refillRef = new Runnable[1];

        cs.pvRedraw = () -> {
            holder.removeAllViews();
            // the choice comes first because it changes what the month says: it is drawn from the replacing pass, which
            // is the only pass that reaches a day already holding a shift - read from the keeping pass it was never
            // true, so the choice never appeared and a month whose wish days were all taken opened with a dead button
            View choice = choiceRow(sel, replace, refillRef);
            if (choice != null) holder.addView(choice);
            holder.addView(cs.monthCard(ps, pe, td));
            holder.addView(cs.marksKey());
            int will = 0, held = 0, no = 0;
            String firstNo = null;
            for (Day d : cur[0]) {
                if (out.contains(d.key)) continue;
                if (d.refused != null) {
                    no++;
                    if (firstNo == null) firstNo = MainActivity.ar(d.date.get(Calendar.DAY_OF_MONTH));
                    continue;
                }
                if (!d.changed()) continue;
                will++;
                if (d.holdsShift) held++;
            }
            // a count of zero is not a sentence, and «٠ فيهم شيفت بالفعل» is noise: the second half is said only
            // when it has a number in it, and the days are said as days so it never reads «١ يوم»
            count.setText(will > 0
                    ? (held > 0 ? Loc.f(R.string.aw_fill_count, DataLayer.daysWord(will), DataLayer.daysWord(held))
                                : Loc.f(R.string.aw_fill_count_plain, DataLayer.daysWord(will)))
                    : Loc.s(R.string.aw_fill_pick));
            refused.setText(no > 0 ? Loc.f(R.string.aw_fill_refused_line, MainActivity.ar(no), firstNo) : "");
            refused.setVisibility(no > 0 ? View.VISIBLE : View.GONE);
            boolean can = will > 0;
            if (goRef[0] != null) {
                goRef[0].setEnabled(can);
                goRef[0].setClickable(can);
                goRef[0].setBackground(can ? Glass.accent(16, UiKit.solid(sk().cyan)) : a.box(sk().card, sk().line, 16));
                goRef[0].setTextColor(can ? UiKit.inkOnSolid(UiKit.solid(sk().cyan)) : sk().muted);
            }
        };

        final Runnable refill = () -> {
            cur[0] = days(sel, replace[0]);
            pv.clear();
            out.clear();
            // a day the preview refuses is not drawn as if it will be written: it is named in the line under the month
            for (Day d : cur[0]) if (d.changed() && d.refused == null) pv.put(d.key, d.after);
            cs.pvRedraw.run();
        };
        refillRef[0] = refill;

        // the records the wishes name: one tap turns a record on or off, and the month is laid again from that choice
        final TextView[] pills = new TextView[hs.size()];
        if (hs.size() > 1) {
            LinearLayout pick = new LinearLayout(a);
            pick.setGravity(Gravity.CENTER);
            pick.setPadding(0, 0, 0, a.dp(10));
            for (int i = 0; i < hs.size(); i++) {
                final int which = hs.get(i);
                final int idx = i;
                pills[i] = a.pill(a.hospName(which), a.hospColor(which), true);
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
        box.addView(refused);

        final android.app.AlertDialog[] self = new android.app.AlertDialog[1];
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(0, a.dp(8), 0, 0);
        TextView cancel = a.tv(Loc.s(R.string.copy_prev_cancel), UiKit.T_SMALL, sk().muted, true);
        cancel.setPadding(a.dp(4), a.dp(12), a.dp(14), a.dp(12));
        cancel.setOnClickListener(v -> self[0].dismiss());
        a.pressFx(cancel);
        bar.addView(cancel, new LinearLayout.LayoutParams(-2, -2));
        final TextView go = a.pill(Loc.s(R.string.aw_fill_do), sk().cyan, true);
        goRef[0] = go;
        cs.pvRedraw.run();
        go.setGravity(Gravity.CENTER);
        go.setOnClickListener(v -> {
            if (!v.isEnabled()) return;
            List<Day> keep = cur[0];
            self[0].dismiss();
            apply(keep, out);
        });
        a.pressFx(go);
        bar.addView(go, new LinearLayout.LayoutParams(0, a.dp(48), 1));
        box.addView(bar);

        self[0] = a.styled(box);
        android.view.Window dw = self[0].getWindow();
        dw.setLayout(-1, -2);
        android.view.WindowManager.LayoutParams dlp = dw.getAttributes();
        dlp.y = 0;
        dw.setAttributes(dlp);
        return self[0];
    }

    /** The «empty days only / replace» row, or null when no wish day holds a shift he typed. */
    View choiceRow(final Set<Integer> sel, final boolean[] replace, final Runnable[] refillRef) {
        if (!holdsAny(days(sel, true))) return null;
        LinearLayout choice = new LinearLayout(a);
        choice.setGravity(Gravity.CENTER);
        choice.setPadding(0, 0, 0, a.dp(10));
        final TextView onlyEmpty = a.pill(Loc.s(R.string.aw_fill_empty_only), sk().cyan, !replace[0]);
        final TextView replaceAll = a.pill(Loc.s(R.string.aw_fill_replace), sk().mag, replace[0]);
        onlyEmpty.setGravity(Gravity.CENTER);
        replaceAll.setGravity(Gravity.CENTER);
        onlyEmpty.setOnClickListener(v -> {
            replace[0] = false;
            a.setPillOn(onlyEmpty, sk().cyan, true);
            a.setPillOn(replaceAll, sk().mag, false);
            refillRef[0].run();
        });
        replaceAll.setOnClickListener(v -> {
            replace[0] = true;
            a.setPillOn(onlyEmpty, sk().cyan, false);
            a.setPillOn(replaceAll, sk().mag, true);
            refillRef[0].run();
        });
        a.pressFx(onlyEmpty);
        a.pressFx(replaceAll);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, -2, 1);
        p1.setMargins(a.dp(3), 0, a.dp(3), 0);
        choice.addView(onlyEmpty, p1);
        choice.addView(replaceAll, new LinearLayout.LayoutParams(0, -2, 1));
        return choice;
    }

    static boolean holdsAny(List<Day> l) {
        for (Day d : l) if (d.holdsShift && d.changed()) return true;
        return false;
    }
}
