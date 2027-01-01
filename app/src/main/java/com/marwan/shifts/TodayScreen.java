package com.marwan.shifts;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Calendar;
import java.util.List;

/**
 * Tab 1: what matters today, in the shape the direction sheets drew it.
 *
 * One card for the shift in hand (which shift, when it starts or ends, how long it is, and the two chips he
 * reaches for: his attendance and the nap window), the prayer strip with the coming prayer lit, and one line
 * for the two hospitals' balances. The week strip, the next-shift card and the fatigue card that 4.4.4 stacked
 * here are gone from this screen because the sheets do not show them; the month, the stats and the day sheet
 * still carry that information.
 */
class TodayScreen extends Screen {
    TodayScreen(MainActivity a) { super(a); }

    /** The look resolved when the theme was applied: this screen reads it and never a static field of its own. */
    UiKit.Skin sk() { return UiKit.skin(); }

    @Override void build(LinearLayout root) {
        Calendar td = a.today();
        buildPanel(root, td);
    }

    /** The kind in the word he uses for it: داي and نايت in Arabic, Day and Night in English. */
    static String kindWord(int k) {
        String n = MainActivity.KIND_NAME[k];
        if ("D".equals(n)) return Loc.s(R.string.kw_d);
        if ("N".equals(n)) return Loc.s(R.string.kw_n);
        return n;
    }

    /**
     * The letter the strip puts over each day: the one that tells the days apart, Saturday first, the way the
     * sheet sets them. The first letter is useless in Arabic - six of the seven names start with an alif.
     */
    static String dayLetter(int wd) {
        if (Loc.en) return DAY_LETTER_EN[wd % 7];
        return DAY_LETTER[wd % 7];
    }

    static final String[] DAY_LETTER = {"س", "ح", "ن", "ث", "ر", "خ", "ج"};
    /** The first letter is not enough in English either: Saturday and Sunday, Tuesday and Thursday share one. */
    static final String[] DAY_LETTER_EN = {"Sa", "Su", "M", "Tu", "W", "Th", "F"};

    /**
     * The short code the roster uses for a kind. D and N stay D and N in both languages: they are the shift's own
     * symbols, the same letters the roster and the hospital's own sheet print, and translating them to د and ن made
     * the same shift read as two different things on two screens (his decision, 23 Dec).
     */
    static String kindCode(int k) { return MainActivity.KIND_NAME[k]; }

    void chipBtn(LinearLayout row, String t, int stv, int bit, int on, final Runnable tap) {
        chipBtn(row, t, (stv & bit) != 0, on, tap);
    }

