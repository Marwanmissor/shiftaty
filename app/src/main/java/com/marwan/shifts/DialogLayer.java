package com.marwan.shifts;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ImageView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

abstract class DialogLayer extends ExportLayer {

    /**
     * The one red this layer draws with: the delete pill, the leave warning, the clash line. It was written out at
     * every use, and the design sweep counts a colour literal per file, so one red was being counted as nine.
     */
    static final int WARN_RED = 0xFFFF5470;

    /**
     * Per-hospital target: the count of shifts he types, and the 12 / 18 / 24 hours one shift is worth there. The
     * count is the target and the unit only converts, so a chip never rewrites the count (rule 3), exactly as on the
     * Settings page: both editors save through DataLayer.setTarget and setUnit.
     */
    void targetDialog(final int h) { showSheet(SheetFragment.target(h)); }

    /**
     * The target's body for one hospital's period. The sheet's fragment builds it, so a rotation puts the same
     * hospital back with the count he had typed and the chip he had picked, neither saved yet.
     */
    void fillTarget(final SheetFragment sheet, final LinearLayout box, final AlertDialog dlg, final int h,
                    String typedShifts, int typedUnit) {
        this.sheet = sheet;
        box.addView(tv(Loc.s(R.string.s25) + hospName(h), 19, hospText(h), true));
        box.addView(tv(Loc.s(R.string.s26), 12, sk().muted, false));
        TargetCount t0 = target(h);
        // the count as it is stored, not rounded: a fraction such as 50/3 or a small count keeps its value on open
        final String shown0 = t0.isSet() ? targetText(t0) : "";
        // a target in shifts takes a fraction: 8.5 is a real half shift
        final EditText es = fieldFrac(shown0);
        box.addView(tv(Loc.s(R.string.target_shifts), 12, sk().muted, false));
        box.addView(es, gap());
        box.addView(tv(Loc.s(R.string.target_unit), 12, sk().muted, false));
        final int[] unit = {typedUnit > 0 ? typedUnit : unitOf(h)};
        targetTypedUnit = typedUnit;
        LinearLayout ur = new LinearLayout(this);
        final TextView[] ps = new TextView[UNITS.length];
        for (int i = 0; i < UNITS.length; i++) {
            final int fu = UNITS[i];
            final TextView p = pill(MainActivity.ar(fu) + " " + Loc.s(R.string.target_unit_h), sk().acc, unit[0] == fu);
            ps[i] = p;
            p.setOnClickListener(v -> {
                unit[0] = fu;
                targetTypedUnit = fu;
                for (int q = 0; q < ps.length; q++) setPillOn(ps[q], sk().acc, ps[q] == v);
            });
            ur.addView(p, weight());
        }
        box.addView(ur);
        // the primary action of the dialog, so it wears the direction's accent and not the hospital's own colour:
        // a hospital colour is data, and it tells him which hospital a day belongs to
        TextView save = tv(Loc.s(R.string.s27), 15, btnInk(sk().cyan), true);
        save.setGravity(Gravity.CENTER); save.setBackground(btn(sk().cyan)); save.setPadding(dp(8), dp(12), dp(8), dp(12));
        save.setOnClickListener(v -> {
            // a field he never changed saves the count exactly as it was stored, never a rounded copy of it
            TargetCount t = es.getText().toString().equals(shown0) ? t0 : TargetCount.parse(es.getText().toString());
            if (t == null) { es.setError(Loc.s(R.string.target_bad)); return; }
            setUnit(h, unit[0]);
            setTarget(h, t);
            dlg.dismiss(); render();
        });
        box.addView(save);
        targetShiftsField = es;
        if (sheet != null) sheet.watchTarget(es);
        // a count he typed and the rotation caught goes back exactly as he left it
        if (typedShifts != null) es.setText(typedShifts);
    }
    /** A stored count as the field shows it: exact to twelve places, trailing zeros dropped, in the screen's digits. */
    String targetText(TargetCount t) {
        String v = new java.math.BigDecimal(t.num).divide(new java.math.BigDecimal(t.den), 12, java.math.RoundingMode.HALF_EVEN)
                .stripTrailingZeros().toPlainString();
        return Loc.en ? v : Extras.arDigits(v.replace(".", Loc.s(R.string.s285)));
    }
    /** The open target sheet's count field, so a rotation can carry what he typed and has not saved. */
    EditText targetShiftsField;
    /** The chip he picked on the open target sheet and has not saved; 0 while he has not touched one. */
    int targetTypedUnit;
    /** What the sheet is on; -1 is no shift at all, which is what a day left empty by its own delete shows. */
    int selKind = 0, selHosp = 0;
    // snapshot the day before something replaces its shifts (which also drops their attendance status and notes),
    // so the dialog can offer undo for 5 seconds
    /** The day key of the open day sheet, or null. A rotation rebuilds the activity, and the sheet comes back. */
    String openDayKey;

    void dayDialog(final Calendar d) { dayDialog(d, -1, -1); }

    /**
     * The day sheet. rKind and rHosp are the shift it should open on when it is being put back after a rotation;
     * -1 means "whatever the day already holds".
     */
    void dayDialog(final Calendar d, final int rKind, final int rHosp) {
        showSheet(SheetFragment.day(key(d), rKind, rHosp));
    }

    /**
     * Item 5: the quick entry from the calendar. A day with nothing on it opens this instead of the full day sheet:
     * the date, the hospital, the eight codes as large buttons, Save, and a repeat. A day that already carries a shift
     * still opens the full sheet, so nothing that can be edited is hidden behind the short path, and the short path
     * itself keeps a way into the full one.
     */
    void quickEntry(final Calendar d) {
        final String k = key(d);
        final LinearLayout box = dialogBox();
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(sk().card);
        bg.setCornerRadii(new float[]{dp(26), dp(26), dp(26), dp(26), 0, 0, 0, 0});
        edge(bg, 1, sk().line);
        box.setBackground(bg);
        box.setPadding(dp(18), dp(14), dp(18), dp(18) + insetBottom);
        final AlertDialog dlg = styled(box);
        Window dw = dlg.getWindow();
        dw.setLayout(-1, -2);
        WindowManager.LayoutParams dlp = dw.getAttributes();
        dlp.y = 0;
        dw.setAttributes(dlp);
        // nothing is chosen until he chooses it: a sheet that starts on D writes a shift he never asked for
        final int[] state = {-1, sp.getInt("lasthosp", 0)};
        quickLast = null;
        List<Integer> hs = hospitals();
        if (!hs.isEmpty() && !hs.contains(parentOf(state[1]))) state[1] = hs.get(0);
        buildQuick(box, d, k, dlg, state);
        dlg.show();
    }

    /** The last day the quick sheet wrote: its key, its line, and what the day held before, so one tap takes it back. */
    static final class QuickWrite {
        final Calendar day; final String key, line; final java.util.LinkedHashMap<String, String> snap; final int kind, hosp;
        QuickWrite(Calendar day, String key, String line, java.util.LinkedHashMap<String, String> snap, int kind, int hosp) {
            this.day = day; this.key = key; this.line = line; this.snap = snap; this.kind = kind; this.hosp = hosp;
        }
    }
    QuickWrite quickLast;

    /**
     * One tap on a code writes it and the sheet moves to the next empty day. Filling a month used to cost four taps a
     * day: the day, the code, the save, and the next day to find. It is one now, and a slip is one tap to take back.
     */
    void quickWrite(LinearLayout outer, Calendar d, AlertDialog dlg, int[] state, int kind) {
        String k = key(d);
        int hosp = off(kind) ? 0 : state[1];
        java.util.LinkedHashMap<String, String> snap = snapDays(java.util.Collections.singletonList(k));
        List<int[]> l = shiftsOn(k);
        putShift(k, l, kind, hosp);
        saveShifts(k, l);
        if (!off(kind)) sp.edit().putInt("lasthosp", hosp).apply();
        int dow = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        String line = DAYS[dow] + " " + ar(d.get(Calendar.DAY_OF_MONTH)) + " \u00b7 " + KIND_NAME[kind]
                + (off(kind) ? "" : " \u00b7 " + hospNameShort(hosp));
        quickLast = new QuickWrite((Calendar) d.clone(), k, line, snap, kind, hosp);
        render();
        MotionFx.confirm(outer);
        Calendar next = nextEmpty(d);
        // the last empty day is written: there is nothing left to ask, so the sheet closes and says what it did
        if (next == null) {
            dlg.dismiss();
            final QuickWrite w = quickLast;
            showUndo(line, () -> restoreSnap(w.snap, java.util.Collections.singletonList(w.key)));
            return;
        }
        buildQuick(outer, next, key(next), dlg, state);
    }

    /** The next day of this period that holds nothing and may be written, or null when none is left after this one. */
    Calendar nextEmpty(Calendar from) {
        Calendar c = dayCursor(from), last = dayCursor(periodEnd());
        for (c.add(Calendar.DAY_OF_MONTH, 1); !c.after(last); c.add(Calendar.DAY_OF_MONTH, 1))
            // a month already gone is filled the same way: the lock guards the past against the tools, not against him
            if ((ex.locked(from) || !ex.locked(c)) && db().getDay(pre(), key(c)).length() == 0) return (Calendar) c.clone();
        return null;
    }

    /** The quick sheet's body, drawn again on every tap: the sheet keeps nothing the activity does not. */
    void buildQuick(final LinearLayout box, final Calendar d, final String k, final AlertDialog dlg, final int[] state) {
        // rebuilt into a sheet of its own and swapped in at the end: a throw in the middle of a rebuild used to
        // leave the dialog showing an empty box with the scrim still up
        final LinearLayout sheet = dialogBox();
        sheet.setBackground(null);
        sheet.setPadding(0, 0, 0, 0);
        fillQuick(box, sheet, d, k, dlg, state);
        box.removeAllViews();
        box.addView(sheet, new LinearLayout.LayoutParams(-1, -2));
    }

    /** The quick sheet's body. Nothing here touches the shown dialog until it is complete. */
    void fillQuick(final LinearLayout outer, final LinearLayout box, final Calendar d, final String k, final AlertDialog dlg, final int[] state) {
        int dow = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        LinearLayout hd = new LinearLayout(this);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        TextView date = tv(DAYS[dow] + " " + ar(d.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[d.get(Calendar.MONTH)], T_BODY, sk().txt, true);
        hd.addView(date, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = tv("\u2715", T_BODY, sk().muted, true);
        close.setPaddingRelative(dp(14), dp(10), dp(6), dp(10));
        close.setContentDescription(Loc.s(R.string.s8));
        close.setOnClickListener(v -> dlg.dismiss());
        hd.addView(close);
        box.addView(hd, new LinearLayout.LayoutParams(-1, -2));

        // the hospitals exactly as the full day sheet draws them: two to a row, the type shrunk until the name fits,
        // so three or four are all on screen, none cut and none hidden behind a swipe
        List<Integer> hs = hospitals();
        if (!hs.isEmpty()) {
            int half = (getResources().getDisplayMetrics().widthPixels - dp(36)) / 2 - dp(20);
            for (int g = 0; g < hs.size(); g += 2) {
                LinearLayout hr = new LinearLayout(this);
                hr.setPadding(0, dp(10), 0, 0);
                for (int q = g; q < g + 2; q++) {
                    if (q >= hs.size()) { hr.addView(new View(this), weight()); continue; }
                    final int fi = hs.get(q);
                    TextView p = sheetChip("\u25cf " + hospName(fi), parentOf(state[1]) == fi, hospColor(fi));
                    p.setEllipsize(null);
                    p.setTextSize(Math.min(T_MICRO, fitSize(p.getText().toString(), half)));
                    p.setOnClickListener(v -> { state[1] = fi; buildQuick(outer, d, k, dlg, state); });
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                    lp.setMargins(dp(4), 0, dp(4), 0);
                    hr.addView(p, lp);
                }
                box.addView(hr);
            }
        }
        // a hospital with a second track: its two tracks as a row of chips, the same row the day sheet draws, so
        // the quick sheet cannot file a shift under the wrong track (the sealed plan item on fillQuick)
        final int trackParent = parentOf(state[1]);
        if (trackOf(trackParent) >= 0) {
            int halfT = (getResources().getDisplayMetrics().widthPixels - dp(36)) / 2 - dp(20);
            LinearLayout trow = new LinearLayout(this);
            trow.setPadding(0, dp(10), 0, 0);
            final int[] pair = {trackParent, trackOf(trackParent)};
            for (final int fi : pair) {
                TextView p = sheetChip(trackName(fi), state[1] == fi, hospColor(trackParent));
                p.setEllipsize(null);
                p.setTextSize(Math.min(T_MICRO, fitSize(p.getText().toString(), halfT)));
                p.setOnClickListener(v -> { state[1] = fi; buildQuick(outer, d, k, dlg, state); });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                lp.setMargins(dp(4), 0, dp(4), 0);
                trow.addView(p, lp);
            }
            box.addView(trow);
        }

        // the eight codes as large buttons in their own colours: one tap chooses, the second tap on it clears
        TextView kl = tv(Loc.s(R.string.s41), T_MICRO, sk().muted, true);
        kl.setPadding(0, dp(14), 0, dp(6));
        box.addView(kl);
        for (int g = 0; g * 4 < ORDER.length; g++) {
            LinearLayout kr = new LinearLayout(this);
            for (int q = g * 4; q < g * 4 + 4; q++) {
                if (q >= ORDER.length) { kr.addView(new View(this), weight()); continue; }
                final int fi = ORDER[q];
                // a code is a button and not a choice waiting for a save: it takes the hospital's colour, so what the
                // tap writes and what the month will show are the same colour
                TextView p = sheetChip(KIND_NAME[fi], !off(fi), off(fi) ? sk().muted : hospColor(state[1]));
                p.setTextSize(T_TITLE);
                p.setMinimumHeight(dp(54));
                p.setGravity(Gravity.CENTER);
                p.setOnClickListener(v -> quickWrite(outer, d, dlg, state, fi));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                lp.setMargins(dp(4), dp(4), dp(4), dp(4));
                kr.addView(p, lp);
            }
            box.addView(kr);
        }

        final QuickWrite w = quickLast;
        if (w != null) {
            // what the last tap wrote, and the way back from it, in the sheet itself
            LinearLayout done = new LinearLayout(this);
            done.setGravity(Gravity.CENTER_VERTICAL);
            TextView what = tv(w.line, T_SMALL, sk().greenTxt, true);
            what.setMaxLines(2);
            Loc.direction(what);
            done.addView(what, new LinearLayout.LayoutParams(0, -2, 1));
            TextView undo = pill(Loc.s(R.string.s24), sk().acc, false);
            undo.setGravity(Gravity.CENTER);
            undo.setOnClickListener(v -> {
                restoreSnap(w.snap, java.util.Collections.singletonList(w.key));
                quickLast = null;
                buildQuick(outer, w.day, w.key, dlg, state);
            });
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(-2, -2);
            ulp.setMarginStart(dp(10));
            done.addView(undo, ulp);
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
            wlp.topMargin = dp(10);
            box.addView(done, wlp);

            TextView rep = tv(Loc.s(R.string.quick_repeat), T_SMALL, sk().acc, true);
            rep.setGravity(Gravity.CENTER);
            rep.setMinHeight(dp(48));
            rep.setOnClickListener(v -> { dlg.dismiss(); repeatDialog(w.day, w.key, w.kind, w.hosp); });
            pressFx(rep);
            box.addView(rep);
        } else {
            TextView hint = tv(Loc.s(R.string.quick_hint), T_SMALL, sk().muted, false);
            hint.setGravity(Gravity.CENTER);
            hint.setPadding(0, dp(10), 0, 0);
            box.addView(hint);
        }

        TextView close2 = tv(Loc.s(R.string.s23), 16, btnInk(sk().acc), true);
        close2.setGravity(Gravity.CENTER);
        close2.setBackground(btn(sk().acc));
        close2.setMinHeight(dp(48));
        close2.setPadding(dp(8), dp(12), dp(8), dp(12));
        close2.setOnClickListener(v -> dlg.dismiss());
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(12);
        box.addView(close2, slp);

        TextView more = tv(Loc.s(R.string.quick_more), T_SMALL, sk().muted, false);
        more.setMinHeight(dp(48));
        more.setGravity(Gravity.CENTER);
        more.setOnClickListener(v -> { dlg.dismiss(); dayDialog(d); });
        box.addView(more);
    }

    /**
     * The quick sheet's repeat: the rest of the period as days to tick, and the same shift goes on every day he ticks.
     * The day he started from is not in the list and is not touched again.
     */
    void repeatDialog(final Calendar from, final String fromKey, final int kind, final int hosp) {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.quick_repeat), 17, sk().txt, true));
        TextView hint = tv(Loc.s(R.string.quick_repeat_hint), T_MICRO, sk().muted, false);
        hint.setPadding(0, dp(4), 0, dp(8));
        box.addView(hint);
        final java.util.List<String> keys = new java.util.ArrayList<>();
        final java.util.Set<String> tick = new java.util.HashSet<>();
        Calendar c = dayCursor(periodStart()), last = dayCursor(periodEnd());
        while (!c.after(last)) {
            final String k = key(c);
            // a day already locked is not offered: the sheet used to list every day of the period, so a repeat could
            // be written into a day the app refuses to edit anywhere else (the sealed plan item on repeatDialog)
            if (!k.equals(fromKey) && !ex.locked(c)) {
                int dow = (c.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
                final String kk = k;
                TextView row = tv("", T_SMALL, sk().txt, false);
                row.setPadding(dp(4), dp(10), dp(4), dp(10));
                final int dayNo = c.get(Calendar.DAY_OF_MONTH), mm = c.get(Calendar.MONTH), ddow = dow;
                final Runnable paint = () -> {
                    boolean on = tick.contains(kk);
                    row.setText((on ? "\u25CF " : "\u25CB ") + DAYS[ddow] + " " + ar(dayNo) + " " + MONTHS[mm]);
                    row.setTextColor(on ? sk().acc : sk().txt);
                };
                row.setOnClickListener(v -> { if (!tick.remove(kk)) tick.add(kk); paint.run(); });
                paint.run();
                keys.add(kk);
                box.addView(row);
            }
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        TextView ok = tv(Loc.s(R.string.s23), 16, btnInk(sk().acc), true);
        ok.setGravity(Gravity.CENTER); ok.setBackground(btn(sk().acc)); ok.setPadding(dp(8), dp(12), dp(8), dp(12));
        ok.setOnClickListener(v -> {
            // one change, one write: the days are written in a batch, so a tick list of ten days is one save and
            // one sync rather than ten of each (the third review, item 3)
            final java.util.LinkedHashMap<String, String> snap = snapDays(new java.util.ArrayList<>(tick));
            beginBatch();
            try {
                for (String k : tick) {
                    List<int[]> l = shiftsOn(k);
                    putShift(k, l, kind, hosp);
                    saveShifts(k, l, false);
                }
            } catch (RuntimeException bx) { batchFail(); throw bx; } finally { endBatch(); }
            if (!tick.isEmpty() && !off(kind)) sp.edit().putInt("lasthosp", hosp).apply();
            syncOut();
            dlg.dismiss();
            render();
            // the days can be put back: one tap writes several days at once, and the sheet is the only place that
            // knows which ones (the sealed plan item on repeatDialog)
            if (!tick.isEmpty()) showUndo(Loc.s(R.string.s50) + ar(tick.size()) + UiKit.dayWord(tick.size()),
                    () -> restoreSnap(snap, new java.util.ArrayList<>(tick)));
        });
        LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-1, -2);
        ol.topMargin = dp(12);
        box.addView(ok, ol);
        dlg.setCancelable(true);
        // the day this was opened on is already written by the time the sheet appears, so leaving without ticking
        // anything still has to refresh the calendar and the widget: the sheet was the only screen that knew
        // (the beta4 work order, item 8)
        dlg.setOnCancelListener(x -> { syncOut(); render(); });
        dlg.show();
    }

    /**
     * A shift's own clock span, in the one format the app shows a length in. X and the combos end on the clock at
     * their own start, so the span carries the same plus-one the Today screen and the Settings roster row carry.
     */
    static String span(int kind) {
        String plus = TodayScreen.crossesMidnight(kind)
                ? " " + (Loc.rtl ? "+" + MainActivity.ar(1) : "+1") : "";
        return "‪" + TodayScreen.hhmm(ShiftStore.START_MIN[kind]) + " – "
                + TodayScreen.hhmm(ShiftStore.END_MIN[kind]) + plus + "‬";
    }