    /** A chip whose selected state is stated, for «في الميعاد»: on time is the absence of a mark, not a bit. */
    void chipBtn(LinearLayout row, String t, boolean sel, int on, final Runnable tap) {
        // the label sits on a fill of its own colour, so it takes the ink that reads on that fill in either theme
        TextView ch = a.tv(t, UiKit.T_SMALL, Ctrl.on() ? Ctrl.pillInk(on, sel) : sel ? UiKit.inkOnSolid(on) : sk().txt, sel);
        ch.setGravity(Gravity.CENTER);
        // the chip is the height of every other control in the language: a 14dp corner on a 30dp chip is half its
        // height and reads as the capsule the language rules out, which is exactly what the render showed
        // the state grid runs a little smaller than the language's own control height, and wraps its own text: a
        // stated height clipped the word at a large font scale, and this is the one row that must never do that
        ch.setMinHeight(dp(Ctrl.on() ? Math.round(Ctrl.pillHeight() * 0.82f) : 0));
        ch.setPadding(dp(6), dp(Ctrl.on() ? 4 : 7), dp(6), dp(Ctrl.on() ? 4 : 7));
        // the status chips are the look's pills, not a fixed 14: they were the last round thing on a sharp look's
        // Today screen
        ch.setBackground(Ctrl.on() ? Ctrl.pillBg(on, sel) : sel ? Glass.solidBox(sk().m.radiusPill, on, 0, 0)
                : Glass.solidBox(sk().m.radiusPill, 0, UiKit.al(0x30, sk().muted), 1));
        // one line, always: a label that wrapped would make one chip taller than its neighbours and the grid ragged,
        // so at the largest font scale the word gives up a point of size instead of the grid giving up its shape
        ch.setMaxLines(1);
        // autosize is API 26: these chips are added once the shift has started, so on Android 5 to 7 this line was a
        // NoSuchMethodError the moment a shift began, and the whole Today screen went with it
        if (android.os.Build.VERSION.SDK_INT >= 26)
            ch.setAutoSizeTextTypeUniformWithConfiguration(8, UiKit.T_SMALL, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        ch.setContentDescription(t);
        ch.setOnClickListener(v -> tap.run());
        a.pressFx(ch);
        // the height is stated, not left to the text: a 14dp corner on a 30dp chip is half the height and reads as
        // the capsule this language rules out, which is exactly what the render showed
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMarginEnd(dp(6));
        row.addView(ch, lp);
    }

    /** One hospital's attendance and coverage for the period on screen: the figures every row here reads. */
    Attendance attendanceAt(PeriodAgg g, int h) { return Attendance.of(a, g, h); }

    /**
     * One row per hospital, in the order the app lists them, each answering two separate questions: what he
     * attended of the shifts in the roster (the figure, and the ring), and how the roster compares with the target
     * (the coloured line). A hospital with no target is still listed, with its attendance. A unit is that
     * hospital's own shift length, so two hospitals' figures are never added together.
     */
    LinearLayout perHospital(PeriodAgg g, int step, int ringDp, String ringHint) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        // one row per record: a hospital and its second track count apart (his decision, 23 Dec)
        List<Integer> hs = a.records();
        // a ring per record, as long as the roster holds the four hospitals it is allowed (reviewer M13): the count
        // was of records, so four hospitals with one track between them made five and took every ring off the card.
        // A track is not a place, so it does not take one of the four; an older install past four reads rows only.
        boolean rings = a.hospitals().size() <= DataLayer.MAX_PER_ROSTER;
        for (int i = 0; i < hs.size(); i++) {
            int h = hs.get(i);
            Attendance at = attendanceAt(g, h);
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            if (i > 0) r.setPadding(0, dp(4), 0, 0);
            LinearLayout text = new LinearLayout(a);
            text.setOrientation(LinearLayout.VERTICAL);
            text.addView(hospitalLabel(h));
            // the line now carries up to four figures, so it takes the step below the headline size: at the headline
            // size it broke inside its own tail and left «١٥» alone on a line under «باقي ٦ من»
            // an empty roster is said once, in the block that carries the way out of it: every hospital row repeating
            // «لسه مفيش شيفتات في الروستر» read as a defect even though each copy was true (his note, 24 December)
            TextView big = a.rosterHasNoShifts() ? null
                    : f(at.hasRoster() ? DataLayer.attendedSplitLine(at) : Loc.s(R.string.att_empty),
                    at.hasRoster() ? Math.min(step, UiKit.T_TITLE) : UiKit.T_BODY, sk().txt, true);
            if (big != null) {
            big.setTypeface(Fonts.title());
            big.setIncludeFontPadding(false);
            // the ink of this line is taller than the font's own line box: with the font padding off, the descenders of
            // «باقي» and «فاضي» were drawn past the bottom of the view and clipped there, 2px on the two hospital lines
            // and 6px on the empty-roster line at the largest font (measured 27 December). Two dp gives the ink its room
            // without moving anything a smaller font can see
            big.setPadding(0, 0, 0, dp(2));
            // the figure opens the sheet that names the days behind it: a number he cannot trace is one he has to
            // take on trust
            final int hh = h;
            big.setOnClickListener(v -> a.numberDetail(hh));
            text.addView(big);
            }
            // no field-name prefix: the line under the figure says what it has to say and nothing in front of it
            TextView cov = f(DataLayer.coverageLine(at), UiKit.T_MICRO,
                    DataLayer.coverageColor(at), false);
            cov.setOnClickListener(v -> a.targetDialog(h));
            text.addView(cov);
            text.setGravity(Gravity.END);
            r.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
            if (rings && at.hasRoster()) {
                // the arrangement decides what rides beside the row: a ring, a badge, or nothing where the shape is
                // drawn full width under it
                int d = hs.size() == 1 ? ringDp : 52;
                switch (UiKit.METER) {
                    case COMPACT:
                        r.addView(HospitalMeter.badge(a, at));
                        break;
                    case BARS:
                        break;   // drawn under the row, across its full width
                    default:
                        Glass.Ring ring = new Glass.Ring(a, at.percent(), 0, 100, false, a.numLoc(at.percent()) + "%",
                                hs.size() == 1 ? ringHint : "");
                        // the arc is the app's, not the hospital's, so it takes the app's accent in every language:
                        // the hardcoded blue was a third hue beside a teal sheet
                        ring.arcColor = sk().acc;
                        r.addView(ring, new LinearLayout.LayoutParams(dp(d), dp(d)));
                }
            }
            col.addView(r, new LinearLayout.LayoutParams(-1, -2));
            if (rings && at.hasRoster() && UiKit.METER == LayoutSpec.MeterStyle.BARS) {
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(6));
                blp.topMargin = dp(5);
                View meter = new HospitalMeter.Bar(a, at.roster > 0 ? at.counted() / at.roster : 0, sk().acc,
                        MainActivity.al(0x22, sk().acc), 6);
                // the meter says what it shows, in the hospital's own name: a bar with no words is nothing to a
                // screen reader, and the row it sits under carries the name only as a drawing
                meter.setContentDescription(a.hospNameShort(h) + ": "
                        + DataLayer.numLoc(at.counted()) + " / " + DataLayer.numLoc(at.roster));
                col.addView(meter, blp);
            }
        }
        return col;
    }

    /**
     * The hospital's own name, with the work type beside it when there is one to tell: one function for the row and for
     * the ring that has no row of its own beside it, so the two can never say different things about the same hospital.
     */
    LinearLayout hospitalLabel(int h) {
        LinearLayout nl = new LinearLayout(a);
        nl.setGravity(Gravity.CENTER_VERTICAL);
        String typeTag = a.typeTag(h);
        if (typeTag == null) {
            nl.addView(f(a.displayName(h), UiKit.T_MICRO, sk().muted, false));
            return nl;
        }
        nl.addView(f(a.shortBesideTag(h), UiKit.T_MICRO, sk().muted, false));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.setMarginStart(dp(5));
        nl.addView(a.tagView(typeTag), tp);
        return nl;
    }

    /** The block the four directions share: the per-hospital rows, one ring each. */
    LinearLayout heroRow(PeriodAgg g, int ringDp, String ringHint) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(perHospital(g, a.hids().size() == 1 ? UiKit.T_DISPLAY : UiKit.T_TITLE, ringDp, ringHint),
                new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    /** The moon and its hint beside the sun, as the sheet's header has them. */
    View moonBlock() {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView hint = f(Loc.s(R.string.awake_hint), UiKit.T_MICRO, sk().muted, false);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-2, -2);
        hlp.setMarginEnd(dp(4));
        row.addView(hint, hlp);
        TextView moon = f("\u263E", UiKit.T_TITLE, sk().muted, false);
        // a glyph in a 28dp box, sized in dp and not in sp: at the largest font the step grew the moon to 63px in a
        // 50px box and its ink ran out of the box it is centred in. An icon is not text and does not take the text scale
        moon.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 20);
        UiKit.centreInk(moon);   // one glyph in a fixed box: the same defect as a numeral in a disc
        moon.setContentDescription(Loc.s(R.string.awake_hint));
        moon.setOnClickListener(v -> a.switchTheme(!a.LIGHT));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(28), dp(28));
        mlp.setMarginEnd(dp(2));
        row.addView(moon, mlp);
        // the gear, not a second theme control: the moon already switches the theme, and two of them on one screen
        // meant neither was the obvious one. One moon, one gear, which is what he asked for twice.
        row.addView(iconBtnGlyph(Glyphs.GEAR, Loc.s(R.string.k76), v -> a.openSettings()),
                new LinearLayout.LayoutParams(dp(32), dp(32)));
        // the moon is 28dp and the gear 32dp: the finger gets a 48dp area around each, and the two meet in the
        // middle of the 2dp between them so neither takes the other's touch
        Hit.fatFinger(a, row, 48);
        return row;
    }

    /**
     * One type scale for the day screen: four steps, two weights. Nothing on this screen is set at a size that is
     * not one of these four, and nothing is set in a weight other than regular or semibold.
     *
     *   UiKit.T_DISPLAY  24sp  semibold  the one number the screen is about (the ring draws its own figure inside itself)
     *   UiKit.T_TITLE 15sp  semibold  the screen title, a card's title, the basmala's step in its own face
     *   UiKit.T_BODY  12sp  both      every row: labels, values, chips, shift names, prayer names and times
     *   UiKit.T_MICRO 10sp  both      the dates under the title, week letters and codes, captions, the quiet lines
     *
     * A line that only worked at some other size was fixed rather than given a size: the caption under the number
     * is one line at UiKit.T_MICRO because it is a caption, not because 13sp happened to fit.
     */
    // the four steps written out here, not read from UiKit at class-initialisation time: reading them made this
    // screen's initialiser run UiKit's, which builds the whole Metrics table, and a class initialiser that reaches
    // that far is fragile wherever it runs - it worked on a phone only because something else had got there first.
    // The values are the same scale; TodayScaleTest fails if the two ever drift apart, so the rule still lives in
    // one place in fact even though it is written in two.

    /** The scale's two weights: regular, and semibold. */
    TextView f(String t, int step, int colour, boolean semi) {
        TextView v = a.tv(t, step, colour, false);
        if (semi) v.setTypeface(Fonts.title());
        return v;
    }

    /**
     * The hospital split and the leave and absence he counts himself, as one quiet line. The names are the short
     * ones here - the words every hospital shares are dropped - so the line holds a single row in both languages.
     * If shortening ever made two hospitals look alike, both go back to their full names rather than confuse them.
     */
    LinearLayout clockRow(int[] s) { return clockRow(s, UiKit.T_BODY, sk().muted); }

    /** The same row at the size and the ink its place on the page asks for. */
    LinearLayout clockRow(int[] s, int step, int ink) {
        LinearLayout times = new LinearLayout(a);
        times.setOrientation(LinearLayout.HORIZONTAL);
        // the range is laid out in the reading direction, so the eye meets the start first: forced LTR, Arabic read
        // «٢٠:٠٠ – ٠٨:٠٠» and the shift looked like it ended before it began. Each time keeps its own LTR run
        Loc.applyDirection(times);
        times.setGravity(Gravity.CENTER_VERTICAL);
        times.addView(clock(a, hhmm(ShiftStore.START_MIN[s[0]]), step, ink));
        times.addView(clock(a, "–", step, ink));
        times.addView(clock(a, hhmm(ShiftStore.END_MIN[s[0]]), step, ink));
        // a shift that ends on the clock's next round is not a shift of no length: "08:00 - 08:00" is a night that
        // runs into tomorrow, and the plus-one says so in both languages without a word to translate
        if (crossesMidnight(s[0])) {
            // the app's numerals are the reader's own: a Latin 1 in an Arabic line is the one rule about digits he has
            TextView plus = clock(a, Loc.rtl ? "+" + MainActivity.ar(1) : "+1", step, ink);
            plus.setContentDescription(Loc.s(R.string.next_day));
            times.addView(plus);
        }
        return times;
    }

    View focusChips(final int[] s, final Calendar day) {
        int stv = s.length > 2 ? s[2] : 0;
        final boolean ans = ShiftStore.answered(s);
        final String key = MainActivity.key(day);
        LinearLayout chips = new LinearLayout(a);
        chips.setOrientation(LinearLayout.VERTICAL);
        chips.setPadding(0, dp(4), 0, 0);
        // the shift has begun and nothing has been said about it: the row says that much instead of showing
        // «في الميعاد» lit, which claimed an answer he had never given
        if (unanswered(s, day)) chips.addView(f(Loc.s(R.string.st_unsure), UiKit.T_MICRO, sk().muted, false));
        LinearLayout r1 = new LinearLayout(a);
        // «في الميعاد» comes first and is lit when nothing is marked, because on time is the absence of a mark: the
        // same five answers, reading the same, as the notification that asks him at the shift's start
        chipBtn(r1, Loc.s(R.string.ask_ontime), stv == 0 && ans, sk().green, () -> a.qk.clearStatus(day, key, s[0], s[1]));
        chipBtn(r1, Loc.s(R.string.st_early), stv, ShiftStore.ST_EARLY, sk().green, () -> a.qk.toggleStatus(day, key, s[0], s[1], ShiftStore.ST_EARLY));
        chipBtn(r1, Loc.s(R.string.st_late), stv, ShiftStore.ST_LATE, sk().amber, () -> a.qk.toggleStatus(day, key, s[0], s[1], ShiftStore.ST_LATE));
        LinearLayout r2 = new LinearLayout(a);
        chipBtn(r2, Loc.s(R.string.st_deduct), stv, ShiftStore.ST_DEDUCT, sk().muted, () -> a.qk.toggleStatus(day, key, s[0], s[1], ShiftStore.ST_DEDUCT));
        chipBtn(r2, Loc.s(R.string.st_leave), stv, ShiftStore.ST_LEAVE, sk().muted, () -> a.qk.toggleStatus(day, key, s[0], s[1], ShiftStore.ST_LEAVE));
        chipBtn(r2, Loc.s(R.string.st_absent), stv, ShiftStore.ST_ABSENT, sk().muted, () -> a.qk.toggleStatus(day, key, s[0], s[1], ShiftStore.ST_ABSENT));
        // three answers to a row, and two where the theme is drawn to be read from a distance
        List<View> all = new java.util.ArrayList<>();
        for (LinearLayout r : new LinearLayout[]{r1, r2})
            while (r.getChildCount() > 0) { View v = r.getChildAt(0); r.removeViewAt(0); all.add(v); }
        int per = Face.now() == Face.CONTRAST ? 2 : 3;
        for (int i = 0; i < all.size(); i += per) {
            LinearLayout r = new LinearLayout(a);
            for (int q = i; q < i + per; q++) r.addView(all.get(q));
            squareGrid(r);
            // the two rows were stacked with no gap between them: with the border gone, the six answers read as one
            // block of white on a white card. The rows carry the same gap the chips carry between themselves
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            if (i > 0) rlp.topMargin = dp(6);
            chips.addView(r, rlp);
            // each row answers a wider area around the same chips, cut off at the row's own edges
            Hit.fatFinger(a, r, 48);
        }
        return chips;
    }

    /**
     * The grid's own edge: every chip carries the gap that separates it from the next one, so the last chip carried
     * a gap on its outer edge too and the row stopped 6dp inside the card's margin. The row now ends where the text
     * above it ends, and both rows are the same width because both are three equal shares of it.
     */
    void squareGrid(LinearLayout row) {
        if (row.getChildCount() == 0) return;
        View last = row.getChildAt(row.getChildCount() - 1);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) last.getLayoutParams();
        lp.setMarginEnd(0);
        last.setLayoutParams(lp);
    }

    /** A shift and the day it belongs to: the two things the card needs together, and always from one answer. */
    static final class ShiftRef {
        final int[] shift;
        final Calendar day;
        ShiftRef(int[] shift, Calendar day) { this.shift = shift; this.day = day; }
    }

    /**
     * The next shift in hand and the day it falls on: the one running now (a night that began yesterday included),
     * else the next to start today, else the next one inside the period.
     *
     * It was two searches, nextShift and nextShiftDay, and the second walked the first one's work again to answer a
     * question the first already knew - which is how the two could disagree about a night that crossed midnight. One
     * answer, one day (the sealed plan's findNextShift item).
     */
    ShiftRef findNextShift(Calendar td) {
        final long now = PeriodAgg.now();
        int[] carried = carriedOver(td);
        if (carried != null) return new ShiftRef(carried, yesterday(td));
        // running now, then the first to start today
        int[] soon = null;
        long best = Long.MAX_VALUE;
        for (int[] s : work(td)) {
            long st = at(td, ShiftStore.START_MIN[s[0]]);
            if (st <= now && now < endAt(td, s)) return new ShiftRef(s, td);
            if (st > now && st < best) { best = st; soon = s; }
        }
        if (soon != null) return new ShiftRef(soon, td);
        Calendar d = (Calendar) td.clone();
        for (int i = 0; i < 40; i++) {
            d.add(Calendar.DAY_OF_MONTH, 1);
            long b2 = Long.MAX_VALUE;
            int[] pick = null;
            for (int[] s : work(d)) {
                long st = at(d, ShiftStore.START_MIN[s[0]]);
                if (st > now && st < b2) { b2 = st; pick = s; }
            }
            if (pick != null) return new ShiftRef(pick, (Calendar) d.clone());
        }
        return null;
    }

    /** Yesterday's shift still running now, a night that crossed midnight; null when there is none. */
    int[] carriedOver(Calendar td) {
        final long now = PeriodAgg.now();
        Calendar y = yesterday(td);
        for (int[] s : work(y))
            if (at(y, ShiftStore.START_MIN[s[0]]) <= now && now < endAt(y, s)) return s;
        return null;
    }

    static Calendar yesterday(Calendar td) {
        Calendar y = (Calendar) td.clone();
        y.add(Calendar.DAY_OF_MONTH, -1);
        return y;
    }

    /** When the shift ends: a night shift runs past midnight, so its end lands on the following day. */
    long endAt(Calendar d, int[] s) {
        long en = at(d, ShiftStore.END_MIN[s[0]]);
        return ShiftStore.END_MIN[s[0]] <= ShiftStore.START_MIN[s[0]] ? en + 24L * 3600L * 1000L : en;
    }

    /**
     * When the shift starts, or when it ends while it is running, as a time on the clock: «النهاردة ٨م», «بكرة ٨ص»,
     * «بعد ٣ أيام». It used to count down hours and minutes, and an hour figure is not shown anywhere (decision 1).
     */
    /**
     * The caption and the chips say the same thing. Before the start it says when the shift starts and there is
     * nothing to tap; once it has started it says when it ends and the answers are there. It used to fall through to
     * «الشيفت الجاي» with the current time for a shift that had already ended, which read as a shift starting now
     * with the answers under it.
     */
    String countdown(int[] s, Calendar day) {
        Calendar now = Calendar.getInstance();
        now.setTimeInMillis(PeriodAgg.now());   // the one clock, not a second reading of the wall
        long st = at(day, ShiftStore.START_MIN[s[0]]), en = endAt(day, s);
        long t = now.getTimeInMillis();
        // what is happening to the shift, said as he would say it: still to start, running now with the hour it ends,
        // or finished with the hour it finished at - the third state was missing, so a shift that ended this morning
        // read "running now" until midnight
        if (t < st) return Loc.s(R.string.tod_starts_at) + " " + when(now, st);
        if (t > en) return Loc.s(R.string.tod_ended) + " " + when(now, en);
        return Loc.s(R.string.tod_running) + " \u00b7 " + Loc.s(R.string.tod_ends_at) + " " + when(now, en);
    }

    /** A moment as he would say it from now: today or tomorrow with the clock, further off as a number of days. */
    static String when(Calendar now, long at) {
        Calendar c = Calendar.getInstance(now.getTimeZone());
        c.setTimeInMillis(at);
        int days = dayIndex(c) - dayIndex(now);
        int min = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        if (days <= 0) return Loc.s(R.string.s243) + " " + ShiftWidget.clockMin(min);
        if (days == 1) return Loc.s(R.string.s244) + " " + ShiftWidget.clockMin(min);
        return Loc.f(R.string.tod_in_days, DataLayer.daysWord(days));
    }

    /**
     * Days since the epoch for the local date, counted in UTC so a clock change cannot move a day. Adding the zone
     * and DST offsets of the moment being measured is not the same thing: the offset belongs to that instant, so a
     * date on the other side of a transition came out a day out, and a streak or a gap was counted one short or one
     * long. Egypt changes its clock in April and again in October, so this is not a theoretical day.
     */
    static int dayIndex(Calendar c) {
        Calendar u = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"), java.util.Locale.US);
        u.clear();
        u.set(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        return (int) (u.getTimeInMillis() / 86400000L);
    }

    /**
     * The header every direction carries, because it is the same content in all of them: the basmala in the face
     * drawn for its tashkeel, the day, then the Gregorian date and the Hijri date on one line.
     */
    LinearLayout headBlock(Calendar td, boolean tinted) {
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(dp(4), 0, dp(4), 0);
        if (tinted) head.setBackground(Glass.solidBox(0, UiKit.al(0x14, sk().txt), 0, 0));
        // the basmala is the same Arabic line with its full tashkeel in both languages - it is not a greeting to
        // translate - so it is set at the same size too, or the two builds show the same words as two different things
        TextView bs = f(Loc.s(R.string.bismillah), UiKit.T_BODY, sk().muted, false);
        // the same face in both builds: Scheherazade New is the one that carries this line's tashkeel
        bs.setTypeface(Fonts.basmala());
        bs.setIncludeFontPadding(false);
        // it wraps rather than clipping, whatever the language

        head.addView(bs);
        LinearLayout hr = new LinearLayout(a);
        hr.setGravity(Gravity.CENTER_VERTICAL);
        hr.setPadding(0, dp(2), 0, 0);
        // the header names the screen: k53 is the reports' column header and reads «Day» in English, so the day
        // screen takes the tab's own word, which is «اليوم» and «Today»
        // the title and the moon block are two views, so the gap between them is a margin: «سهران؟» ends in a letter
        // that carries its own side bearing and English "Still up?" does not, which printed "Still up?Today"
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1);
        tlp.setMarginEnd(dp(6));
        hr.addView(f(Loc.s(R.string.nav_today), UiKit.T_TITLE, sk().txt, true), tlp);
        hr.addView(moonBlock());
        head.addView(hr);
        int wd = (td.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        head.addView(f(MainActivity.DAYS[wd] + " " + MainActivity.ar(td.get(Calendar.DAY_OF_MONTH)) + " "
                // one space each side of the dot: the double space read as a missing word in Arabic, where the two
                // halves of the date are already separated by the month's own space
                + MainActivity.MONTHS[td.get(Calendar.MONTH)] + " \u00b7 " + Hijri.label(td),
                UiKit.T_MICRO, sk().muted, false));
        return head;
    }

    // ---- direction A: one number owns the screen ----

    /** The coming days as plain rows, no card around them. */
    /**
     * The week as one row: the day's letter small above the shift's code, in every cell and in every direction, so
     * the strip reads as a week instead of as words ("T N", "F N"). The row keeps a floor of its own so its shape
     * does not depend on what it has to fit into, and it grows past that floor when the text needs the room: a
     * fixed height clipped both lines at a large font scale.
     */
    View weekLine(Calendar td) {
        LinearLayout strip = new LinearLayout(a);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
        strip.setMinimumHeight(dp(36));
        LinearLayout row = new LinearLayout(a);
        int face = Face.now();
        for (int i = 0; i < 7; i++) {
            Calendar d = (Calendar) td.clone();
            d.add(Calendar.DAY_OF_MONTH, i);
            int wd = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
            List<int[]> w = work(d);
            LinearLayout cell = new LinearLayout(a);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView letter = f(dayLetter(wd), UiKit.T_MICRO, sk().muted, false);
            letter.setGravity(Gravity.CENTER);
            letter.setIncludeFontPadding(false);
            cell.addView(letter);
            boolean has = !w.isEmpty();
            int hc = has ? a.hospColor(w.get(0)[1]) : sk().muted;
            // the week is made of the same days the month is made of, so a theme's day looks the same on both pages
            TextView code = f(has ? kindCode(w.get(0)[0]) : "\u2014", UiKit.T_BODY, !has ? sk().muted
                    : face == Face.GLASS ? sk().txt : Face.codeInk(face, sk(), hc, false), true);
            code.setGravity(Gravity.CENTER);
            code.setIncludeFontPadding(false);
            code.setMaxLines(1);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
            if (face != Face.GLASS) {
                code.setBackground(new Face.Day(face, sk(), hc, 0, has, i == 0));
                code.setMinHeight(dp(36));
                code.setPadding(0, dp(face == Face.SAND ? 5 : 0), 0, dp(face == Face.AMOLED ? 6 : 0));
                int gap = face == Face.INK ? 0 : dp(2);
                cp.setMargins(gap, dp(4), gap, 0);
            }
            cell.addView(code, cp);
            final Calendar open = d;
            cell.setContentDescription(MainActivity.DAYS[wd] + " " + MainActivity.ar(d.get(Calendar.DAY_OF_MONTH))
                    + (has ? " \u00b7 " + shiftName(w.get(0)) + (w.size() > 1 ? "  +" + MainActivity.ar(w.size() - 1) : "") : ""));
            // the day he is looking at is the day he wants: a tap opens it here instead of sending him to the calendar
            cell.setOnClickListener(v -> openDay(open));
            a.pressFx(cell);
            row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
        }
        strip.addView(row, new LinearLayout.LayoutParams(-1, -2));
        Hit.fatFinger(a, row, 48);
        return strip;
    }

    /**
     * Whether the seven days from today hold a single shift. The strip draws one cell per day whatever the roster
     * says, so with nothing written it was seven em dashes under seven letters: a week with no shift in it is not a
     * week of blank days, and the screen says nothing about it instead of drawing empty marks.
     */
    boolean weekHasWork(Calendar td) {
        for (int i = 0; i < 7; i++) {
            Calendar d = (Calendar) td.clone();
            d.add(Calendar.DAY_OF_MONTH, i);
            if (!work(d).isEmpty()) return true;
        }
        return false;
    }

    /** The week under a rule: the letter over the code in every cell, the strip a fixed row of its own. */
    // ---- direction B: the printed roster ----

    /** The coming days as ruled lines of one sheet, tighter than the cards they replace. */
    /** The week as one ruled line of the sheet, the letter over the code in every cell. */
    interface Txt { String get(); }

    /**
     * The same, for a clock counting down to `zeroAt`: it ticks every second once the last two minutes are left,
     * and when the moment passes the screen is drawn again instead of leaving "00:00" on a card that still says
     * the shift is coming. Before this the count sat at 00:00 until he left the screen and came back.
     */
    void live(final TextView t, final Txt f, final long zeroAt) {
        t.setText(f.get());
        final Runnable[] tick = new Runnable[1];
        tick[0] = () -> {
            if (!t.isAttachedToWindow()) return;
            long left = zeroAt > 0 ? zeroAt - PeriodAgg.now() : Long.MAX_VALUE;
            if (zeroAt > 0 && left <= 0) {
                // the moment passed: the card's whole state is wrong now, not just the digits
                try { a.render(); } catch (Throwable ignored) {}
                return;
            }
            t.setText(f.get());
            t.postDelayed(tick[0], left < 120000 ? 1000 : 30000);
        };
        t.postDelayed(tick[0], zeroAt > 0 && zeroAt - PeriodAgg.now() < 120000 ? 1000 : 30000);
    }

    /** Milliseconds of `minutes` past midnight of day d (may pass 1440 for a shift that runs into the next morning). */
    /** One clock value in a box that is left to right both in layout and in text. */
    TextView clock(MainActivity a, String t, int step, int ink) {
        TextView v = f(t, step, ink, true);
        Loc.ltrRun(v);   // a clock reads left to right in both languages
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setMaxLines(1);
        v.setIncludeFontPadding(false);
        v.setPadding(dp(3), 0, dp(3), 0);
        return v;
    }

    static long at(Calendar d, int minutes) {
        Calendar c = (Calendar) d.clone();
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        // wall-clock minutes of that day (lenient, so 32:00 is 08:00 the next morning): a shift is defined by the
        // clock, and adding elapsed minutes put it an hour off on the two days a year Egypt moves its clocks (K-5)
        c.set(Calendar.MINUTE, minutes);
        return c.getTimeInMillis();
    }

    /** True when the shift's end falls on the next day: a night to 08:00, or the 24 hour X back to its own start. */
    static boolean crossesMidnight(int kind) {
        if (kind < 0 || kind >= ShiftStore.END_MIN.length) return false;
        return ShiftStore.END_MIN[kind] >= 1440 || ShiftStore.END_MIN[kind] <= ShiftStore.START_MIN[kind];
    }

    static String hhmm(int minutes) {
        int m = ((minutes % 1440) + 1440) % 1440;
        return Extras.arDigits((m / 60 < 10 ? "0" : "") + (m / 60) + ":" + (m % 60 < 10 ? "0" : "") + (m % 60));
    }

    /**
     * Every shift written on this day that is not a rest day, leave and absence included. A day he marked as leave is
     * still a day with a shift on it: the card has to show that shift with its badge, or the chips that change it are
     * gone and the only way back is the calendar (the sealed plan's todayShifts item).
     */
    List<int[]> todayShifts(Calendar d) {
        List<int[]> out = new java.util.ArrayList<int[]>();
        for (int[] s : a.shiftsOnL("d_", MainActivity.key(d)))
            if (!MainActivity.off(s[0])) out.add(s);
        return out;
    }

    /** Today's work shifts: leave and absence are on the roster but are not shifts he will work. */
    List<int[]> work(Calendar d) {
        List<int[]> out = new java.util.ArrayList<int[]>();
        for (int[] s : a.shiftsOnL("d_", MainActivity.key(d)))
            if (!MainActivity.off(s[0]) && !(s.length > 2 && ShiftStore.noWork(s[2]))) out.add(s);
        return out;
    }

    // ---------- prayer times ----------

    /** "9-12-2026" as he reads a date: «٩ ديسمبر». */
    String fetched(String dmy) {
        String[] p = dmy.split("-");
        if (p.length < 3) return dmy;
        try {
            int d = Integer.parseInt(p[0]), m = Integer.parseInt(p[1]) - 1;
            if (m < 0 || m > 11) return dmy;
            return MainActivity.ar(d) + " " + MainActivity.MONTHS[m];
        } catch (RuntimeException e) { return dmy; }
    }

    /** One prayer's two choices: the alert at its time, and the optional half hour before it. */
    void prayerAlert(final int i) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(4), dp(2), dp(4), 0);
        final boolean[] on = {Reminder.prayOn(a.sp, i)};
        box.addView(a.switchRow(Loc.s(R.string.pray_alert_at), on, () -> {
            a.sp.edit().putBoolean("prayOn" + i, on[0]).apply();
            a.rescheduleReminders();
        }));
        final boolean[] pre = {Reminder.prayPre(a.sp, i)};
        box.addView(a.switchRow(Loc.s(R.string.pray_alert_pre), pre, () -> {
            a.sp.edit().putBoolean("prayPre" + i, pre[0]).apply();
            a.rescheduleReminders();
        }));
        new Dlg.Builder(a)
            .setTitle(Loc.f(R.string.pray_alert_title, Loc.s(Reminder.prayerName(i))))
            .setView(box)
            .setPositiveButton(Loc.s(R.string.s38), null)
            .show();
    }

    // ---- direction C: the week is the object, and today is pulled out of it ----

    Calendar tomorrow(Calendar td) {
        Calendar tm = (Calendar) td.clone();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        return tm;
    }

    /**
     * The next days under today's shift: each one a step smaller, so the scale itself says which day is today.
     * A day that carries a shift at each of two hospitals names the first and counts the rest: a day shown as one
     * shift when it holds two is a day he would count wrong against his roster (reviewer item 7).
     */
    View dayLine2(String cap, List<int[]> day, int size) {
        int[] s = day.get(0);
        int more = day.size() - 1;
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(8), 0, 0);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(f(cap, UiKit.T_MICRO, sk().muted, false));
        String line = kindWord(s[0]) + " \u00b7 " + a.hospName(s[1]);
        if (more > 0) line = line + "  +" + MainActivity.ar(more);
        col.addView(f(line, size, sk().txt, true));
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(clockRow(s));
        return r;
    }

    /** The first shift after tomorrow inside the next ten days, drawn as one line. */
    View afterLine(Calendar td, String shown) {
        for (int i = 2; i < 10; i++) {
            Calendar d = (Calendar) td.clone();
            d.add(Calendar.DAY_OF_MONTH, i);
            List<int[]> w = work(d);
            if (w.isEmpty() || MainActivity.key(d).equals(shown)) continue;
            int wdn = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
            View line = dayLine2(Loc.s(R.string.tod_after) + " \u00b7 " + MainActivity.DAYS[wdn] + " "
                    + MainActivity.ar(d.get(Calendar.DAY_OF_MONTH)), w, UiKit.T_MICRO);
            line.setOnClickListener(v -> openDay(d));
            return line;
        }
        return null;
    }

    View pad(View v) {
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(4), 0, dp(4), 0);
        l.addView(v);
        return l;
    }

    // ---- direction D: one instrument panel, no section headers ----

    /** The mark a section break carries, so the grouping below can find the breaks without knowing the body. */
    static final String HAIR = "hair";

    /** A section break: the hairline itself, tagged so {@link #grouped} can split the page on it. */
    View sectionBreak() {
        View v = hair();
        v.setTag(HAIR);
        return v;
    }

    /**
     * The page's sections, grouped the way the look asks for (the sealed plan's SurfaceMode item):
     * SINGLE_PANEL keeps the one tinted panel with its rules, RULED_SHEET drops the panel and keeps the rules on the
     * page, and STACKED_CARDS gives every section its own card with the look's own gap between them.
     *
     * The body above builds one column either way; this is the only place that knows the difference, so a screen can
     * never grow a branch on the theme's name.
     */
    View grouped(LinearLayout panel) {
        LayoutSpec.SurfaceMode mode = sk() == null ? LayoutSpec.SurfaceMode.SINGLE_PANEL : sk().spec.surface;
        if (mode == LayoutSpec.SurfaceMode.SINGLE_PANEL) return panel;
        if (mode == LayoutSpec.SurfaceMode.RULED_SHEET) {
            // a ruled sheet is the page itself: no card under the sections, and the rules stay to separate them
            panel.setBackground(null);
            panel.setPadding(0, dp(2), 0, dp(2));
            return panel;
        }
        // stacked cards: one card per section, split where the body put a break
        LinearLayout out = new LinearLayout(a);
        out.setOrientation(LinearLayout.VERTICAL);
        // the children are lifted off the panel first: moving one while walking the panel's own list skips the next
        java.util.List<View> kids = new java.util.ArrayList<>();
        while (panel.getChildCount() > 0) {
            View ch = panel.getChildAt(0);
            panel.removeViewAt(0);
            kids.add(ch);
        }
        LinearLayout card = null;
        for (int i = 0; i < kids.size(); i++) {
            View ch = kids.get(i);
            if (HAIR.equals(ch.getTag())) {
                card = null;
                continue;
            }
            if (card == null) {
                card = new LinearLayout(a);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackground(a.box(sk().card, UiKit.guardBorderDp() > 0 ? sk().line : 0, sk().m.radius));
                card.setPadding(dp(sk().m.cardPad), dp(sk().m.cardPadY), dp(sk().m.cardPad), dp(sk().m.cardPadY));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
                clp.topMargin = out.getChildCount() == 0 ? 0 : dp(sk().m.cardGap);
                out.addView(card, clp);
            }
            card.addView(ch);
        }
        return out;
    }

    View hair() {
        View v = new View(a);
        v.setBackgroundColor(UiKit.al(0x18, sk().txt));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
        lp.topMargin = dp(9);
        lp.bottomMargin = dp(9);
        v.setLayoutParams(lp);
        return v;
    }

    /** One shift inside the panel: the line, how far off it is, and the chips that record it. */
    View shiftBlock(int[] sh, Calendar day, Calendar td) {
        return shiftBlock(sh, day, td, MainActivity.key(day).equals(MainActivity.key(td)));
    }

    /** True when this block is yesterday's night that is still running: it is named for the day it started. */
    static boolean carriedBlock(Calendar day, Calendar td) {
        return MainActivity.key(day).equals(MainActivity.key(yesterday(td)));
    }

    /** {@code today} carries the type scale: today's shift is the largest thing on the screen, the next two smaller. */
    View shiftBlock(int[] sh, Calendar day, Calendar td, boolean today) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        // the badge above the row is drawn in the gap the panel leaves there, so this block must not clip it away
        c.setClipChildren(false);
        if (!MainActivity.key(day).equals(MainActivity.key(td))) c.addView(f(dayCap(day, td), UiKit.T_MICRO, sk().muted, false));
        // the mark he asked for: one word above the row, so he knows at a glance that this is today's shift or the
        // one he is in right now. It costs the screen no height: the badge is drawn in the gap the panel already
        // leaves above the row, so neither the row nor the chips below it moves by a pixel
        LinearLayout line = new LinearLayout(a);
        line.setGravity(Gravity.CENTER_VERTICAL);
        // the mark he asked for: one word that says at a glance this is today's shift, the one he is in right now, or
        // a day he took as leave or was absent from. It rides on the row's own line, so it costs the screen no height
        // and neither the row nor the chips below it moves by a pixel; a line of its own would have pushed both down
        if (today || carriedBlock(day, td)) {
            long now = PeriodAgg.now();
            // a night that began yesterday is named for the day it started: on his screen it read «شيفت النهاردة»
            // while it belonged to Saturday and today was a leave day, so the card told him the wrong day
            String word = carriedBlock(day, td) && !today ? Loc.s(R.string.badge_yesterday) : badgeWord(sh, day, now);
            // the badge's word is read against the colour the badge is filled with: sk().bg is the theme's ground,
            // and on a night theme the ground is dark under a dark fill
            int badgeBg = badgeInk(sh, day, now);
            TextView badge = f(word, UiKit.T_MICRO, UiKit.inkOnSolid(badgeBg), true);
            badge.setBackground(a.softBox(badgeBg, 0));
            badge.setPadding(dp(7), dp(1), dp(7), dp(1));
            badge.setIncludeFontPadding(false);
            badge.setMaxLines(1);
            // at the largest font the badge and the name cannot share a line: the badge took the room the name
            // needed, and the hospital came out as «المستشفى» (his voice note of 24 December). The row wraps - the
            // badge takes a line of its own - so the name keeps the whole width and the whole word
            if (largeFont()) {
                LinearLayout badgeLine = new LinearLayout(a);
                badgeLine.setGravity(Gravity.CENTER_VERTICAL);
                badgeLine.addView(badge, new LinearLayout.LayoutParams(-2, -2));
                c.addView(badgeLine);
            } else {
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
                blp.setMarginEnd(dp(7));
                line.addView(badge, blp);
            }
        }
        boolean first = hero;
        hero = false;
        // the theme's own build for the page's first shift; a large font takes the plain row, which was made for it
        if (first && !largeFont() && Face.now() != Face.GLASS) faceShift(c, line, sh);
        else {
        // the hospital's own colour, the same dot the calendar and the cards use: the shift he is about to walk into
            // is identified at a glance, not only by its name
            View dot = new View(a);
            dot.setBackground(a.box(a.hospColor(sh[1]), 0, sk().m.radiusPill));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(8), dp(8));
            dlp.setMarginEnd(dp(7));
            line.addView(dot, dlp);
            // one line, whatever the language: a wrapped hospital name took a second line the screen did not have, and
            // the second line landed under the floating bar. The name gives up a point of size before a letter.
            // the row names the shift itself, not only its letter: «داي» on its own left him asking what shift it was
            line.addView(a.nameText(Loc.s(R.string.kw_shift) + " " + kindWord(sh[0]) + " \u00b7 " + a.hospName(sh[1]),
                    today ? UiKit.T_TITLE : UiKit.T_BODY, sk().txt, true), new LinearLayout.LayoutParams(0, -2, 1));
            line.addView(clockRow(sh));
            c.addView(line);
        }
        // a leave or an absence is not a shift he walks into: the countdown under «إجازة» said «شغال دلوقتي»
        if (!ShiftStore.noWork(sh.length > 2 ? sh[2] : 0)) {
        final TextView head = f("", UiKit.T_MICRO, sk().muted, false);
        head.setPadding(0, dp(4), 0, 0);
        c.addView(head);
        // the countdown is given the moment it counts to: the shift's start while it is still coming, its end while
        // it runs. Without it the line only redrew every thirty seconds and the card could sit at 00:00 through the
        // start, or keep counting a shift that had ended (the beta4 work order, item 8)
        final long startAt = at(day, ShiftStore.START_MIN[sh[0]]), endAt2 = endAt(day, sh);
        final long nowAt = PeriodAgg.now();
        live(head, () -> countdown(sh, day), nowAt < startAt ? startAt : nowAt <= endAt2 ? endAt2 : 0L);
        }
        // the answers are about a shift that has begun: before its start there is nothing to answer, and the block
        // shows the time and the hospital and nothing else. They stay for a while after it ends, so a late mark is
        // still possible without going to the calendar.
        if (NapAlarm.on(a.sp) && NapAlarm.openNow(day, sh, PeriodAgg.now())) c.addView(napChips(sh, day));
        if (open(sh, day)) c.addView(focusChips(sh, day));
        return c;
    }

    /** «تشفيتك إمتى؟» on the night itself: the two halves, one tap, and the alarm it booked said under them. */
    View napChips(final int[] s, final Calendar day) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(8), 0, dp(4));
        final int nap = ShiftStore.napOf(s);
        TextView q = f(nap < 0 ? Loc.s(R.string.nap_ask_title)
                : NapAlarm.wakeAt(day, nap) > PeriodAgg.now() ? NapAlarm.setLine(nap) : Loc.s(R.string.nap_card_title),
                UiKit.T_MICRO, sk().muted, false);
        q.setPadding(0, 0, 0, dp(4));
        Loc.direction(q);
        box.addView(q);
        LinearLayout r = new LinearLayout(a);
        int[] naps = {0, 1, -1}, words = {R.string.nap_window_1, R.string.nap_window_2, R.string.nap_none};
        for (int i = 0; i < 3; i++) {
            final int n = naps[i];
            chipBtn(r, Loc.s(words[i]), nap == n && n >= 0, sk().acc, () -> a.qk.setNap(MainActivity.key(day), s[0], s[1], n));
        }
        squareGrid(r);
        box.addView(r, new LinearLayout.LayoutParams(-1, -2));
        Hit.fatFinger(a, r, 48);
        return box;
    }

    /** The row's own words: the kind of shift and the hospital, as every build of this block writes them. */
    private String shiftName(int[] sh) {
        return Loc.s(R.string.kw_shift) + " " + kindWord(sh[0]) + " \u00b7 " + a.hospName(sh[1]);
    }

    /**
     * The page's first shift in the theme's own build. {@code line} already carries the badge. The words and the times
     * are the same ones the plain row prints; what changes is which of them leads and what they stand on.
     */
    private void faceShift(LinearLayout c, LinearLayout line, int[] sh) {
        final int hc = a.hospColor(sh[1]);
        switch (Face.now()) {
            case Face.INK: {
                // a headline: the badge and the times on the small line, the shift under them at the page's largest size
                line.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
                line.addView(clockRow(sh));
                c.addView(line);
                TextView big = f(shiftName(sh), UiKit.T_DISPLAY, sk().txt, true);
                big.setMaxLines(3);
                big.setPadding(0, dp(6), 0, dp(6));
                c.addView(big);
                View rule = new View(a);
                rule.setBackgroundColor(hc);
                c.addView(rule, new LinearLayout.LayoutParams(-1, dp(3)));
                return;
            }
            case Face.EMERALD: {
                // a band in the theme's accent with the shift on it, and the answers on the card under it
                int fill = UiKit.solid(sk().acc), on = UiKit.inkOnSolid(fill);
                LinearLayout band = new LinearLayout(a);
                band.setOrientation(LinearLayout.VERTICAL);
                band.setBackground(a.box(fill, 0, Ctrl.radius()));
                band.setPadding(dp(14), dp(12), dp(14), dp(12));
                View badge = line.getChildCount() > 0 ? line.getChildAt(0) : null;
                if (badge instanceof TextView) {
                    badge.setBackground(a.softBox(on, 0));
                    ((TextView) badge).setTextColor(fill);
                }
                line.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
                line.addView(clockRow(sh, UiKit.T_TITLE, on));
                band.addView(line);
                TextView name = f(shiftName(sh), UiKit.T_TITLE, on, true);
                name.setPadding(0, dp(6), 0, 0);
                name.setMaxLines(2);
                band.addView(name);
                c.addView(band, new LinearLayout.LayoutParams(-1, -2));
                return;
            }
            case Face.SAND: {
                // a ticket: where the shift starts and where it ends face each other, with the code between them
                TextView name = a.nameText(shiftName(sh), UiKit.T_BODY, sk().txt, true);
                line.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
                c.addView(line);
                LinearLayout t = new LinearLayout(a);
                Loc.applyDirection(t);
                t.setGravity(Gravity.CENTER_VERTICAL);
                t.setPadding(0, dp(10), 0, dp(4));
                t.addView(stop(Loc.s(R.string.tod_starts_at), hhmm(ShiftStore.START_MIN[sh[0]]), false));
                t.addView(perforation(), new LinearLayout.LayoutParams(0, dp(2), 1));
                TextView code = f(kindCode(sh[0]), UiKit.T_TITLE, UiKit.inkOnSolid(hc), true);
                code.setGravity(Gravity.CENTER);
                code.setMinWidth(dp(44));
                code.setPadding(dp(10), dp(4), dp(10), dp(4));
                code.setBackground(a.box(hc, 0, 6));
                t.addView(code, new LinearLayout.LayoutParams(-2, -2));
                t.addView(perforation(), new LinearLayout.LayoutParams(0, dp(2), 1));
                t.addView(stop(Loc.s(R.string.tod_ends_at), hhmm(ShiftStore.END_MIN[sh[0]])
                        + (crossesMidnight(sh[0]) ? "  +" + MainActivity.ar(1) : ""), true));
                c.addView(t, new LinearLayout.LayoutParams(-1, -2));
                return;
            }
            case Face.CONTRAST: {
                // nothing beside anything: each fact on a line of its own, as large as the page allows
                if (line.getChildCount() > 0) c.addView(line);
                TextView name = f(shiftName(sh), UiKit.T_TITLE, sk().txt, true);
                name.setPadding(0, dp(6), 0, dp(4));
                name.setMaxLines(3);
                c.addView(name);
                c.addView(clockRow(sh, UiKit.T_DISPLAY, sk().txt));
                return;
            }
            default: {
                // AMOLED: the code as a block of the hospital's colour, the one lit thing on a black page
                LinearLayout row = new LinearLayout(a);
                row.setGravity(Gravity.CENTER_VERTICAL);
                TextView code = f(kindCode(sh[0]), UiKit.T_DISPLAY, UiKit.inkOnSolid(hc), true);
                code.setGravity(Gravity.CENTER);
                code.setIncludeFontPadding(false);
                code.setMaxLines(1);
                code.setBackground(a.box(hc, 0, 14));
                if (android.os.Build.VERSION.SDK_INT >= 26)
                    code.setAutoSizeTextTypeUniformWithConfiguration(12, UiKit.T_DISPLAY, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
                LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(dp(60), dp(60));
                kp.setMarginEnd(dp(12));
                row.addView(code, kp);
                LinearLayout side = new LinearLayout(a);
                side.setOrientation(LinearLayout.VERTICAL);
                line.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));
                line.addView(clockRow(sh, UiKit.T_BODY, sk().txt));
                side.addView(line);
                TextView name = a.nameText(shiftName(sh), UiKit.T_TITLE, sk().txt, true);
                name.setPadding(0, dp(6), 0, 0);
                side.addView(name, new LinearLayout.LayoutParams(-1, -2));
                row.addView(side, new LinearLayout.LayoutParams(0, -2, 1));
                c.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
        }
    }

    /** One end of the ticket: the word over the time. */
    private View stop(String word, String time, boolean end) {
        LinearLayout v = new LinearLayout(a);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(end ? Gravity.END : Gravity.START);
        v.addView(f(word, UiKit.T_MICRO, sk().muted, false));
        TextView t = f(time, UiKit.T_DISPLAY, sk().txt, true);
        Loc.ltrRun(t);
        t.setIncludeFontPadding(false);
        t.setMaxLines(1);
        v.addView(t);
        return v;
    }

    private View perforation() {
        View v = new View(a);
        v.setBackground(new Face.Perforation(UiKit.al(0x66, sk().muted)));
        return v;
    }

    /** True at the font scales where a badge and a hospital's name cannot share one line. */
    boolean largeFont() {
        return a.getResources().getConfiguration().fontScale >= 1.2f;
    }

    /** A shift that has begun and that nobody has answered: it says «مش متأكد», and «في الميعاد» stays unlit. */
    boolean unanswered(int[] s, Calendar day) {
        return ShiftStore.unknown(s, PeriodAgg.now(), at(day, ShiftStore.START_MIN[s[0]]));
    }

    /**
     * The one word above today's shift row. The day's own state comes first: a day marked leave or absence says so,
     * whatever the clock says, because a shift he took as leave is not a shift he is in. Otherwise the row says
     * whether he is inside the shift right now or it is simply today's.
     */
    String badgeWord(int[] sh, Calendar day, long now) {
        int st = sh.length > 2 ? sh[2] : 0;
        if (ShiftStore.isLeave(st)) return Loc.s(R.string.word_leave);
        if (ShiftStore.isAbsent(st)) return Loc.s(R.string.word_absent);
        return isRunning(sh, day, now) ? Loc.s(R.string.badge_now) : Loc.s(R.string.badge_today);
    }

    /** The badge's own colour, by the same four states: running, today, leave, absence. */
    int badgeInk(int[] sh, Calendar day, long now) {
        int st = sh.length > 2 ? sh[2] : 0;
        if (ShiftStore.isLeave(st)) return sk().amber;
        if (ShiftStore.isAbsent(st)) return sk().mag;
        return isRunning(sh, day, now) ? sk().cyan : sk().muted;
    }

    /** True while he is inside the shift: the badge says «أنا فيه دلوقتي» for exactly that window. */
    boolean isRunning(int[] s, Calendar day, long now) {
        return now >= at(day, ShiftStore.START_MIN[s[0]]) && now <= endAt(day, s);
    }

    /** True once the shift has started, and until six hours after it ends. */
    boolean open(int[] s, Calendar day) {
        long now = PeriodAgg.now();
        long st = at(day, ShiftStore.START_MIN[s[0]]), en = endAt(day, s);
        return now >= st && now <= en + 6 * 3600000L;
    }

    /** "Your shift today" only when it is today; otherwise the day the shift actually falls on. */
    String dayCap(Calendar day, Calendar td) {
        if (MainActivity.key(day).equals(MainActivity.key(td))) return Loc.s(R.string.tc_today);
        int wd = (day.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        return MainActivity.DAYS[wd] + " " + MainActivity.ar(day.get(Calendar.DAY_OF_MONTH));
    }

    /**
     * «النهاردة الأحد · إجازة»: what today itself holds, on its own line. An overnight shift that began yesterday is
     * named for yesterday, so without this line nothing on the screen says what today is - his report of 27 December,
     * where the card was all about Saturday's shift and today was a leave day.
     */
    View todayStatus(Calendar td) {
        int wd = (td.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        String holds;
        java.util.List<int[]> sl = a.shiftsOn(MainActivity.key(td));
        int[] own = null;
        for (int[] x : sl) if (!MainActivity.off(x[0]) || own == null) { own = x; if (!MainActivity.off(x[0])) break; }
        if (own == null) holds = Loc.s(R.string.today_nothing);
        else {
            int st = own.length > 2 ? own[2] : 0;
            holds = ShiftStore.isLeave(st) ? Loc.s(R.string.word_leave)
                    : ShiftStore.isAbsent(st) ? Loc.s(R.string.word_absent)
                    : MainActivity.KIND_NAME[own[0]];
        }
        TextView v = f(Loc.f(R.string.today_is_fmt, MainActivity.DAYS[wd], holds), UiKit.T_MICRO, sk().muted, false);
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, dp(2), 0, dp(2));
        return v;
    }

    /** True until the page's first shift is drawn: that one takes the theme's own build, the rest are plain rows. */
    private boolean hero;

    /** A part of the page under construction. Its children are moved into the page, so it never shows itself. */
    private LinearLayout part() {
        LinearLayout p = new LinearLayout(a);
        p.setOrientation(LinearLayout.VERTICAL);
        return p;
    }

    private static void pour(LinearLayout into, LinearLayout from) {
        while (from.getChildCount() > 0) {
            View v = from.getChildAt(0);
            from.removeViewAt(0);
            into.addView(v);
        }
    }

    /** A day opened from this page: the short sheet on an empty day, the full one on a day that holds something. */
    void openDay(Calendar d) {
        Calendar day = (Calendar) d.clone();
        if (a.shiftsOn(MainActivity.key(day)).isEmpty() && !a.hids().isEmpty()) a.quickEntry(day);
        else a.dayDialog(day);
    }

    /**
     * The hospitals, as this theme draws them: side by side with a large ring each where the theme is built on rings
     * and there is room for two, and one row under another everywhere else.
     */
    View hospitals(PeriodAgg g) {
        int n = a.records().size();
        boolean room = !largeFont() && a.getResources().getConfiguration().screenWidthDp >= 360;
        if (Face.now() == Face.EMERALD && n >= 2 && n <= 4 && room) return ringPair(g);
        return heroRow(g, 58, "");
    }

    /** Two hospitals to a row, each under its own ring. The figures and the taps are the ones the rows carry. */
    private LinearLayout ringPair(PeriodAgg g) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        List<Integer> hs = a.records();
        LinearLayout row = null;
        for (int i = 0; i < hs.size(); i++) {
            final int h = hs.get(i);
            Attendance at = attendanceAt(g, h);
            if (i % 2 == 0) {
                row = new LinearLayout(a);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
                if (i > 0) rp.topMargin = dp(14);
                col.addView(row, rp);
            }
            LinearLayout c = new LinearLayout(a);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setGravity(Gravity.CENTER_HORIZONTAL);
            c.setPadding(dp(4), 0, dp(4), 0);
            Glass.Ring ring = new Glass.Ring(a, at.hasRoster() ? at.percent() : 0, 0, 100, false,
                    at.hasRoster() ? a.numLoc(at.percent()) + "%" : "\u2014", "");
            ring.arcColor = sk().acc;
            c.addView(ring, new LinearLayout.LayoutParams(dp(84), dp(84)));
            LinearLayout name = hospitalLabel(h);
            name.setPadding(0, dp(8), 0, dp(2));
            c.addView(name, new LinearLayout.LayoutParams(-2, -2));
            if (!a.rosterHasNoShifts()) {
                TextView line = f(at.hasRoster() ? DataLayer.attendedSplitLine(at) : Loc.s(R.string.att_empty),
                        UiKit.T_SMALL, sk().txt, true);
                line.setGravity(Gravity.CENTER);
                line.setOnClickListener(v -> a.numberDetail(h));
                c.addView(line);
            }
            TextView cov = f(DataLayer.coverageLine(at), UiKit.T_MICRO, DataLayer.coverageColor(at), false);
            cov.setGravity(Gravity.CENTER);
            cov.setOnClickListener(v -> a.targetDialog(h));
            c.addView(cov);
            row.addView(c, new LinearLayout.LayoutParams(0, -2, 1));
        }
        return col;
    }

    /** The one warning Today may carry, or null. The whole line is the tap; the cross is there where it may be put away. */
    View noticeLine(PeriodAgg g) {
        if (a.hids().isEmpty()) return null;
        final int kind = Notice.of(a, g.cnt);
        if (kind == Notice.NONE) return null;
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(48));
        r.setPaddingRelative(dp(14), dp(8), dp(Notice.canDismiss(kind) ? 2 : 14), dp(8));
        r.setBackground(Glass.solidBox(sk().m.radiusSmall, UiKit.al(0x14, sk().amber), UiKit.al(0x55, sk().amber), 1));
        LinearLayout words = new LinearLayout(a);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView t = f(Loc.s(Notice.text(kind)), UiKit.T_SMALL, sk().txt, false);
        Loc.direction(t);
        words.addView(t);
        TextView go = f(Loc.s(Notice.action(kind)), UiKit.T_SMALL, sk().amberTxt, true);
        go.setPadding(0, dp(3), 0, 0);
        Loc.direction(go);
        words.addView(go);
        r.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        if (Notice.canDismiss(kind)) {
            TextView x = f("\u2715", UiKit.T_BODY, sk().muted, false);
            x.setGravity(Gravity.CENTER);
            x.setContentDescription(Loc.s(R.string.nt_later));
            x.setOnClickListener(v -> Notice.dismiss(a, kind));
            r.addView(x, new LinearLayout.LayoutParams(dp(48), dp(48)));
        }
        r.setOnClickListener(v -> Notice.act(a, kind));
        a.pressFx(r);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        r.setLayoutParams(lp);
        return r;
    }

    void buildPanel(LinearLayout root, Calendar td) {
        final PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), td);

        LinearLayout head = headBlock(td, false);
        root.addView(head);
        a.drift = head;         // the one view the column's scroll drifts and fades
        // what today itself holds is said once: on a day with its own shift the card under this names it, and the line
        // is there only when a night from yesterday is still running or the day holds no work of its own
        if (carriedOver(td) != null || work(td).isEmpty()) root.addView(todayStatus(td));
        hero = true;

        // the roster bar: under the date and above the summary card, exactly where he put it
        root.addView(a.rosterBar());
        View notice = noticeLine(g);
        if (notice != null) root.addView(notice);

        LinearLayout panel = new LinearLayout(a);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(Glass.solidBox(sk().m.radius, UiKit.al(0x0C, sk().txt), UiKit.guardBorderDp() > 0 ? sk().line : 0, UiKit.guardBorderDp()));
        panel.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
        plp.topMargin = dp(10);
        panel.setLayoutParams(plp);

        // The page is built in four parts and the theme says in which order they stand and where the week goes. The
        // parts are the same in every theme, so no theme shows less than another.
        LinearLayout hosp = part(), shifts = part(), ahead = part();

        if (a.hids().isEmpty()) {
            // nothing to count yet: the panel says so and offers the add, instead of drawing an empty hospital row
            hosp.addView(noHospitalBlock());
        } else {
            hosp.addView(hospitals(g));
            // the leave and absence used to be summarised here for the whole panel. Each record's own figure names
            // them now, so this line repeated it and printed a zero for the case that had none (his instruction,
            // 24 Dec: drop it).
            // deducted leave is a warning only once it leaves the roster under the target, one small line per
            // hospital. The name stands in front only when there is more than one to tell apart
            for (int h : a.records()) {
                String note = DataLayer.leaveShortLine(attendanceAt(g, h));
                if (note == null) continue;
                TextView mk = f(a.records().size() > 1 ? a.hospNameShort(h) + ": " + note : note,
                        UiKit.T_MICRO, sk().amberTxt, false);
                Loc.direction(mk);
                mk.setPadding(0, dp(4), 0, 0);
                hosp.addView(mk, new LinearLayout.LayoutParams(-1, -2));
            }
        }


        // every shift of the day gets its own line and its own chips, a day with nothing on it says so instead of
        // leaving the panel silent, and a shift that belongs to another day carries the day it belongs to
        List<int[]> today = todayShifts(td);
        // a night that began yesterday and is still running is work, not a day off (section 5, item 8)
        int[] carried = carriedOver(td);
        String nextKey = "";
        if (carried != null) {
            shifts.addView(shiftBlock(carried, yesterday(td), td));
        }
        if (today.isEmpty() && carried == null) {
            // "Off today" is a claim about a roster: with no hospital there is no roster to be off from
            if (!a.hids().isEmpty()) {
                if (a.rosterHasNoShifts()) {
                    // a roster with hospitals and nothing written on it yet is not a day off: it is a roster he has
                    // not started, and the sentence that says so carries the door to the calendar (his voice note,
                    // 24 December). Same words as the button that ends the first-run flow.
                    TextView none = f(Loc.s(R.string.today_no_shifts), UiKit.T_BODY, sk().txt, true);
                    none.setPadding(0, dp(4), 0, dp(2));
                    shifts.addView(none);
                    TextView go = f(Loc.s(R.string.today_add_shifts), UiKit.T_SMALL, sk().acc, true);
                    go.setGravity(Gravity.CENTER);
                    int ph = dp(18), pv = dp(9);
                    go.setPadding(ph, pv, ph, pv);
                    go.setBackground(a.softBox(android.graphics.Color.TRANSPARENT, UiKit.al(0x88, sk().acc)));
                    go.setOnClickListener(v -> {
                        a.animNext = true;
                        a.reqMode = false;
                        a.goTab(MainActivity.TAB_CAL);
                    });
                    LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-2, -2);
                    glp.gravity = Gravity.CENTER_HORIZONTAL;
                    glp.topMargin = dp(10);
                    shifts.addView(go, glp);
                } else {
                    // a day off is also the day he may be asked to cover: the sheet that writes a shift is one tap away
                    // here, and not a walk to the calendar and a hunt for today in it
                    LinearLayout offRow = new LinearLayout(a);
                    offRow.setGravity(Gravity.CENTER_VERTICAL);
                    offRow.addView(f(Loc.s(R.string.tc_off), UiKit.T_BODY, sk().txt, true), new LinearLayout.LayoutParams(0, -2, 1));
                    TextView add = a.pill(Loc.s(R.string.today_add_one), sk().acc, false);
                    add.setGravity(Gravity.CENTER);
                    add.setOnClickListener(v -> openDay(td));
                    offRow.addView(add, new LinearLayout.LayoutParams(-2, -2));
                    shifts.addView(offRow);
                }
            }
            // one search answers both the shift and the day it falls on: the two helpers each ran findNextShift,
            // so the card walked the roster twice to draw one row
            ShiftRef nx = findNextShift(td);
            if (nx != null) {
                if (shifts.getChildCount() > 0) shifts.addView(sectionBreak());
                shifts.addView(shiftBlock(nx.shift, nx.day, td));
                // a day with a second shift still gets its own line: the next-shift card names one shift, and the line
                // is where the «+١» is said
                if (work(nx.day).size() < 2) nextKey = MainActivity.key(nx.day);
            }
        } else {
            for (int[] sh : today) {
                if (shifts.getChildCount() > 0) shifts.addView(sectionBreak());
                shifts.addView(shiftBlock(sh, td, td));
            }
            // what actually clashes, one line per finding: the card said «شيفتين متداخلين في اليوم ده» for every
            // result, including a shift that leaves too little time to travel between two hospitals, which is a
            // different thing with a different answer (the fifth review, item 6)
            List<DataLayer.Clash> dayClashes = a.clashesOn(MainActivity.key(td));
            for (int i = 0; i < dayClashes.size(); i++) {
                TextView warn = f(Loc.warn(a.ex.clashLine(dayClashes.get(i))), UiKit.T_MICRO, sk().amberTxt, true);
                warn.setPadding(0, dp(i == 0 ? 5 : 2), 0, 0);
                Loc.direction(warn);
                shifts.addView(warn);
            }
        }

        // the week ahead, and what changed over the week behind: a strip of seven empty marks says nothing, so a
        // week with no shift written in it is not drawn at all rather than drawn as seven dashes (his note on the
        // Liquid Glass frames, 24 December: the strip read as broken where the roster was empty)
        boolean weekWork = weekHasWork(td);
        TextView changed = changedLine(td);
        if (weekWork || changed != null) {
            LinearLayout week = new LinearLayout(a);
            week.setOrientation(LinearLayout.VERTICAL);
            week.setPadding(dp(4), dp(8), dp(4), 0);
            if (weekWork) week.addView(weekLine(td));
            // what changed over the last seven days: the shifts he worked and the leave he took. It is the line he
            // asked for so the week behind him is not a blank he has to reconstruct
            if (changed != null) week.addView(changed);
            ahead.addView(week);
        }

        // a shift already drawn above as the next one is not listed again under it
        List<int[]> tm1 = work(tomorrow(td));
        if (!tm1.isEmpty() && !MainActivity.key(tomorrow(td)).equals(nextKey)) {
            // «بكرة» alone leaves him counting which day that is: the day and its date go with the word
            Calendar tm = tomorrow(td);
            int tdn = (tm.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
            View line = dayLine2(Loc.s(R.string.tc_tomorrow) + " \u00b7 " + MainActivity.DAYS[tdn] + " "
                    + MainActivity.ar(tm.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[tm.get(Calendar.MONTH)],
                    tm1, UiKit.T_BODY);
            line.setOnClickListener(v -> openDay(tm));
            ahead.addView(pad(line));
        }
        View after = afterLine(td, nextKey);
        if (after != null) ahead.addView(pad(after));
        int face = Face.now();
        // on the printed page and on the ticket the days ahead belong to the shift and stand right under it
        boolean aheadInside = (face == Face.INK || face == Face.SAND) && ahead.getChildCount() > 0;
        LinearLayout pray = part();
        pray.addView(prayerStrip(td));
        LinearLayout none = part();
        LinearLayout[] order = face == Face.GLASS ? new LinearLayout[]{hosp, pray, shifts}
                : new LinearLayout[]{shifts, aheadInside ? ahead : none, hosp, pray};
        for (LinearLayout p : order) {
            if (p.getChildCount() == 0) continue;
            if (panel.getChildCount() > 0) panel.addView(sectionBreak());
            pour(panel, p);
        }
        root.addView(grouped(panel));

        if (!aheadInside) pour(root, ahead);
        // the bar floats over the end of the list: without this the last line sits under it and reads as clipped
        View tail = new View(a);
        root.addView(tail, new LinearLayout.LayoutParams(-1, Math.max(dp(8), a.barSpace() + dp(8))));
    }

    /**
     * The last seven days, in one line: how many shifts he worked and how many days of leave he took. Nothing when
     * the week held neither, because a line that says "nothing happened" is noise on the screen he opens most.
     */
    TextView changedLine(Calendar td) {
        // Per hospital, in that hospital's own unit, and never summed across hospitals: his standing rule, and the
        // same way every other figure in the app is counted. A 24-hour shift at a hospital whose shift is 12 hours is
        // two, an 8-hour shift at the same hospital is two thirds, and two hospitals never add into one number.
        java.util.LinkedHashMap<Integer, Double> units = new java.util.LinkedHashMap<>();
        int leave = 0;
        Calendar d = (Calendar) td.clone();
        for (int i = 0; i < 7; i++) {
            d.add(Calendar.DAY_OF_MONTH, -1);
            boolean dayLeave = false;
            for (int[] s : a.shiftsOn(MainActivity.key(d))) {
                // the leave is read before the off day is skipped: a leave day that carries no shift is an off entry
                // with the leave mark on it, and skipping off days first lost it (the fourth review, item 9)
                int st = s.length > 2 ? s[2] : 0;
                if (ShiftStore.has(st, ShiftStore.ST_LEAVE)) { dayLeave = true; continue; }
                if (ShiftStore.off(s[0])) continue;
                if (ShiftStore.noWork(st)) continue;   // absence is not a shift he worked
                int unit = Math.max(1, a.unitOf(s[1]));
                Double was = units.get(s[1]);
                units.put(s[1], (was == null ? 0 : was) + ShiftTimes.HOURS[s[0]] / (double) unit);
            }
            if (dayLeave) leave++;
        }
        if (units.isEmpty() && leave == 0) return null;
        StringBuilder line = new StringBuilder();
        for (java.util.Map.Entry<Integer, Double> e : units.entrySet()) {
            if (line.length() > 0) line.append(" \u00b7 ");
            line.append(a.hospNameShort(e.getKey())).append(" ").append(DataLayer.numLoc(e.getValue()));
        }
        if (leave > 0) {
            if (line.length() > 0) line.append(" \u00b7 ");
            line.append(leave == 1 ? Loc.f(R.string.leave_day_1, MainActivity.ar(1))
                    : Loc.f(R.string.leave_days, MainActivity.ar(leave)));
        }
        TextView t = f(Loc.f(R.string.today_changed, line.toString()), UiKit.T_MICRO, sk().muted, false);
        t.setPadding(0, dp(4), 0, 0);
        return t;
    }

    /**
     * The prayers that fall inside today's shift, by name, or null when none does. He can plan a prayer around a
     * handover only if he sees it before the shift starts; the strip alone left him to compare two sets of hours.
     */
    String prayersInShift(Calendar td, String[] times) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < times.length; i++) {
            int m = Prayer.min(times[i]);
            if (m < 0) continue;
            for (int[] s : work(td)) {
                int st = ShiftStore.START_MIN[s[0]], en = ShiftStore.END_MIN[s[0]];
                if (en <= st) en += 1440;
                if (!Prayer.insideShift(m, st, en)) continue;
                if (b.length() > 0) b.append(Loc.en ? ", " : "\u060c ");
                b.append(Loc.s(Reminder.prayerName(i)));
                break;
            }
        }
        return b.length() == 0 ? null : b.toString();
    }

    /** The prayer times as a flat row inside the panel: no card, no title, the next one in ink and semibold. */
    LinearLayout prayerStrip(Calendar td) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        String[] t = PrayerCache.day(a.sp, PrayerCache.key(td));
        if (t == null) {
            c.addView(f(Loc.s(R.string.pray_none), UiKit.T_BODY, sk().muted, false));
            c.addView(worshipRow());
            return c;
        }
        Calendar now = Calendar.getInstance(Reminder.CAIRO);
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        boolean isToday = MainActivity.key(td).equals(MainActivity.key(a.today()));
        int nx = isToday ? Prayer.nextOrWrap(t, nowMin) : -1;
        LinearLayout row = new LinearLayout(a);
        for (int i = 0; i < t.length; i++) {
            final int pi = i;
            boolean on = i == nx;
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(0, dp(4), 0, dp(4));
            TextView nm = f(Loc.s(Reminder.prayerName(i)), UiKit.T_MICRO, on ? sk().txt : sk().muted, on);
            nm.setGravity(Gravity.CENTER);
            nm.setMaxLines(1);
            nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
            final String clock = "\u202A" + Extras.arDigits(t[i]) + "\u202C";
            TextView tm = f(clock, UiKit.T_BODY, on ? sk().txt : sk().muted, on);
            tm.setGravity(Gravity.CENTER);
            tm.setMaxLines(1);
            // the strip is flat and has no card to give the time room: it shrinks its own text instead of clipping
            if (android.os.Build.VERSION.SDK_INT >= 26)
                tm.setAutoSizeTextTypeUniformWithConfiguration(8, UiKit.T_BODY, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            col.addView(nm);
            col.addView(tm);
            col.setContentDescription(Loc.s(Reminder.prayerName(i)) + " " + clock);
            col.setOnClickListener(v -> prayerAlert(pi));
            a.pressFx(col);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
            cp.setMargins(dp(1), 0, dp(1), 0);
            row.addView(col, cp);
        }
        c.addView(row);
        String inside = prayersInShift(td, t);
        if (inside != null) {
            TextView in = f(Loc.f(R.string.pray_in_shift, inside), UiKit.T_SMALL, sk().txt, false);
            in.setPadding(0, dp(6), 0, 0);
            Loc.direction(in);
            c.addView(in);
        }
        String upd = a.sp.getString(PrayerCache.K_UPDATED, "");
        TextView updLine = f(Loc.s(R.string.pray_city_cairo) + " \u00b7 " + Loc.s(R.string.pray_method_eg) + "  \u00b7  "
                + (upd.length() == 0 ? Loc.s(R.string.pray_none) : Loc.f(R.string.pray_updated, fetched(upd))),
                UiKit.T_MICRO, sk().muted, false);
        updLine.setPadding(0, dp(6), 0, 0);
        c.addView(updLine);
        c.addView(worshipRow());
        return c;
    }

    /**
     * The worship row: Quran, Azkar and the tasbih counter, three equal cells across the card.
     *
     * They were three links that each sized to its own word, packed at one edge, which is why they never sat on one
     * line: a longer word pushed its neighbours and the counter carried its own top margin. Three equal cells, each
     * centring its glyph and its word, put the three on one line at one type size, with the group centred as a whole.
     * A word that runs out of room shrinks a point at a time rather than wrapping, so the row stays one line at the
     * largest system font in either language.
     */
    View worshipRow() {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER);
        row.addView(cell(Glyphs.BOOK, Loc.s(R.string.tools_quran), () -> MushafOpen.open(a)), weight());
        row.addView(cell(Glyphs.DOC, Loc.s(R.string.tools_azkar), () -> new AzkarReader(a).open()), weight());
        row.addView(cell(Glyphs.BEADS, Loc.s(R.string.track_tasbih), () -> new Tasbih(a).open()), weight());
        // the row is what carries the finger's area: a cell with no clickable child under it could not grow its own
        Hit.fatFinger(a, row, 48);
        return row;
    }

    static LinearLayout.LayoutParams weight() { return new LinearLayout.LayoutParams(0, -2, 1); }

    /** One cell of the worship row: the same glyph, the same type size and the same baseline as its neighbours. */
    View cell(int glyph, String word, final Runnable tap) {
        LinearLayout b = new LinearLayout(a);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(2), dp(6), dp(2), dp(6));
        b.addView(new Glyphs.Icon(a, glyph, sk().cyan), new LinearLayout.LayoutParams(dp(16), dp(16)));
        TextView label = f(word, UiKit.T_MICRO, sk().cyan, true);
        // setMaxLines rather than setSingleLine: a horizontally-scrolling label draws no text in the render harness,
        // so the three words came out as empty space in every Today frame
        label.setMaxLines(1);
        // the word gives up a point of size before it ever wraps: one line is the whole point of the row
        if (android.os.Build.VERSION.SDK_INT >= 26)
            label.setAutoSizeTextTypeUniformWithConfiguration(7, UiKit.T_MICRO, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMarginStart(dp(4));
        b.addView(label, lp);
        b.setContentDescription(word);
        b.setOnClickListener(v -> tap.run());
        a.pressFx(b);
        return b;
    }

}