    /**
     * One row of the day sheet: an Off day by its name, a work shift by its code, its clock span and its hospital.
     * The second and third shifts of a day printed the length in hours while the first printed the clock range, so
     * the sheet broke the no-hours rule on any day with more than one shift (reviewer item 4).
     */
    String shiftLine(int[] s) {
        int kind = s[0];
        if (off(kind)) return "\u25cf " + KIND_NAME[kind];
        return "\u25cf " + KIND_NAME[kind] + " " + span(kind) + " \u00b7 " + hospName(s[1]);
    }

    /**
     * The day sheet's body and dialog, built by the fragment that hosts it: the framework re-creates the fragment
     * after a rotation, and it asks for the sheet again here. Nothing of the sheet lives in the activity any more,
     * so the rotation cannot leave half of it behind.
     */
    AlertDialog daySheet(final SheetFragment f, final String k, final int rKind, final int rHosp) {
        sheet = f;
        selKind = 0; selHosp = sp.getInt("lasthosp", 0); picked = false;
        // open on the shift that is already on that day, so opening a day and pressing Save changes nothing
        List<int[]> ex = shiftsOn(k);
        if (!ex.isEmpty()) { selKind = ex.get(0)[0]; selHosp = off(selKind) ? 0 : ex.get(0)[1]; }
        if (rKind >= 0) { selKind = rKind; selHosp = off(rKind) ? 0 : Math.max(0, rHosp); }
        final LinearLayout box = dialogBox();
        // the sheet draws the day as a bottom sheet, not a floating card: the screen's full width, docked at the
        // foot, and rounded at the top corners only
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(sk().card);
        bg.setCornerRadii(new float[]{dp(26), dp(26), dp(26), dp(26), 0, 0, 0, 0});
        edge(bg, 1, sk().line);
        box.setBackground(bg);
        box.setPadding(dp(18), dp(14), dp(18), dp(18) + insetBottom);
        // a bottom sheet docked to the foot of the screen: the full width, flush with the bottom edge, not a card that
        // sizes to its content and floats mid-screen
        final AlertDialog dlg = styled(box);
        Window dw = dlg.getWindow();
        dw.setLayout(-1, -2);
        WindowManager.LayoutParams dlp = dw.getAttributes();
        dlp.y = 0;
        dw.setAttributes(dlp);
        sheet.selection(selKind, selHosp);
        buildDay(box, PatternLearn.cal(k), k, dlg);
        // the sheet is open for exactly as long as its fragment is: the fragment clears this when it goes
        openDayKey = k;
        return dlg;
    }

    /** Show a sheet over the screens. One at a time: a second one replaces the first instead of stacking on it. */
    void showSheet(SheetFragment f) {
        try {
            android.app.FragmentManager fm = getFragmentManager();
            android.app.FragmentTransaction t = fm.beginTransaction();
            android.app.Fragment prev = fm.findFragmentByTag(SheetFragment.TAG);
            if (prev != null) t.remove(prev);
            t.add(f, SheetFragment.TAG);
            t.commit();
        } catch (Throwable t) {
            // a sheet that fails to open used to do nothing at all: he taps a day and the screen does not answer.
            // A silent catch on a screen he is waiting for is the same as no screen
            android.util.Log.e("shiftaty", "the sheet did not open", t);
            try { android.widget.Toast.makeText(this, Loc.s(R.string.s307), android.widget.Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
        }
    }

    /** The sheet on screen, so the body can hand it what it is showing. Null when nothing is open. */
    SheetFragment sheet;

    /** A sheet has gone. The day key is cleared only when the sheet that went is the one it records. */
    void sheetClosed(SheetFragment f) {
        if (sheet == f) sheet = null;
        if (!f.isDay()) return;
        try {
            // the framework calls this before the fragment leaves the manager, so the sheet that is going is still
            // the one on record: another sheet taking its place in the same transaction is added after this
            android.app.Fragment cur = getFragmentManager().findFragmentByTag(SheetFragment.TAG);
            if (cur == null || cur == f) openDayKey = null;
        } catch (Throwable t) { openDayKey = null; }
    }
    /**
     * The day read again into the sheet's list, and where this shift is on it now, or -1. The sheet can stay open while
     * an answer arrives from a notification, and saving the list it opened with wrote the old day over that answer.
     */
    int fresh(String k, List<int[]> l, int[] s) {
        l.clear();
        l.addAll(shiftsOn(k));
        for (int i = 0; i < l.size(); i++) if (l.get(i)[0] == s[0] && l.get(i)[1] == s[1]) return i;
        return -1;
    }

    /** One shift changed on the day as it is stored now. A shift that is no longer there is left alone. */
    interface Edit { int[] of(int[] now); }
    void editShift(String k, List<int[]> l, int[] s, Edit e) {
        int i = fresh(k, l, s);
        if (i < 0) return;
        l.set(i, e.of(l.get(i)));
        saveShifts(k, l);
    }

    /** The shift with a new mark, answered, keeping the rest and the leave choice it holds now. */
    static int[] marked(int[] now, int status) {
        return ShiftStore.withAnswer(ShiftStore.withLeaveFlag(
                new int[]{now[0], now[1], status, now.length > 3 ? now[3] : -1}, ShiftStore.leaveFlagOf(now)), true);
    }

    /**
     * «تتحسب في التارجت» or «تتخصم من التارجت», with the line that changes with the choice: a deducted
     * leave warns only when it leaves the month under the target. The default is counted, which is his Sednaoui case.
     */
    void leaveChoice(final LinearLayout box, final Calendar d, final String k, final AlertDialog dlg,
                     final List<int[]> l, final int fi, final int[] s0) {
        final int flag = ShiftStore.leaveFlagOf(s0);
        LinearLayout row = new LinearLayout(this);
        row.setPadding(0, dp(8), 0, 0);
        for (int q = 0; q < 2; q++) {
            final int f = q;
            TextView p = sheetChip(q == 0 ? Loc.s(R.string.leave_in_target) : Loc.s(R.string.leave_deduct_target),
                    flag == f, q == 0 ? sk().green : sk().amber);
            p.setTextSize(T_MICRO - 1);
            p.setContentDescription(q == 0 ? Loc.s(R.string.leave_in_target) : Loc.s(R.string.leave_deduct_target));
            p.setOnClickListener(v -> {
                editShift(k, l, s0, x -> ShiftStore.withLeaveFlag(x, f));
                render();
                buildDay(box, d, k, dlg);
            });
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1);
            mlp.setMarginStart(dp(2)); mlp.setMarginEnd(dp(2));
            row.addView(p, mlp);
        }
        box.addView(row);
        // the line: counted, deducted with the target still carried, or deducted and now short. Only the last one is a
        // warning, and it is the same sentence Today prints, read over the period this day belongs to
        String line;
        boolean warn = false;
        if (flag == ShiftStore.LEAVE_COUNTED) line = Loc.s(R.string.leave_counted_line);
        else {
            Calendar ps = PeriodCalc.start(d, startDay(), 0);
            Attendance at = off(s0[0]) ? null : Attendance.of(this, PeriodAgg.of((MainActivity) this, ps, PeriodCalc.end(ps), today()), s0[1]);
            String note = at == null ? null : DataLayer.leaveShortLine(at);
            warn = note != null;
            line = warn ? note : Loc.s(at != null && at.target.isSet() ? R.string.leave_deduct_ok : R.string.leave_deduct_line);
        }
        TextView lv = tv(line, 12, warn ? UiKit.readable(0xFFFF8A3D, sk().card, sk().txt, 4.5) : sk().muted, false);
        lv.setPadding(dp(4), dp(6), dp(4), dp(2));
        Loc.direction(lv);
        box.addView(lv);
    }

    void buildDay(final LinearLayout box, final Calendar d, final String k, final AlertDialog dlg) {
        // every tap inside the sheet redraws it through here, so this is where the sheet learns what is chosen:
        // it keeps its own copy, which is what the save reads when the activity has already gone
        if (sheet != null) sheet.selection(selKind, selHosp);
        box.removeAllViews();
        int dow = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        final List<int[]> l = shiftsOn(k);

        // header: the date on the reading edge, the close at the far end
        LinearLayout hd = new LinearLayout(this);
        hd.setGravity(Gravity.CENTER_VERTICAL);
        // the body step, not the title: the full date at the title size runs out of the sheet's width
        TextView date = tv(DAYS[dow] + " " + ar(d.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[d.get(Calendar.MONTH)] + " " + ar(d.get(Calendar.YEAR)), T_BODY, sk().txt, true);
        // a normal multi-line layout: the single-line BoringLayout mis-measures this Arabic run and clips the weekday
        date.setMaxLines(2);
        hd.addView(date, new LinearLayout.LayoutParams(0, -2, 1));
        // the mark alone: the date needs the width more than the word does
        TextView close = tv("\u2715", T_BODY, sk().muted, true);
        close.setPaddingRelative(dp(14), dp(10), dp(6), dp(10));
        close.setContentDescription(Loc.s(R.string.s8));
        close.setOnClickListener(v -> dlg.dismiss());
        hd.addView(close);
        // the row itself must span the sheet, or the weighted date is squeezed to the close's leftovers
        box.addView(hd, new LinearLayout.LayoutParams(-1, -2));
        // the warning names the two hospitals and the minutes: a bare "there is a clash" told him a day had a
        // problem and left him to find it
        // the travel warning sits in its own block, apart from the rows he edits: read inline it looked like one more
        // line about today, and he read it as two shifts clashing on one day. It is a warning about two days.
        java.util.List<DataLayer.Clash> cls = clashesOn(k);
        if (!cls.isEmpty()) {
            LinearLayout warnBox = new LinearLayout(this);
            warnBox.setOrientation(LinearLayout.VERTICAL);
            // a light wash, not a solid red: the sentence is long, and dark type on a strong red is unreadable
            android.graphics.drawable.GradientDrawable wbg = new android.graphics.drawable.GradientDrawable();
            wbg.setColor(0x1AFF5470);
            wbg.setCornerRadius(dp(sk().m.radiusSmall));
            edge(wbg, 1, 0x33FF5470);
            warnBox.setBackground(wbg);
            warnBox.setPadding(dp(10), dp(8), dp(10), dp(8));
            for (DataLayer.Clash cl : cls) {
                TextView cw = tv(Loc.warn(ex.clashLine(cl)), 13, sk().txt, true);
                cw.setPadding(0, dp(2), 0, dp(2));
                Loc.direction(cw);
                warnBox.addView(cw);
            }
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
            wlp.topMargin = dp(10);
            wlp.bottomMargin = dp(4);
            box.addView(warnBox, wlp);
        }
        if (undoSnap != null && k.equals(undoDay) && android.os.SystemClock.uptimeMillis() - undoAt < 5000) {
            TextView ub = pill(Loc.s(R.string.s28), sk().cyan, true);
            ub.setMinimumHeight(dp(48));
            final long stamp0 = undoAt;
            box.postDelayed(() -> { if (undoAt == stamp0 && undoSnap != null && dlg.isShowing()) { undoSnap = null; buildDay(box, d, k, dlg); } },
                Math.max(100, 5100 - (android.os.SystemClock.uptimeMillis() - undoAt)));
            ub.setOnClickListener(v -> { java.util.Map<String, String> sn = undoSnap; undoSnap = null; restoreSnap(sn, java.util.Collections.singletonList(k)); buildDay(box, d, k, dlg); });
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(-1, -2); ulp.topMargin = dp(8);
            box.addView(ub, ulp);
        }

        // the hospitals as chips, two to a row and the type shrunk to fit, so a long name is never cut
        if (selKind >= 0 && !off(selKind) && !hospitals().isEmpty()) {
            List<Integer> hs1 = hospitals();
            // selHosp may be a track record: the chip that stays lit is its hospital
            if (!hs1.contains(parentOf(selHosp))) selHosp = hs1.get(0);
            int shown = hs1.size();
            int half = (getResources().getDisplayMetrics().widthPixels - dp(36)) / 2 - dp(20);
            for (int g = 0; g < shown; g += 2) {
                LinearLayout hr = new LinearLayout(this);
                hr.setPadding(0, dp(12), 0, 0);
                for (int q = g; q < g + 2; q++) {
                    if (q >= shown) { hr.addView(new View(this), weight()); continue; }
                    final int fi = hs1.get(q);
                    TextView p = sheetChip("\u25cf " + hospName(fi), parentOf(selHosp) == fi, hospColor(fi));
                    p.setEllipsize(null);
                    p.setTextSize(Math.min(T_MICRO, fitSize(p.getText().toString(), half)));
                    p.setOnClickListener(v -> { selHosp = fi; picked = true; buildDay(box, d, k, dlg); });
                    LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, -2, 1);
                    lp2.setMarginStart(dp(4)); lp2.setMarginEnd(dp(4));
                    hr.addView(p, lp2);
                }
                box.addView(hr);
            }
            // a hospital with two tracks: its two tracks as a second row of chips
            final int chosen = parentOf(selHosp);
            if (trackOf(chosen) >= 0) {
                LinearLayout trow = new LinearLayout(this);
                trow.setPadding(0, dp(8), 0, 0);
                final int[] pair = {chosen, trackOf(chosen)};
                for (final int fi : pair) {
                    TextView p = sheetChip(trackName(fi), selHosp == fi, hospColor(chosen));
                    p.setOnClickListener(v -> { selHosp = fi; picked = true; buildDay(box, d, k, dlg); });
                    LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(0, -2, 1);
                    lp3.setMarginStart(dp(4)); lp3.setMarginEnd(dp(4));
                    trow.addView(p, lp3);
                }
                box.addView(trow);
            }
        }

        // «رمز النوبة»: the codes in two rows of four, the chosen one outlined in its own colour
        TextView kl = tv(Loc.s(R.string.s41), T_MICRO, sk().muted, true);
        kl.setPadding(0, dp(12), 0, dp(6));
        box.addView(kl);
        for (int g = 0; g * 4 < ORDER.length; g++) {
            LinearLayout kr = new LinearLayout(this);
            for (int q = g * 4; q < g * 4 + 4; q++) {
                if (q >= ORDER.length) { kr.addView(new View(this), weight()); continue; }
                final int fi = ORDER[q];
                boolean on = selKind == fi;
                TextView p = sheetChip(KIND_NAME[fi], on, off(fi) ? sk().muted : sk().green);
                p.setOnClickListener(v -> { selKind = fi; picked = true; buildDay(box, d, k, dlg); });
                LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(0, -2, 1);
                lp3.setMargins(dp(4), dp(4), dp(4), 0);
                kr.addView(p, lp3);
            }
            box.addView(kr);
        }
        // the hours belong to the type, and the type is what he is choosing here: the line under the codes states the
        // span of the chosen one, so switching N to A to BC moves the time with the choice (his recording, item 3).
        // The day's own shifts keep their own spans on their own rows below.
        if (selKind >= 0 && !off(selKind) && ShiftTimes.timed(selKind)) {
            TextView pick = tv(KIND_NAME[selKind] + " \u00b7 " + span(selKind), T_SMALL, sk().muted, true);
            pick.setPadding(0, dp(8), 0, 0);
            pick.setContentDescription(Loc.s(R.string.day_time) + KIND_NAME[selKind]);
            box.addView(pick);
        }

        // every shift on the day gets its own line, its delete, and for a work shift its own marks and nap card, so a
        // second shift at another hospital is marked on its own and never through the first one's chips
        for (int si = 0; si < l.size(); si++) {
            final int fi = si;
            final int[] s0 = l.get(si);
            LinearLayout tr = new LinearLayout(this);
            tr.setGravity(Gravity.CENTER_VERTICAL);
            tr.setPadding(0, dp(si == 0 ? 14 : 8), 0, 0);
            TextView tt;
            if (si == 0 && !off(s0[0])) {
                tt = tv(Loc.s(R.string.day_time) + span(s0[0]), T_SMALL, sk().txt, true);
            } else {
                tt = tv(shiftLine(s0), si == 0 ? T_SMALL : 14, scText(s0), true);
            }
            tt.setMaxLines(1);
            // item 7: the shift itself is the way into the status sheet
            final int fsi = si;
            tt.setOnClickListener(v -> { dlg.dismiss(); statusSheet(d, k, fsi); });
            tr.addView(tt, new LinearLayout.LayoutParams(0, -2, 1));
            TextView del = tv(Loc.s(R.string.s31), si == 0 ? T_MICRO : 13, UiKit.readable(WARN_RED, sk().card, sk().txt, 4.5), true);
            del.setPaddingRelative(dp(10), dp(8), dp(4), dp(8));
            del.setOnClickListener(v -> {
                undoSnap = snapDays(java.util.Collections.singletonList(k)); undoDay = k; undoAt = android.os.SystemClock.uptimeMillis();
                // the sheet was on the row that has just gone: left naming it, the save found nothing like it on the
                // day and put the shift back with none of its marks and without its note (the review of 54006797)
                boolean was = s0[0] == selKind && (off(s0[0]) || s0[1] == selHosp);
                int at = fresh(k, l, s0);
                if (at >= 0) { delNote(k, s0); l.remove(at); saveShifts(k, l); }
                if (was) { selKind = l.isEmpty() ? -1 : l.get(0)[0]; selHosp = l.isEmpty() || off(selKind) ? 0 : l.get(0)[1]; }
                render(); buildDay(box, d, k, dlg);
            });
            tr.addView(del);
            box.addView(tr);
            if (off(s0[0])) continue;
            final int cur = s0.length > 2 ? s0[2] : 0;
            // the marks as two rows of three: the five statuses and On time, which clears them. On time is the same
            // word and the same tap the Today page offers, so the day sheet answers a begun shift the way the page
            // does instead of leaving him only the ways to say it went wrong (the sealed plan item on the day sheet)
            LinearLayout mr = new LinearLayout(this);
            mr.setPadding(0, dp(8), 0, 0);
            LinearLayout mr2 = new LinearLayout(this);
            mr2.setPadding(0, dp(4), 0, 0);
            for (int q = 0; q < MainActivity.ST_NAME.length + 1; q++) {
                final int fq = q;
                TextView sb3;
                if (q < MainActivity.ST_NAME.length) {
                    sb3 = sheetChip(ST_NAME[q], ShiftStore.has(cur, ShiftStore.ST_BIT[q]), ST_COL[q]);
                    sb3.setTextSize(T_MICRO - 1);
                    sb3.setContentDescription(ST_NAME[q]);
                    sb3.setOnClickListener(v -> {
                        int nq = ShiftStore.toggle(cur, ShiftStore.ST_BIT[fq]);
                        // the leave flag rides on the same entry: a status change must not throw it away, and the tap
                        // is itself the answer, so the entry carries that too
                        editShift(k, l, s0, x -> marked(x, nq));
                        render();
                        if (ShiftStore.has(nq, ShiftStore.ST_DEDUCT) && !ShiftStore.has(cur, ShiftStore.ST_DEDUCT)) { dlg.dismiss(); noteDialog(d, k, new int[]{s0[0], s0[1], nq}); }
                        else buildDay(box, d, k, dlg);
                    });
                } else {
                    // no mark at all is the on-time answer, and it counts as answered like any other
                    sb3 = sheetChip(Loc.s(R.string.ask_ontime), cur == 0, sk().green);
                    sb3.setTextSize(T_MICRO - 1);
                    sb3.setContentDescription(Loc.s(R.string.ask_ontime));
                    sb3.setOnClickListener(v -> {
                        editShift(k, l, s0, x -> marked(x, 0));
                        render();
                        buildDay(box, d, k, dlg);
                    });
                }
                LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1);
                mlp.setMarginStart(dp(2)); mlp.setMarginEnd(dp(2));
                (q < 3 ? mr : mr2).addView(sb3, mlp);
            }
            box.addView(mr);
            box.addView(mr2);
            // a shift that has begun and that nobody has answered yet: the sheet says so in the same word Today uses
            if (ShiftStore.unknown(s0, PeriodAgg.now(), TodayScreen.at(d, ShiftStore.START_MIN[s0[0]])))
                box.addView(tv(Loc.s(R.string.st_unsure), T_MICRO, sk().muted, false));
            // the two options a leave day carries, inline under the shift and on no other screen: is it counted
            // in the target, or deducted from it
            if (ShiftStore.isLeave(cur)) leaveChoice(box, d, k, dlg, l, fi, s0);
            if (ShiftStore.has(cur, ShiftStore.ST_DEDUCT)) {
                String nt1 = note(k, s0);
                TextView nv = tv(Loc.s(R.string.s32) + (nt1.length() > 0 ? nt1 : Loc.s(R.string.s33)), 12, UiKit.readable(WARN_RED, sk().card, sk().txt, 4.5), false);
                box.addView(nv);
            }
            // the nap card: what the shift carries, the way the sheet draws it
            if (ShiftStore.napAllowed(s0[0])) {
                LinearLayout nc = new LinearLayout(this);
                nc.setOrientation(LinearLayout.VERTICAL);
                // a paper card with its hairline, the same card as everything else on the sheet
                nc.setBackground(box(sk().card, sk().line, M.radius));
                nc.setPadding(dp(12), dp(10), dp(12), dp(12));
                LinearLayout.LayoutParams nclp = new LinearLayout.LayoutParams(-1, -2);
                nclp.topMargin = dp(12);
                nc.setLayoutParams(nclp);
                nc.addView(tv(Loc.s(R.string.nap_card_title), T_MICRO, sk().muted, true));
                final int cn = ShiftStore.napOf(s0);
                LinearLayout nr = new LinearLayout(this);
                nr.setPadding(0, dp(8), 0, 0);
                String[] nl = {Loc.s(R.string.nap_none), Loc.s(R.string.nap_window_1), Loc.s(R.string.nap_window_2)};
                for (int q = 0; q < 3; q++) {
                    final int nq2 = q - 1;
                    TextView nb = sheetChip(nl[q], cn == nq2 || (cn < 0 && nq2 < 0), nq2 < 0 ? sk().muted : sk().cyan);
                    nb.setContentDescription(nl[q]);
                    nb.setOnClickListener(v -> {
                        editShift(k, l, s0, x -> ShiftStore.withNap(x, nq2));
                        render(); buildDay(box, d, k, dlg);
                    });
                    LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1);
                    nlp.setMarginStart(dp(3)); nlp.setMarginEnd(dp(3));
                    nr.addView(nb, nlp);
                }
                nc.addView(nr);
                // what the choice does, said under it: he sleeps on this alarm, so the sheet does not leave it implied
                if (cn >= 0 && !reqMode && NapAlarm.on(sp) && NapAlarm.has(s0) && NapAlarm.wakeAt(d, cn) > PeriodAgg.now()) {
                    TextView wl = tv(NapAlarm.setLine(cn), T_MICRO, sk().muted, false);
                    wl.setPadding(0, dp(8), 0, 0);
                    Loc.direction(wl);
                    nc.addView(wl);
                }
                box.addView(nc);
            }
        }

        // one save, the width of the sheet
        TextView save = sheetSave(Loc.s(R.string.saveonly));
        save.setOnClickListener(v -> saveDay(k, l, dlg));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(14);
        box.addView(save, slp);
    }

    /** A chip on the sheet themes: the chosen one is a pale tint with its own hairline, the rest are outlined. */
    /** The largest size at or under the chip's own that still fits the string in one line, so nothing is truncated. */
    float fitSize(String t, int maxPx) {
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Fonts.ui(true));
        float size = T_MICRO;
        p.setTextSize(size * getResources().getDisplayMetrics().scaledDensity);
        while (size > 9 && p.measureText(t) > maxPx) {
            size -= 0.5f;
            p.setTextSize(size * getResources().getDisplayMetrics().scaledDensity);
        }
        return size;
    }

    TextView sheetChip(String t, boolean on, int colour) {
        TextView v = tv(t, T_MICRO, Ctrl.on() ? Ctrl.pillInk(colour, on) : on ? readableOn(colour) : sk().muted, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(8), dp(9), dp(8), dp(9));
        v.setMaxLines(1);
        // a chip label is never cut with dots: it gives up a point of size instead
        if (android.os.Build.VERSION.SDK_INT >= 26)
            v.setAutoSizeTextTypeUniformWithConfiguration(8, T_MICRO, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        v.setBackground(Ctrl.on() ? Ctrl.pillBg(colour, on)
                : on ? tinted(colour, Ctrl.CORNER, false) : box(0x00000000, sk().line, Ctrl.CORNER));
        return v;
    }

    /** The one action at the foot of the sheet: a solid block of the accent colour. */
    TextView sheetSave(String t) {
        int fill = solid(sk().cyan);
        TextView v = tv(t, T_SMALL, Ctrl.on() ? Ctrl.primaryInk(sk().cyan) : inkOnSolid(fill), true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(10), dp(Ctrl.on() ? Ctrl.actionPadV() + 2 : 14), dp(10), dp(Ctrl.on() ? Ctrl.actionPadV() + 2 : 14));
        v.setBackground(Ctrl.on() ? Ctrl.primary(sk().cyan) : box(fill, 0, M.radius));
        return v;
    }

    /** Save: write the selected hospital and shift type, and change nothing when that is already on the day. */
    void saveDay(String k, List<int[]> l, AlertDialog dlg) {
        // nothing is chosen on the day: its last row was deleted and the sheet shows no shift, so the save has
        // nothing to add and only closes
        if (selKind < 0) { picked = false; dlg.dismiss(); return; }
        l.clear();
        l.addAll(shiftsOn(k));
        final int ak = selKind, ah = off(selKind) ? 0 : selHosp;
        // an Off day saved as Off again is cleared; re-picking a work shift that is already there stays a no-op
        if (off(ak)) {
            boolean hadOff = false;
            for (int[] x : l) if (off(x[0])) hadOff = true;
            if (hadOff) {
                final java.util.LinkedHashMap<String, String> sn0 = snapDays(java.util.Collections.singletonList(k));
                for (int i = l.size() - 1; i >= 0; i--) if (off(l.get(i)[0])) { delNote(k, l.get(i)); l.remove(i); }
                saveShifts(k, l);
                picked = false;
                render();
                bumpDay(k);
                showUndo(Loc.s(R.string.s39), () -> restoreSnap(sn0, java.util.Collections.singletonList(k)));
                dlg.dismiss();
                return;
            }
        }
        boolean same = false;
        for (int[] x : l) if (x[0] == ak && (off(ak) || x[1] == ah)) same = true;
        if (!same) {
            final boolean rep = ShiftStore.replaces(l, ak, ah);
            final java.util.LinkedHashMap<String, String> sn = rep ? snapDays(java.util.Collections.singletonList(k)) : null;
            putShift(k, l, ak, ah);
            noteRecent(ak, ah);
            sp.edit().putInt("lasthosp", selHosp).apply();
            saveShifts(k, l);
            picked = false;
            render();
            bumpDay(k);
            if (sn != null) showUndo(Loc.s(R.string.s39), () -> restoreSnap(sn, java.util.Collections.singletonList(k)));
        }
        dlg.dismiss();
    }
    void pickers(LinearLayout box, final Runnable refresh) { pickers(box, refresh, null); }
    void pickers(LinearLayout box, final Runnable refresh, final Runnable instant) {
        if (selKind >= 0 && !off(selKind)) {
            box.addView(tv(Loc.s(R.string.s40), 12, sk().muted, false));
            LinearLayout hr = new LinearLayout(this);
            // selHosp may be a track record: the pill that stays lit is its hospital
            List<Integer> hs1 = hospitals();
            // no hospital at all is a state the app can be in (a fresh install, or every record on another roster),
            // and hs1.get(0) on it threw: the sheet had already been emptied for the rebuild, so what was left was a
            // scrim with nothing under it and no way out
            if (!hs1.isEmpty() && !hs1.contains(parentOf(selHosp))) selHosp = hs1.get(0);
            LinearLayout hr2 = null;
            for (int q = 0; q < hs1.size(); q++) {
                final int fi = hs1.get(q);
                if (q % 2 == 0) { hr2 = new LinearLayout(this); box.addView(hr2); }
                TextView p = pill(hospName(fi), hospColor(fi), parentOf(selHosp) == fi);
                p.setOnClickListener(v -> { selHosp = fi; picked = true; refresh.run(); });
                hr2.addView(p, weight());
                if (q == hs1.size() - 1 && hs1.size() % 2 == 1 && hs1.size() > 1) hr2.addView(new View(this), weight());
            }
            // a hospital with two tracks: its two tracks as a row of pills under the hospital pills
            final int chosen = parentOf(selHosp);
            if (trackOf(chosen) >= 0) {
                LinearLayout trow = new LinearLayout(this);
                final int[] pair = {chosen, trackOf(chosen)};
                for (final int fi : pair) {
                    TextView p = pill(trackName(fi), hospColor(chosen), selHosp == fi);
                    p.setOnClickListener(v -> { selHosp = fi; picked = true; refresh.run(); });
                    trow.addView(p, weight());
                }
                box.addView(trow);
            }
        }
        box.addView(tv(Loc.s(R.string.s41), 12, sk().muted, false));
        for (int g = 0; g * 4 < ORDER.length; g++) {
            LinearLayout kr = new LinearLayout(this);
            for (int q = g * 4; q < g * 4 + 4; q++) {
                if (q >= ORDER.length) { kr.addView(new View(this), weight()); continue; }
                final int fi = ORDER[q];
                TextView p = pill(KIND_NAME[fi], off(fi) ? (fi == 3 ? sk().muted : sk().amber) : sk().green, selKind == fi);
                p.setPadding(dp(4), dp(8), dp(4), dp(8)); p.setMinimumHeight(dp(48));
                p.setOnClickListener(v -> { selKind = fi; picked = true; if (instant != null) instant.run(); else refresh.run(); });
                kr.addView(p, weight());
            }
            box.addView(kr);
        }
    }
    /**
     * Item 7: the status sheet. One shift, and the states this app counts as large one-tap pills: مبكر، متأخر، خصم،
     * إجازة، غياب. A pill writes the state the moment it is tapped, so nothing is a form and nothing is asked for.
     * The note is asked for only while خصم is on, because that is the only state this app keeps a reason for.
     */
    /**
     * Where a figure comes from: every shift of this period that counts for the hospital, and every one that was left
     * out and why. He asked for this because a number he cannot trace is a number he has to take on trust.
     */
    void numberDetail(final int hid) {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.num_detail_title), 19, sk().cyan, true));
        box.addView(tv(hospName(hid), 14, sk().muted, false));
        box.addView(tv(ex.periodLabel(), 12, sk().muted, false));
        // the sheet opens on the exceptions (his decision of 1 January, from the outside review): absence, deduction,
        // late and leave for this hospital only. The shifts that went to plan are behind one disclosure below, because
        // a month of on-time shifts used to bury the two that were deducted.
        final java.util.List<String> absent = new java.util.ArrayList<>(), deduct = new java.util.ArrayList<>(),
                late = new java.util.ArrayList<>(), leave = new java.util.ArrayList<>(),
                attended = new java.util.ArrayList<>(), ahead = new java.util.ArrayList<>();
        final java.util.List<String> absentK = new java.util.ArrayList<>(), deductK = new java.util.ArrayList<>(),
                lateK = new java.util.ArrayList<>(), leaveK = new java.util.ArrayList<>(),
                attendedK = new java.util.ArrayList<>(), aheadK = new java.util.ArrayList<>();
        Calendar todayNoon = DataLayer.dayCursor(today());
        long now = PeriodAgg.now();
        // both ends are days, never a raw period end: that is the shape that drops the last day of a month
        for (Calendar c = DataLayer.dayCursor(periodStart()), end = DataLayer.dayCursor(periodEnd());
             !c.after(end); c.add(Calendar.DAY_OF_MONTH, 1)) {
            String key = MainActivity.key(c);
            for (int[] s : shiftsOn(key)) {
                if (s.length < 2 || s[1] != hid) continue;
                int st = s.length > 2 ? s[2] : 0;
                // a rest day is not a shift and never appears here; a plain leave day is a leave and does
                if (off(s[0]) && !ShiftStore.isLeave(st)) continue;
                String when = MainActivity.DAYS[(c.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7] + " "
                        + ar(c.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[c.get(Calendar.MONTH)];
                String what = when + " \u00b7 " + KIND_NAME[s[0]] + " \u00b7 "
                        + DataLayer.shiftsCount(DataLayer.unitsOf(MainActivity.KIND_HOURS[s[0]], unitOf(hid)));
                String nt = db().getNote("d", key, s[0], s[1]);
                if (ShiftStore.isAbsent(st)) {
                    absent.add(what + (nt == null || nt.length() == 0 ? "" : " \u00b7 " + nt));
                    absentK.add(key);
                } else if (ShiftStore.has(st, ShiftStore.ST_DEDUCT)) {
                    // the deduction is checked before the late mark, so a shift that is both is never hidden under
                    // late - the row carries its reason, or says there is none
                    deduct.add(what + " \u00b7 " + (nt == null || nt.length() == 0
                            ? Loc.s(R.string.num_detail_no_reason) : nt));
                    deductK.add(key);
                } else if (ShiftStore.isLeave(st)) {
                    leave.add(what + (ShiftStore.leaveDeducted(s) ? " \u00b7 " + Loc.s(R.string.num_detail_makeup) : "")
                            + (nt == null || nt.length() == 0 ? "" : " \u00b7 " + nt));
                    leaveK.add(key);
                } else if (ShiftStore.has(st, ShiftStore.ST_LATE)) {
                    late.add(what + (nt == null || nt.length() == 0 ? "" : " \u00b7 " + nt));
                    lateK.add(key);
                } else if (PeriodAgg.dayBegun(c, s[0], todayNoon, now)) {
                    attended.add(what);
                    attendedK.add(key);
                } else {
                    ahead.add(what);
                    aheadK.add(key);
                }
            }
        }
        // the count line: only what is there, and nothing when there is nothing
        StringBuilder sum = new StringBuilder();
        int[] counts = {absent.size(), deduct.size(), late.size(), leave.size()};
        int[] heads = {R.string.num_detail_absent, R.string.num_detail_deduct, R.string.num_detail_late, R.string.num_detail_leave};
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] == 0) continue;
            if (sum.length() > 0) sum.append(" \u00b7 ");
            sum.append(ar(counts[i])).append(' ').append(Loc.s(heads[i]));
        }
        if (sum.length() > 0) {
            TextView line = tv(sum.toString(), 13, sk().cyan, true);
            line.setPadding(0, dp(6), 0, 0);
            box.addView(line);
        } else {
            box.addView(tv(Loc.s(R.string.num_detail_empty), 14, sk().txt, false));
        }
        box.addView(group(R.string.num_detail_absent, absent, absentK));
        box.addView(group(R.string.num_detail_deduct, deduct, deductK));
        box.addView(group(R.string.num_detail_late, late, lateK));
        box.addView(group(R.string.num_detail_leave, leave, leaveK));

        // everything that went to plan, behind one disclosure: attended, then the shifts still ahead
        final LinearLayout rest = new LinearLayout(this);
        rest.setOrientation(LinearLayout.VERTICAL);
        rest.setVisibility(android.view.View.GONE);
        rest.addView(group(R.string.num_detail_attended, attended, attendedK));
        rest.addView(group(R.string.num_detail_ahead, ahead, aheadK));
        LinearLayout toggle = new LinearLayout(this);
        toggle.setGravity(Gravity.CENTER_VERTICAL);
        toggle.setMinimumHeight(dp(48));
        toggle.setPadding(0, dp(14), 0, dp(4));
        final TextView more = tv(Loc.s(R.string.num_detail_show_all), 14, sk().cyan, true);
        // the chevron is its own run: a glyph that means a direction is never left to the paragraph's direction
        final TextView chevron = tv("\u2039", 16, sk().cyan, true);
        Loc.ltrRun(chevron);
        chevron.setPadding(dp(6), 0, 0, 0);
        toggle.addView(more, new LinearLayout.LayoutParams(0, -2, 1));
        toggle.addView(chevron);
        toggle.setContentDescription(Loc.s(R.string.num_detail_show_all));
        android.view.View.OnClickListener openClose = v -> {
            boolean opening = rest.getVisibility() != android.view.View.VISIBLE;
            rest.setVisibility(opening ? android.view.View.VISIBLE : android.view.View.GONE);
            more.setText(Loc.s(opening ? R.string.num_detail_hide_all : R.string.num_detail_show_all));
            chevron.setText(opening ? "\u203a" : "\u2039");
            if (MotionFx.on(this)) {
                rest.setAlpha(0f);
                rest.animate().alpha(1f).setDuration(160).start();
            }
        };
        // the whole row is the control, and the word and the glyph inside it are the same control: a tap on the label
        // used to do nothing because only the box around it carried the listener
        toggle.setOnClickListener(openClose);
        more.setOnClickListener(openClose);
        chevron.setOnClickListener(openClose);
        pressFx(toggle);
        box.addView(toggle);
        box.addView(rest);
        box.addView(ex.closeBtn(new AlertDialog[]{dlg}));
        dlg.show();
        dlg.getWindow().setLayout(dialogWidth(0.92f), -2);
    }

    /**
     * One group of the detail sheet: its head, then a row for each shift. A row opens the day it names, the way a
     * deduction line on the statistics screen already does, and an empty group is left out rather than printed.
     */
    private LinearLayout group(int head, java.util.List<String> lines, final java.util.List<String> keys) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        if (lines.isEmpty()) return b;
        TextView h = tv(Loc.s(head), 13, sk().muted, true);
        h.setPadding(0, dp(8), 0, 0);
        h.setMinHeight(0);
        h.setMinimumHeight(0);
        h.setIncludeFontPadding(false);
        b.addView(h);
        for (int i = 0; i < lines.size(); i++) {
            final String key = i < keys.size() ? keys.get(i) : null;
            // the row is as tall as its own words: the finger's minimum read as a gap in a sheet whose groups mostly
            // hold one row each, and the whole row is still the control (his call, 1 January)
            TextView row = tv(lines.get(i), 14, sk().txt, false);
            row.setPadding(0, dp(4), 0, dp(4));
            row.setMinHeight(0);
            row.setMinimumHeight(0);
            row.setIncludeFontPadding(false);
            if (key != null) {
                row.setOnClickListener(v -> {
                    android.content.Intent in = new android.content.Intent();
                    in.putExtra("day", key);
                    ((MainActivity) this).openDayFromIntent(in);
                });
                pressFx(row);
            }
            b.addView(row);
        }
        return b;
    }

    /**
     * The data check: it names what is wrong with the stored roster and fixes none of it. Every line is something he
     * can act on himself, and nothing here writes anything - a screen that repaired quietly would be worse than the
     * problem it repaired.
     */
    void dataCheck() {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.check_title), 19, sk().cyan, true));
        box.addView(tv(Loc.s(R.string.check_sub), 13, sk().muted, false));
        java.util.List<String> problems = new java.util.ArrayList<>();
        java.util.Map<String, String> all = db().exportAll();
        // every record on the phone, not the roster on screen (reviewer H7): a shift belonging to another roster, or
        // to a track, was called a shift with no hospital - the check reported valid work as missing
        java.util.List<Integer> live = allHids();
        int orphans = 0, dupes = 0, strayNotes = 0;
        for (java.util.Map.Entry<String, String> e : all.entrySet()) {
            String key = e.getKey();
            if (key.startsWith("d_") || key.startsWith("r_")) {
                java.util.List<int[]> rows = ShiftStore.parseAll(e.getValue());
                java.util.Set<String> seen = new java.util.HashSet<>();
                for (int[] x : rows) {
                    // Off is not work at a hospital: an Off day keeps the last hospital he touched, so a hospital
                    // that has left the roster leaves Off days pointing at nothing, and calling that an orphan is a
                    // false alarm about valid rest days (the sealed plan's dataCheck item)
                    if (!off(x[0]) && !live.contains(x[1])) orphans++;
                    if (!seen.add(x[0] + ":" + x[1])) dupes++;
                }
            }
        }
        for (java.util.Map.Entry<String, String> e : all.entrySet()) {
            String key = e.getKey();
            if (!key.startsWith("n_")) continue;
            // n_<date>_<kind><hosp> or n_r_<date>_<kind><hosp>
            String rest = key.substring(2);
            String day = rest.startsWith("r_") ? rest.substring(2) : rest;
            int us = day.lastIndexOf('_');
            if (us < 0 || us + 3 > day.length()) continue;
            String rowKey = (rest.startsWith("r_") ? "r_" : "d_") + day.substring(0, us);
            String rows = all.get(rowKey);
            String tag = day.substring(us + 1);
            boolean found = false;
            if (rows != null) for (int[] x : ShiftStore.parseAll(rows))
                if (("" + x[0] + ShiftStore.idChar(x[1])).equals(tag)) { found = true; break; }
            if (!found) strayNotes++;
        }
        if (orphans > 0) problems.add(Loc.f(R.string.check_orphans, ar(orphans)));
        if (dupes > 0) problems.add(Loc.f(R.string.check_dupes, ar(dupes)));
        if (strayNotes > 0) problems.add(Loc.f(R.string.check_notes, ar(strayNotes)));
        if (problems.isEmpty()) box.addView(tv(Loc.s(R.string.check_ok), 14, sk().green, false));
        else for (String p : problems) box.addView(tv(p, 14, sk().txt, false));
        box.addView(tv(Loc.s(R.string.check_no_fix), 12, sk().muted, false));
        box.addView(ex.closeBtn(new AlertDialog[]{dlg}));
        dlg.show();
        dlg.getWindow().setLayout(dialogWidth(0.92f), -2);
    }

    /**
     * The end-of-month review: what is still open before the month closes, per hospital. It lists, it does not
     * decide - a shift nobody answered, a deduction with no reason beside it, and when the last backup was made.
     */
    void monthReview() {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.review_title), 19, sk().cyan, true));
        box.addView(tv(Loc.s(R.string.review_sub), 13, sk().muted, false));
        Calendar c = DataLayer.dayCursor(periodStart()), end = DataLayer.dayCursor(periodEnd());
        int[] unanswered = new int[ShiftStore.MAX_IDS], noReason = new int[ShiftStore.MAX_IDS];
        Calendar td = today();
        while (!c.after(end)) {
            // both sides are day cursors: the walk runs at noon and today is a real clock, so at nine in the morning
            // today sat before the walk and the review broke before reading it, calling the month all closed
            if (c.after(DataLayer.dayCursor(td))) break;   // a day that has not happened yet has nothing to answer
            String key = MainActivity.key(c);
            for (int[] s : shiftsOn(key)) {
                if (s.length < 2 || off(s[0])) continue;
                int st = s.length > 2 ? s[2] : 0;
                // «في الميعاد» is an answer with no mark on it: the flag is what keeps that shift out of this list.
                // Whether a shift is unanswered is ShiftStore.unknown, the same rule Today shows on the row: this
                // list counted today's shift from midnight while Today waited for it to begin, so the two screens
                // disagreed about the same shift on the same day.
                if (ShiftStore.unknown(s, PeriodAgg.now(), TodayScreen.at(c, ShiftStore.START_MIN[s[0]]))) unanswered[s[1]]++;
                else if (ShiftStore.has(st, ShiftStore.ST_DEDUCT) && note(key, s).trim().length() == 0) noReason[s[1]]++;
            }
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        boolean any = false;
        // one line per record, tracks included (reviewer H7): the counts were filled for every entry and printed for
        // the hospitals only, so a track's unanswered shifts were counted and then never shown
        for (int h : records()) {
            if (unanswered[h] == 0 && noReason[h] == 0) continue;
            any = true;
            if (unanswered[h] > 0)
                box.addView(tv(Loc.f(R.string.review_unanswered, hospName(h), ar(unanswered[h])), 14, sk().txt, false));
            if (noReason[h] > 0)
                box.addView(tv(Loc.f(R.string.review_no_reason, hospName(h), ar(noReason[h])), 14, sk().txt, false));
        }
        if (!any) box.addView(tv(Loc.s(R.string.review_ok), 14, sk().green, false));
        // the later of the two stamps (reviewer H7): the weekly copy was invisible here while the Tools screen and
        // the reminder both read both of them
        long last = lastBackupAt();
        box.addView(tv(last == 0 ? Loc.s(R.string.review_no_backup)
                : Loc.f(R.string.review_backup, whenText(last)), 13, sk().muted, false));
        box.addView(ex.closeBtn(new AlertDialog[]{dlg}));
        dlg.show();
        dlg.getWindow().setLayout(dialogWidth(0.92f), -2);
    }

    /** A past moment as a short line: «٢١ ديسمبر ١١:٤٠ مساءً» is more than this needs, so the day and the hour do. */
    String whenText(long stamp) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(stamp);
        return MainActivity.ar(c.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[c.get(Calendar.MONTH)] + " "
                // two digits on both sides: a backup at 9:05 read 9:5, which is a different time (the sealed plan
                // item on whenText)
                + two(c.get(Calendar.HOUR_OF_DAY)) + ":" + two(c.get(Calendar.MINUTE));
    }

    /** A clock figure as two digits in the language of the screen: 9 becomes 09, and in Arabic ٩ becomes ٠٩. */
    private String two(int v) {
        String s = MainActivity.ar(v);
        return s.length() < 2 ? MainActivity.ar(0) + s : s;
    }

    /** One block of the number-detail sheet: its heading and its lines, or that there are none. */
    private LinearLayout part(String head, java.util.List<String> lines) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setPadding(0, dp(12), 0, 0);
        b.addView(tv(head, 13, sk().muted, true));
        if (lines.isEmpty()) {
            b.addView(tv(Loc.s(R.string.num_detail_none), 13, sk().muted, false));
            return b;
        }
        for (String l : lines) b.addView(tv(l, 14, sk().txt, false));
        return b;
    }

    void statusSheet(final Calendar d, final String k, final int si) {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        buildStatus(box, d, k, si, dlg);
        dlg.show();
        dlg.getWindow().setLayout(dialogWidth(0.92f), -2);
    }

    void buildStatus(final LinearLayout box, final Calendar d, final String k, final int si, final AlertDialog dlg) {
        // the same swap-in as the other sheets: the shown dialog is only touched once the body is complete
        final LinearLayout sheet = dialogBox();
        sheet.setBackground(null);
        sheet.setPadding(0, 0, 0, 0);
        fillStatus(box, sheet, d, k, si, dlg);
        box.removeAllViews();
        box.addView(sheet, new LinearLayout.LayoutParams(-1, -2));
    }

    /** The status sheet's body. Nothing here touches the shown dialog until it is complete. */
    void fillStatus(final LinearLayout outer, final LinearLayout box, final Calendar d, final String k, final int si, final AlertDialog dlg) {
        List<int[]> l = shiftsOn(k);
        if (si < 0 || si >= l.size()) { dlg.dismiss(); return; }
        int[] s0 = l.get(si);
        final int cur = s0.length > 2 ? s0[2] : 0;
        int dow = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        TextView title = tv(off(s0[0]) ? KIND_NAME[s0[0]] : KIND_NAME[s0[0]] + " · " + hospName(s0[1]), T_BODY, sk().txt, true);
        box.addView(title);
        TextView sub = tv(DAYS[dow] + " " + ar(d.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[d.get(Calendar.MONTH)], T_MICRO, sk().muted, false);
        sub.setPadding(0, dp(2), 0, dp(10));
        box.addView(sub);
        // the five states this app counts, in its own colours, one tap each: a second tap takes the state off
        for (int g = 0; g < 2; g++) {
            LinearLayout row = new LinearLayout(this);
            for (int q = g * 3; q < g * 3 + 3; q++) {
                if (q >= ShiftStore.ST_BIT.length) { row.addView(new View(this), weight()); continue; }
                final int fi = q, bit = ShiftStore.ST_BIT[q];
                TextView p = pill(ST_NAME[q], ST_COL[q], ShiftStore.has(cur, bit));
                p.setPadding(dp(4), dp(10), dp(4), dp(10));
                p.setMinimumHeight(dp(52));
                p.setGravity(Gravity.CENTER);
                p.setOnClickListener(v -> {
                    List<int[]> ll = shiftsOn(k);
                    if (si >= ll.size()) { dlg.dismiss(); return; }
                    int[] x = ll.get(si);
                    int now = x.length > 2 ? x[2] : 0;
                    int next = ShiftStore.toggle(now, bit);
                    ll.set(si, ShiftStore.withAnswer(ShiftStore.withLeaveFlag(
                            new int[]{x[0], x[1], next, x.length > 3 ? x[3] : -1}, ShiftStore.leaveFlagOf(x)), true));
                    saveShifts(k, ll);
                    render();
                    buildStatus(outer, d, k, si, dlg);
                });
                row.addView(p, weight());
            }
            box.addView(row);
        }
        // the reason, and only for خصم: this app keeps a note, not a separate amount, and nothing else is asked
        if (ShiftStore.has(cur, ShiftStore.ST_DEDUCT)) {
            TextView nl = tv(Loc.s(R.string.s42), T_MICRO, sk().muted, true);
            nl.setPadding(0, dp(14), 0, dp(6));
            box.addView(nl);
            final EditText e = field(note(k, s0), false);
            box.addView(e, gap());
            TextView save = tv(Loc.s(R.string.s27), 16, btnInk(sk().acc), true);
            save.setGravity(Gravity.CENTER); save.setBackground(btn(sk().acc)); save.setPadding(dp(8), dp(12), dp(8), dp(12));
            save.setOnClickListener(v -> {
                String t = e.getText().toString().trim();
                if (t.length() > NOTE_MAX) { refuse(e, Loc.s(R.string.note_long)); return; }
                List<int[]> ll = shiftsOn(k);
                if (si < ll.size()) setNote(k, ll.get(si), t);
                dlg.dismiss();
                render();
            });
            box.addView(save);
        }
    }

    /** A note is a line or two about a shift; this is far past that and still small enough to keep in a day entry. */
    static final int NOTE_MAX = 2000;

    void noteDialog(final Calendar d, final String k, final int[] s) {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        box.addView(tv(Loc.s(R.string.s42), 19, UiKit.readable(WARN_RED, sk().card, sk().txt, 4.5), true));
        final EditText e = field(note(k, s), false);
        box.addView(e, gap());
        TextView save = tv(Loc.s(R.string.s27), 17, btnInk(WARN_RED), true);
        save.setGravity(Gravity.CENTER); save.setBackground(btn(WARN_RED)); save.setPadding(dp(8), dp(14), dp(8), dp(14));
        save.setOnClickListener(v -> {
            // the note is kept as he typed it: a comma or a tilde in «50,000» is part of the amount. A note past
            // the cap is refused with the reason rather than cut short behind his back.
            String t = e.getText().toString().trim();
            if (t.length() > NOTE_MAX) { refuse(e, Loc.s(R.string.note_long)); return; }
            setNote(k, s, t);
            dlg.dismiss(); render(); dayDialog(d);
        });
        box.addView(save);
        dlg.show();
        dlg.getWindow().setLayout(dialogWidth(0.92f), -2);
    }
    void bulkDialog() {
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        buildBulk(box, dlg);
        dlg.show();
        dlg.getWindow().setLayout(dialogWidth(0.92f), -2);
    }
    void buildBulk(final LinearLayout box, final AlertDialog dlg) {
        // built into a sheet of its own and swapped in at the end: a rebuild that throws used to leave the dialog
        // showing an empty box with the scrim still up, which is a screen he cannot get out of
        final LinearLayout sheet = dialogBox();
        sheet.setBackground(null);
        sheet.setPadding(0, 0, 0, 0);
        fillBulk(box, sheet, dlg);
        box.removeAllViews();
        box.addView(sheet, new LinearLayout.LayoutParams(-1, -2));
    }

    /** The bulk sheet's body. Nothing here touches the shown dialog until it is complete. */
    void fillBulk(final LinearLayout outer, final LinearLayout box, final AlertDialog dlg) {
        // the day sheet can be on no shift at all; a bulk add still starts on the first code
        if (selKind < 0) { selKind = 0; selHosp = sp.getInt("lasthosp", 0); }
        box.addView(tv(Loc.s(R.string.s48) + ar(selected.size()) + UiKit.dayWord(selected.size()), 19, sk().cyan, true));
        pickers(box, new Runnable() { public void run() { buildBulk(outer, dlg); } });
        TextView add = tv(Loc.s(R.string.s49) + ar(selected.size()) + UiKit.dayWord(selected.size()), 17, btnInk(sk().cyan), true);
        add.setGravity(Gravity.CENTER);
        add.setBackground(btn(sk().cyan));
        add.setPadding(dp(8), dp(14), dp(8), dp(14));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2); ap.topMargin = dp(12);
        add.setOnClickListener(v -> {
            int kind = selKind, hosp = off(selKind) ? 0 : selHosp;
            final List<String> tk = new ArrayList<>(selected);
            final java.util.LinkedHashMap<String, String> snap = snapDays(tk);
            beginBatch(); try {
            for (String kk : tk) {
                List<int[]> ll = shiftsOn(kk);
                putShift(kk, ll, kind, hosp); saveShifts(kk, ll, false);
            }
            } catch (RuntimeException bx) { batchFail(); throw bx; } finally { endBatch(); }
            syncOut();
            selected.clear(); selMode = false; dlg.dismiss(); render();
            showUndo(Loc.s(R.string.s50) + ar(tk.size()) + UiKit.dayWord(tk.size()), () -> restoreSnap(snap, tk));
        });
        // the way to set them one by one: a quiet line in the band the sheet already leaves empty between the shift
        // grid and the save, on the reading side of the sheet - right in Arabic, left in English. It is not a button
        // and it takes no room from anything above it: the sheet's own layout is untouched.
        TextView custom = tv(Loc.s(R.string.custom_open), 14, sk().cyan, false);
        custom.setGravity(Gravity.START);
        custom.setPadding(dp(2), dp(10), dp(2), dp(6));
        custom.setOnClickListener(v -> { customDialog(); dlg.dismiss(); });
        box.addView(custom);
        box.addView(add, ap);
    }
    // ---------- the custom panel: one row per selected day, each with its own hospital and shift ----------
    /** Each selected day's own pair while the panel is open: {kind, hospital}. Null while it is closed. */
    java.util.LinkedHashMap<String, int[]> customChosen;
    /** The day whose choices are open in the panel, or null while the same-for-all pair is being set. */
    String customEditing;

    void customDialog() {
        customChosen = null;
        customEditing = null;
        final LinearLayout box = dialogBox();
        final AlertDialog dlg = styled(box);
        buildCustom(box, dlg);
        dlg.show();
        dlg.getWindow().setLayout(dialogWidth(0.92f), -2);
    }

    void buildCustom(final LinearLayout outer, final AlertDialog dlg) {
        final LinearLayout sheet = dialogBox();
        sheet.setBackground(null);
        sheet.setPadding(0, 0, 0, 0);
        fillCustom(outer, sheet, dlg);
        outer.removeAllViews();
        outer.addView(sheet, new LinearLayout.LayoutParams(-1, -2));
    }

    /** The pair the pickers are holding goes back to the line it was opened from: all the days, or the one. */
    private void writeEditing() {
        if (customChosen == null) return;
        int[] pair = new int[]{selKind, off(selKind) ? 0 : selHosp};
        if (customEditing == null) for (String k : customChosen.keySet()) customChosen.put(k, pair);
        else if (customChosen.containsKey(customEditing)) customChosen.put(customEditing, pair);
    }

    /** A box in the panel: the chosen one is the accent, the other is quiet, and both carry a chevron. */
    TextView cdBox(String text, boolean on) {
        TextView t = tv(text + "  \u25BE", 14, on ? btnInk(sk().cyan) : sk().txt, true);
        t.setGravity(Gravity.CENTER);
        t.setMaxLines(1);
        t.setBackground(new Glass.Soft(UiKit.solid(on ? sk().cyan : sk().hdr), 0, 0));
        t.setPadding(dp(10), dp(9), dp(10), dp(9));
        return t;
    }

    /** The day's own line: its number and weekday, then its hospital and its shift. The day column is not a choice. */
    LinearLayout cdRow(final String k, final Runnable rerun) {
        int[] pr = customChosen.get(k);
        // Calendar, not the newer date type: the app runs on Android 5 (minSdk 21) with no desugaring, so the newer
        // one is a NoClassDefFoundError the first time this panel opens on a 5, 6 or 7 phone
        Calendar ld = ex.parseKey(k);
        int wd = ld.get(Calendar.DAY_OF_WEEK) % 7;
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(5), 0, dp(5));
        LinearLayout badge = new LinearLayout(this);
        badge.setOrientation(LinearLayout.VERTICAL);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(new Glass.Soft(sk().hdr, 0, 0));
        badge.setPadding(dp(8), dp(5), dp(8), dp(5));
        // both lines take the badge's whole width and sit on its centre: left to themselves they packed to one edge
        // and the number and the weekday ended up on opposite sides of the box.
        TextView dnum = tv(ar(ld.get(Calendar.DAY_OF_MONTH)), 15, sk().txt, true);
        dnum.setGravity(Gravity.CENTER);
        dnum.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        badge.addView(dnum);
        TextView dwd = tv(DAYS_SHORT[wd], 11, sk().muted, false);
        dwd.setGravity(Gravity.CENTER);
        dwd.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        badge.addView(dwd);
        row.addView(badge, new LinearLayout.LayoutParams(dp(58), -2));
        boolean isOff = off(pr[0]);
        TextView h = cdBox(isOff ? "\u2014" : hospName(pr[1]), !isOff);
        h.setOnClickListener(v -> { selKind = pr[0]; selHosp = pr[1]; customEditing = k; rerun.run(); });
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, -2, 1);
        hlp.setMarginStart(dp(8));
        row.addView(h, hlp);
        TextView sh = cdBox(kindLbl(pr), true);
        sh.setOnClickListener(v -> { selKind = pr[0]; selHosp = pr[1]; customEditing = k; rerun.run(); });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(78), -2);
        slp.setMarginStart(dp(6));
        row.addView(sh, slp);
        return row;
    }

    void fillCustom(final LinearLayout outer, final LinearLayout box, final AlertDialog dlg) {
        // the day sheet can be on no shift at all; the panel still starts on the first code
        if (selKind < 0) { selKind = 0; selHosp = sp.getInt("lasthosp", 0); }
        if (customChosen == null) {
            customChosen = new java.util.LinkedHashMap<>();
            for (String k : selected) customChosen.put(k, new int[]{selKind, off(selKind) ? 0 : selHosp});
        }
        final Runnable rerun = () -> { writeEditing(); buildCustom(outer, dlg); };
        // the count is the list's own: the header, the save and the rows all read one number, so a row cannot appear
        // that neither of them knows about.
        final int dayCount = customChosen.size();
        // the way back to the multi-day screen, on the reading side above the title: it closes this panel and saves
        // nothing, so the days he picked are still picked when the sheet comes back
        TextView back = tv((Loc.rtl ? "\u2192 " : "\u2190 ") + Loc.s(R.string.setup_back), 13, sk().muted, false);
        // the side is named outright: inside a dialog the resolved START can still come back as the left edge
        back.setGravity(Loc.rtl ? Gravity.RIGHT : Gravity.LEFT);
        back.setPadding(dp(2), 0, dp(2), dp(8));
        back.setOnClickListener(v -> { customChosen = null; customEditing = null; dlg.dismiss(); bulkDialog(); });
        box.addView(back);
        box.addView(tv(Loc.f(R.string.custom_title, ar(dayCount), UiKit.dayWord(dayCount)), 19, sk().cyan, true));
        TextView hint = tv(Loc.s(R.string.custom_hint), 13, sk().muted, false);
        hint.setPadding(0, dp(4), 0, dp(10));
        box.addView(hint);
        // no same-for-all row: the rows below already carry the values, and a second way to set them was a second
        // thing to keep true (his words, 27 December). The panel opens straight onto the days.
        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        for (String k : new ArrayList<>(customChosen.keySet())) {
            rows.addView(cdRow(k, rerun));
            if (k.equals(customEditing)) pickers(rows, rerun);
        }
        // the rows go straight into the sheet: styled() already scrolls, and a second scroller inside it with a fixed
        // 300dp height fought the first one, so a long list could not be scrolled to its end (the sealed plan item on
        // fillCustom)
        box.addView(rows, new LinearLayout.LayoutParams(-1, -2));
        TextView save = tv(Loc.f(R.string.custom_save, ar(dayCount), UiKit.dayWord(dayCount)), 17, btnInk(sk().cyan), true);
        save.setGravity(Gravity.CENTER);
        save.setBackground(btn(sk().cyan));
        save.setPadding(dp(8), dp(14), dp(8), dp(14));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(12);
        save.setOnClickListener(v -> {
            writeEditing();
            final java.util.LinkedHashMap<String, int[]> plan = new java.util.LinkedHashMap<>(customChosen);
            final List<String> tk = new ArrayList<>(plan.keySet());
            final java.util.LinkedHashMap<String, String> snap = snapDays(tk);
            beginBatch();
            try {
                for (String kk : tk) {
                    int[] pr = plan.get(kk);
                    List<int[]> ll = shiftsOn(kk);
                    putShift(kk, ll, pr[0], pr[1]);
                    saveShifts(kk, ll, false);
                }
            } catch (RuntimeException bx) { batchFail(); throw bx; } finally { endBatch(); }
            syncOut();
            customChosen = null;
            customEditing = null;
            selected.clear();
            selMode = false;
            dlg.dismiss();
            render();
            showUndo(Loc.s(R.string.s50) + ar(tk.size()) + UiKit.dayWord(tk.size()), () -> restoreSnap(snap, tk));
        });
        box.addView(save, sp);
    }

    /** A collapsible block inside a dialog: tap the header to open or close; returns the body to add views to. */
}
