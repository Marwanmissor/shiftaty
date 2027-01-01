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

    /**
     * A day cell's corner: half its own side, which makes it a circle while the cell is a square - and the cell is
     * always a square now. His rule of 27 December: a marked day is a circle, at every font. The capped shapes read
     * this as "as round as the box allows", so a cell that could not be square still cannot become a pill.
     */
    static final int DAY_R = 999;

    /** The look resolved when the theme was applied: this screen reads it, never a static field of its own. */
    UiKit.Skin sk() { return UiKit.skin(); }
    CalendarScreen(MainActivity a) { super(a); }

    /**
     * The learned pattern, kept for the month it was learned for (the fifth review, item 7).
     *
     * The card asks on every draw, and learning walks the whole three month window: ninety single-day reads and
     * the cycle search on top of them, on the screen he scrolls. The answer only changes when the roster does, and
     * every edit bumps DataLayer.dataVer, so the pair (dataVer, month) is the whole invalidation rule. The fields
     * sit on the screen and not in a static map: the activity owns one screen, and nothing outlives it.
     */
    private int patVer = Integer.MIN_VALUE;
    private String patMk = "";
    private PatternLearn.Result patRes;
    private boolean patHas;

    @Override void build(LinearLayout root) {
        Calendar td = a.today(), ps = a.periodStart(), pe = a.periodEnd();
        List<View> actions = new ArrayList<>();
        TextView selb = iconBtn(a.selMode ? "✕" : "☑", a.selMode ? Loc.s(R.string.s0) : Loc.s(R.string.s1), v -> { a.selMode = !a.selMode; a.selected.clear(); a.render(); });
        if (a.selMode) selb.setTextColor(sk().mag);
        TextView exp = iconBtn("⇪",Loc.s(R.string.k0), v -> a.exportDialog());
        actions.add(selb); actions.add(exp);
        // «دوّر في الروستر»: the roster he has written, not the month on screen
        if (!a.reqMode) actions.add(iconBtn("\u2315", Loc.s(R.string.search_title), v -> searchSheet()));
        if (a.reqMode) actions.add(iconChip(trashGlyph(),Loc.s(R.string.k1), v -> clearWishes()));
        // the first run draws this calendar as a step, not as the calendar screen: there the flow carries the title
        // and the one line under it, and the tabs, the icon row and the hospital balance are the calendar's own
        // furniture, which he called a copy-paste of the screen inside a setup step
        if (!a.inSetup) {
            // the small line is the roster he is in, and the title is the screen's own name: it used to read «الروستر
            // الفعلي» here and again on the tab under it, with the bar below saying the roster a third time (his
            // screenshot, 24 December)
            // the header carries the screen's own name and nothing else: the roster was named here, again on the
            // segment right under it and a third time on the bar below (his note on the frames, 24 December)
            root.addView(header(null, Loc.s(R.string.k2), actions.toArray(new View[0])));

            Glass.Segment seg = new Glass.Segment(a, new String[]{Loc.s(R.string.k3),Loc.s(R.string.k4)}, new int[]{sk().cyan, sk().mag}, a.reqMode ? 1 : 0, i -> {
                a.animNext = true; a.reqMode = i == 1; a.periodOffset = i == 1 ? 1 : 0; a.selected.clear(); a.render();
            });
            root.addView(seg, lp(-1, dp(48), 10));
        }
        root.addView(periodNav(ps, pe), lp(-1, -2, 10));
        // the same bar as Today, under the month: the calendar draws one roster and says which
        root.addView(a.rosterBar());
        // The month comes first. The screen used to open on three cards, a hint, and two buttons, with the grid itself
        // starting past the middle of the phone: what he opens the calendar for was the last thing on it. The days sit
        // right under the month's name now, and everything that explains or totals them follows.
        if (!a.inSetup) {
            if (!a.reqMode) {
                View pat = patternCard(td, ps);
                if (pat != null) root.addView(pat);
                // with no hospital there is no balance to draw: the month says what is missing and offers the add
                if (a.hospitals().isEmpty()) root.addView(noHospitalBlock());
            } else if (a.hospitals().isEmpty()) {
                View plan = wishesPlan(ps, pe, td);
                if (plan != null) root.addView(plan);
            }
        }

        // A month grid is a month of a hospital's shifts: with no hospital there is nothing for a tap on a day to
        // attach to, so the grid, its legend and its hint are not drawn at all. The block above already carries the
        // one control that ends the state.
        if (a.hospitals().isEmpty()) return;

        // one line while he is still planning the month (his list of 24 December, item 2): the days that clash, said
        // before the month starts instead of as a surprise on the day. It counts the month on screen only.
        if (!a.reqMode && !a.inSetup) {
            int clashDays = 0;
            String firstClash = null;
            // a day cursor, not a raw clone: a midnight that falls on the clock change skipped or repeated a day
            // both ends are day cursors: walked from noon against a midnight end, the last day of the month sat after
            // it, so a clash on that day was drawn as a dot and never counted in the line above the month
            for (Calendar c2 = DataLayer.dayCursor(ps), e2 = DataLayer.dayCursor(pe); !c2.after(e2); c2.add(Calendar.DAY_OF_MONTH, 1)) {
                String k2 = a.key(c2);
                if (a.clashesOn(k2).isEmpty()) continue;
                clashDays++;
                if (firstClash == null) firstClash = MainActivity.ar(c2.get(Calendar.DAY_OF_MONTH));
            }
            if (clashDays > 0) {
                // the line is a filled pill, not a bare sentence (his picture of 24 December): it is a warning about the
                // month, and on its own it read as another line of the header. Same words, same amber, same place.
                TextView sum = a.tv(Loc.warn(Loc.f(R.string.clash_summary, MainActivity.ar(clashDays), firstClash)),
                        UiKit.T_MICRO, sk().amberTxt, false);
                sum.setGravity(Gravity.CENTER);
                int ph = a.dp(12), pv = a.dp(6);
                sum.setPadding(ph, pv, ph, pv);
                sum.setBackground(a.box(a.al(0x24, sk().amber), a.al(0x55, sk().amber), Ctrl.CORNER));
                Loc.direction(sum);
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
                sp.gravity = Gravity.START;
                sp.topMargin = a.dp(6);
                sp.bottomMargin = a.dp(2);
                root.addView(sum, sp);
            }
        }
        root.addView(monthCard(ps, pe, td));
        // on the first run's roster step there is no roster yet, so a key to the shift states explains marks he has
        // not made: the legend is the calendar's furniture, not the step's
        if (!a.inSetup) root.addView(marksKey());
        // what a tap and a long press do, in one line under the grid they act on
        if (!a.inSetup) {
            TextView hint = a.tv(a.selMode ? Loc.s(R.string.s4) : Loc.s(R.string.s5), 12, sk().muted, false);
            hint.setGravity(Gravity.CENTER); hint.setPadding(0, dp(6), 0, dp(8));
            root.addView(hint);
        }
        // «انسخ روستر الشهر اللي فات» right under the month it fills. The page leaves room for the floating bar under its
        // last row now, so a control down here is never half covered.
        // - but not on the first run's roster step, which draws this same calendar and has no last month to copy
        if (!a.reqMode && !a.inSetup) {
            // with nothing to copy the line says so, in the same place: a control that looks live and does nothing
            // is worse than a line that answers the question before he taps it
            boolean canCopy = prevHasRoster();
            TextView prev = a.tv(Loc.s(canCopy ? R.string.cal_copy_prev : R.string.cal_no_prev),
                    UiKit.T_SMALL, canCopy ? sk().cyan : sk().muted, true);
            prev.setGravity(android.view.Gravity.CENTER);
            if (canCopy) {
                // a button, and it looks like one (his picture of 24 December): a bare coloured line under the legend
                // read as a caption, and the one control on the page that writes a whole month was the least visible.
                // With nothing to copy it stays a plain line: a pill that cannot be pressed would be worse.
                int ph = dp(18), pv2 = dp(9);
                prev.setPadding(ph, pv2, ph, pv2);
                // the ring is drawn here and not through box(): box() draws a stroke only where the theme draws
                // outlines, and that flag is off, so the pill came out as bare centred text in every frame
                android.graphics.drawable.GradientDrawable pb = new android.graphics.drawable.GradientDrawable();
                pb.setColor(android.graphics.Color.TRANSPARENT);
                pb.setCornerRadius(dp(Ctrl.CORNER));
                pb.setStroke(Math.max(1, dp(1)), a.al(0x88, sk().cyan));
                prev.setBackground(pb);
                // a preview he can edit before it is written, not an instant copy: the popup is the month itself
                prev.setOnClickListener(v -> new CopyPrev(a).show());
                a.pressFx(prev);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                lp.gravity = Gravity.CENTER_HORIZONTAL;
                lp.topMargin = dp(12);
                lp.bottomMargin = dp(2);
                root.addView(prev, lp);
            } else {
                prev.setPadding(0, dp(12), 0, dp(2));
                root.addView(prev);
            }
        }

        // «طبّق رغبات الشهر» on the actual roster, «انقل للروستر الفعلي» on the wishes one: the same control under
        // the same name, drawn only when the month on screen actually holds a wish to apply, so a month with none is
        // not cluttered by a button that would do nothing
        if (!a.inSetup && new ApplyWishes(a).any()) {
            TextView fill = a.tv(Loc.s(a.reqMode ? R.string.cal_move_to_actual : R.string.cal_fill_wishes),
                    UiKit.T_SMALL, sk().cyan, true);
            fill.setGravity(android.view.Gravity.CENTER);
            int fph = dp(18), fpv = dp(9);
            fill.setPadding(fph, fpv, fph, fpv);
            android.graphics.drawable.GradientDrawable fb = new android.graphics.drawable.GradientDrawable();
            fb.setColor(android.graphics.Color.TRANSPARENT);
            fb.setCornerRadius(dp(Ctrl.CORNER));
            fb.setStroke(Math.max(1, dp(1)), a.al(0x88, sk().cyan));
            fill.setBackground(fb);
            fill.setOnClickListener(v -> new ApplyWishes(a).show());
            a.pressFx(fill);
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-2, -2);
            flp.gravity = Gravity.CENTER_HORIZONTAL;
            flp.topMargin = dp(8);
            flp.bottomMargin = dp(2);
            root.addView(fill, flp);
        }
        if (!a.inSetup) {
            if (!a.reqMode) root.addView(balanceRow(td));
            else {
                View plan = wishesPlan(ps, pe, td);
                if (plan != null) root.addView(plan);
            }
        }
        // the hospital chips row is gone: the three cards above it already carry the same names with the same
        // colour dots, so it repeated them, and it pushed the grid's last row past the fold. Hiding a hospital from
        // the grid is still stored (hfilt) and still read here; its toggle moved to the card's own name.
        // the bar floats from 98 dp to about 158 dp above the edge and the page ends at 90 dp: leave it room in every
        // mode, not only while days are selected. Without this the copy line came to rest behind the bar - measured
        // at 2424..2507 against the bar's top at 2427 (his frame, 26 December)
        root.addView(new View(a), new LinearLayout.LayoutParams(-1, dp(76)));
        if (a.selMode) selectionBar();
    }

    /**
     * Whether last month holds anything the copy line would copy: the same walk the copy itself does, day by day,
     * against the same rule that a day already gone by cannot be written. An empty month, a month of leave, or a
     * month whose every day lands on a locked day all count as nothing to copy.
     */
    boolean prevHasRoster() {
        // the same pairs the copy itself would use: the line walked the two months day against day, while the copy
        // matches them by weekday, so a month the line called empty could still be copied (the fifth review, item 5)
        return !new CopyPrev(a).pairs(null).isEmpty();
    }

    /**
     * The search sheet: a field, and the days that match it as he types. A result is the day itself, so a tap takes
     * him to that day's sheet - search that cannot take you to the thing it found is a list, not a search.
     */
    void searchSheet() {
        LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.search_title), UiKit.T_BODY, sk().txt, true));
        TextView hint = a.tv(Loc.s(R.string.search_hint), UiKit.T_MICRO, sk().muted, false);
        hint.setPadding(0, a.dp(4), 0, a.dp(8));
        box.addView(hint);
        final android.widget.EditText q = a.field("", false);
        q.setHint(Loc.s(R.string.search_hint));
        box.addView(q);
        final LinearLayout out = new LinearLayout(a);
        out.setOrientation(LinearLayout.VERTICAL);
        final android.widget.ScrollView sc = new android.widget.ScrollView(a);
        sc.addView(out);
        box.addView(sc, new LinearLayout.LayoutParams(-1, a.dp(320)));
        final RosterSearch search = new RosterSearch(a);
        final android.app.AlertDialog[] self = new android.app.AlertDialog[1];
        // One search per pause, not one per keystroke. The walk reads three months of roster, and it ran on the
        // screen thread on every letter: typing a name started it five or six times and the sheet stuttered.
        final android.os.Handler debounce = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable[] pending = new Runnable[1];
        q.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s2, int b, int c, int d) {}
            public void onTextChanged(CharSequence s2, int b, int c, int d) {}
            public void afterTextChanged(android.text.Editable e) {
                final String text = e.toString();
                if (pending[0] != null) debounce.removeCallbacks(pending[0]);
                pending[0] = () -> DataLayer.WORK.execute(() -> {
                    final java.util.List<RosterSearch.Hit> found = search.find(text);
                    a.runOnUiThread(() -> {
                        // the field moved on while the walk was running: this answer belongs to a query he has left
                        if (!text.contentEquals(q.getText())) return;
                        showHits(found, out, search, self);
                    });
                });
                debounce.postDelayed(pending[0], 180);
            }
        });
        self[0] = a.styled(box);
        // the sheet was built and never shown: the search button on the calendar did nothing at all, which is why
        // the list's limit and its results were never seen by anyone (reviewer item 8)
        self[0].show();
        q.requestFocus();
    }

    /** The results under the field: the days that match, the note that the list is capped, and the tap that opens one. */
    void showHits(java.util.List<RosterSearch.Hit> hits, LinearLayout out, RosterSearch search,
                  final android.app.AlertDialog[] self) {
                out.removeAllViews();
                if (hits.isEmpty()) {
                    TextView none = a.tv(Loc.s(R.string.search_none), UiKit.T_SMALL, sk().muted, false);
                    none.setPadding(a.dp(4), a.dp(10), a.dp(4), a.dp(10));
                    out.addView(none);
                    return;
                }
                // the list stops at the search's own limit, and says so: a capped list that does not say it is
                // capped reads as "that is everything there is" (reviewer item 8)
                if (hits.size() >= RosterSearch.LIMIT) {
                    TextView cap = a.tv(Loc.f(R.string.search_capped, MainActivity.ar(RosterSearch.LIMIT)),
                            UiKit.T_MICRO, sk().muted, false);
                    cap.setPadding(a.dp(4), a.dp(10), a.dp(4), a.dp(2));
                    out.addView(cap);
                }
                for (RosterSearch.Hit h : hits) {
                    TextView row = a.tv(search.line(h), UiKit.T_SMALL, sk().txt, false);
                    row.setPadding(a.dp(4), a.dp(10), a.dp(4), a.dp(10));
                    row.setOnClickListener(v -> {
                        self[0].dismiss();
                        // the period the day lives in, then the day itself. It only ever walked backwards (reviewer
                        // low list), so a result in a month still ahead opened the month before it.
                        a.periodOffset = periodOffsetOf(a, h.day);
                        a.render();
                        a.dayDialog(h.day);
                    });
                    a.pressFx(row);
                    out.addView(row);
                    out.addView(rowLine());
                }
    }

    /** The hairline between two results, the same rule the lists use. */
    View rowLine() {
        View v = new View(a);
        v.setBackgroundColor(sk().line);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, a.dp(1))));
        return v;
    }

    // ---------- the wishes plan ----------

    /**
     * One line per hospital on the wishes calendar: the shifts asked for against that hospital's target, red when
     * short and green when covered. It follows the hospital filter, and every tap re-renders the screen, so it moves
     * with each wish. Each hospital in its own unit; there is no total.
     */
    View wishesPlan(Calendar ps, Calendar pe, Calendar td) {
        PeriodAgg g = PeriodAgg.of(a, ps, pe, td);
        String hf = a.sp.getString("hfilt", "");
        LinearLayout c = a.card(0);
        c.setPadding(dp(14), dp(10), dp(14), dp(12));
        for (int h : a.records()) {
            if (hf.indexOf(ShiftStore.idChar(h)) >= 0) continue;
            Attendance at = Attendance.of(a, g, h);
            TextView t = a.tv(a.hospName(h) + ": " + DataLayer.wishLine(at), UiKit.T_SMALL, DataLayer.coverageColor(at), true);
            t.setPadding(0, dp(c.getChildCount() == 0 ? 0 : 6), 0, 0);
            c.addView(t);
        }
        return c.getChildCount() == 0 ? null : c;
    }

    // ---------- the month's two hospitals ----------

    /**
     * The period's hospitals as the sheet draws them above the grid: a pale card each, the shifts attended over the
     * shifts in the roster (Today's figure, from the same totals), and a line filled to that ratio.
     */
    View balanceRow(Calendar td) {
        PeriodAgg g = PeriodAgg.of(a, a.periodStart(), a.periodEnd(), td);
        // two cards to a row, and as many rows as there are hospitals: the loop used to stop at the second, so a
        // third hospital's month had no card at all
        LinearLayout outer = new LinearLayout(a);
        outer.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.topMargin = dp(10);
        outer.setLayoutParams(rlp);
        List<Integer> hs = a.records();
        LinearLayout row = null;
        for (int i = 0; i < hs.size(); i++) {
            int h = hs.get(i);
            Attendance at = Attendance.of(a, g, h);
            LinearLayout c = new LinearLayout(a);
            c.setOrientation(LinearLayout.VERTICAL);
            if (sk().m.flat) {
                // a bordered direction frames these cards at its own rule weight, so a 3px page does not carry
                // two 1px cards; the shared box helper stays as it is
                // the card draws its own rule here, so it asks the switch too: the shape pass cleared the border in
                // the shared helpers, and this card was drawing one of its own
                int bw = UiKit.guardBorderDp();
                android.graphics.drawable.GradientDrawable hb = a.box(sk().deep, bw > 0 ? sk().line : 0, sk().m.radius);
                if (bw > 0) hb.setStroke(Math.max(1, dp(Math.max(sk().m.rule, bw))), sk().line);
                c.setBackground(hb);
            } else c.setBackground(Glass.surface(sk().m.radius, a.hospColor(h), 0.5f));
            c.setPadding(dp(12), dp(10), dp(12), dp(12));
            LinearLayout top = new LinearLayout(a);
            top.setGravity(Gravity.CENTER_VERTICAL);
            View dot = new View(a);
            dot.setBackground(a.box(a.hospColor(h), 0, sk().m.radiusPill));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(7), dp(7));
            dlp.setMarginEnd(dp(5));
            top.addView(dot, dlp);
            // a hospital name is never cut, with dots or without: it gives up a point of size instead, and when a
            // point is not enough it takes the second line. One line and no ellipsis is how the card read
            // «المستشفى الجوي» on 27 December with «التخصصي» clipped away - the layout had broken the name in two and
            // the view kept one line's height, so the second line was drawn outside the card and lost
            // the name Today draws, not the registered one: one hospital has one name in the app, and the long
            // registered name is what made this card the only place a name could not fit. It stays in the editor
            TextView nm = a.tv(a.displayName(h), UiKit.T_MICRO, sk().txt, true);
            // the size comes first and the line cap after it: the auto-size configuration resets the line count, so a
            // cap set before it was thrown away and the name broke into three lines in a view measured for two
            if (android.os.Build.VERSION.SDK_INT >= 26)
                nm.setAutoSizeTextTypeUniformWithConfiguration(7, UiKit.T_MICRO, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            // two lines is the room a card has, and a third is there so a name is never cut: the card grows instead
            nm.setMaxLines(3);
            nm.setEllipsize(null);
            top.addView(nm, new LinearLayout.LayoutParams(0, -2, 1));
            // the roster photo for the month this card shows, not only for the month of today: filled in the accent
            // when a photo exists, muted when it does not, so an empty one is not a surprise gallery
            final String photoMonth = Sync.monthKey(a.periodStart());
            final boolean hasPhoto = RosterPhoto.file(a, h, photoMonth).exists();
            // the way in says what it is and whether there is already a photo: a camera in one of two colours said
            // nothing to him, and a colour is not a state (his note, 22 Dec)
            LinearLayout photoBtn = new LinearLayout(a);
            photoBtn.setGravity(Gravity.CENTER_VERTICAL);
            photoBtn.addView(new Glyphs.Icon(a, Glyphs.CAMERA, hasPhoto ? sk().cyan : sk().muted),
                    new LinearLayout.LayoutParams(dp(14), dp(14)));
            TextView photoLabel = a.tv(Loc.s(R.string.photo_short), 10, hasPhoto ? sk().cyan : sk().muted, true);
            photoLabel.setPaddingRelative(dp(3), 0, 0, 0);
            // on a narrow phone or at a large font the word took the room of the hospital's own name and broke it in
            // the middle («صيدناو/ي»): the camera and its mark stay, and the button still says what it is aloud
            android.content.res.Configuration cf = a.getResources().getConfiguration();
            if (cf.screenWidthDp / cf.fontScale >= 340) photoBtn.addView(photoLabel);
            LinearLayout.LayoutParams stateLp = new LinearLayout.LayoutParams(dp(11), dp(11));
            stateLp.setMarginStart(dp(2));
            photoBtn.addView(new Glyphs.Icon(a, hasPhoto ? Glyphs.CHECK : Glyphs.PLUS, sk().cyan), stateLp);
            photoBtn.setContentDescription(Loc.s(hasPhoto ? R.string.photo_change : R.string.photo_add));
            photoBtn.setOnClickListener(v -> RosterPhoto.open(a, h, photoMonth));
            top.addView(photoBtn);
            // the hide-from-the-grid toggle the chips row used to carry: tap the name. It belongs to the name box, not
            // to the whole row: the row's own tap used to catch a thumb that missed the photo button by a millimetre
            // and hid the hospital instead of opening its photo (the fourth review, item 6)
            final boolean hiddenNow = a.sp.getString("hfilt", "").indexOf(ShiftStore.idChar(h)) >= 0;
            final LinearLayout nameBox = new LinearLayout(a);
            nameBox.setGravity(Gravity.CENTER_VERTICAL);
            top.removeView(nm);
            nameBox.addView(nm, new LinearLayout.LayoutParams(-1, -2));
            top.addView(nameBox, 1, new LinearLayout.LayoutParams(0, -2, 1));
            nameBox.setContentDescription(hiddenNow ? Loc.s(R.string.cal_show_hosp) : Loc.s(R.string.cal_hide_hosp));
            nameBox.setOnClickListener(v -> {
                String f = a.sp.getString("hfilt", "");
                char ch = ShiftStore.idChar(h);
                f = f.indexOf(ch) >= 0 ? f.replace(String.valueOf(ch), "") : f + ch;
                a.sp.edit().putString("hfilt", f).apply();
                a.render();
            });
            // the touch area belongs to the row: the photo button has no clickable children, so asking for a fat
            // finger on it did nothing at all (the beta4 work order, item 8)
            Hit.fatFinger(a, top, 48);
            if (hiddenNow) c.setAlpha(0.55f);
            c.addView(top);
            // «من» says which number is which: a bare «٧ / ٢١» reads either way round in Arabic
            TextView fig = a.tv(at.hasRoster() ? DataLayer.attendedLine(at) : Loc.s(R.string.att_empty),
                    UiKit.T_MICRO, sk().muted, true);
            // the same order as the name above: the auto-size configuration resets the line count, so a cap set before
            // it is thrown away and the second line is laid out past the view's own height, where the progress track
            // drawn after it covers the words (English lost «roster» that way at the largest font)
            if (android.os.Build.VERSION.SDK_INT >= 26)
                fig.setAutoSizeTextTypeUniformWithConfiguration(7, UiKit.T_MICRO, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            fig.setMaxLines(2);
            fig.setPadding(0, dp(5), 0, 0);
            c.addView(fig);
            LinearLayout track = new LinearLayout(a);
            // the unfilled part of the measure is a pale track, not the rule colour: a black remainder reads as the
            // filled part on a direction whose rules are ink
            track.setBackground(a.softBox(UiKit.al(0x26, sk().txt), 0));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, dp(5));
            tlp.topMargin = dp(8);
            track.setLayoutParams(tlp);
            double ratio = at.percent() / 100.0;
            if (ratio > 0) {
                View fill = new View(a);
                fill.setBackground(a.softBox(a.hospColor(h), 0));
                track.addView(fill, new LinearLayout.LayoutParams(0, -1, (float) ratio));
                track.addView(new View(a), new LinearLayout.LayoutParams(0, -1, (float) Math.max(0.001, 1 - ratio)));
            }
            c.addView(track);
            if (i % 2 == 0) {
                row = new LinearLayout(a);
                row.setPadding(0, i == 0 ? 0 : dp(6), 0, 0);
                outer.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1);
            clp.setMarginStart(dp(3));
            clp.setMarginEnd(dp(3));
            row.addView(c, clp);
        }
        return outer;
    }

    // ---------- the learned pattern ----------

    /**
     * The learned cycle for this month, or null when there is nothing worth offering. It only reads: the fill
     * happens in the preview sheet, and only when he taps.
     */
    PatternLearn.Result learn(Calendar td, Calendar ps) {
        String mk0 = Sync.monthKey(ps);
        synchronized (this) {
            if (patHas && patVer == DataLayer.dataVer && mk0.equals(patMk)) return patRes;
        }
        PatternLearn.Result r = learnNow(ps);
        synchronized (this) {
            patHas = true; patVer = DataLayer.dataVer; patMk = mk0; patRes = r;
        }
        return r;
    }

    /** The walk itself: three months of reads and the cycle search. Cached by {@link #learn}. */
    private PatternLearn.Result learnNow(Calendar ps) {
        List<String> empty = new ArrayList<>();
        // the period, not the calendar month: a period that starts on the 26th runs into the next month, and the walk
        // stopped at the month end, so the last days of the period were never read
        Calendar c = DataLayer.dayCursor(ps), stop = DataLayer.dayCursor(PeriodCalc.end(ps));
        while (!c.after(stop)) {
            String k = MainActivity.key(c);
            if (a.shiftsOnL("d_", k).isEmpty()) empty.add(k);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        if (empty.isEmpty()) return null;
        String mk = Sync.monthKey(ps);
        String[] w = PatternLearn.window(mk);
        // the window is about three months: one range read fills the cache instead of ninety single-day reads
        a.prefetch("d_", PatternLearn.cal(w[0]), PatternLearn.cal(w[1]));
        List<PatternLearn.Day> days = new ArrayList<>();
        Calendar wc = PatternLearn.cal(w[0]);
        int n = PatternLearn.daysBetween(w[0], w[1]);
        for (int i = 0; i <= n; i++, wc.add(Calendar.DAY_OF_MONTH, 1)) {
            String k = PatternLearn.key(wc);
            // every day of the roster goes in, the rest days too: they are what tells a cycle from a sparse month, and
            // the learner itself decides which of them count as worked
            for (int[] x : a.shiftsOnL("d_", k))
                days.add(new PatternLearn.Day(k, x[0], x[1], x.length > 2 ? x[2] : 0));
        }
        PatternLearn.Result r = PatternLearn.learn(days, mk, empty);
        return r.ok && r.fill > 0 ? r : null;
    }

    /**
     * The sheet puts the suggestion on the month screen itself, above the hospital bars: one line saying what the
     * last three months repeat, and the two buttons. «معاينة وتطبيق» opens the sheet that fills; the card writes
     * nothing on its own.
     */
    View patternCard(Calendar td, Calendar ps) {
        // the period on screen is the one that holds today: a period running 26 January to 25 February carries today
        // in February, and comparing calendar months hid the card for the whole second half of every such period
        if (!MainActivity.key(ps).equals(MainActivity.key(PeriodCalc.start(td, a.startDay(), 0)))) return null;
        final String mk = Sync.monthKey(ps);
        if (mk.equals(a.sp.getString("patDismissMonth", ""))) return null;
        final PatternLearn.Result r = learn(td, ps);
        if (r == null) return null;
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(sk().m.flat
            ? a.box(UiKit.al(0x1E, sk().cyan), UiKit.al(0x59, sk().cyan), sk().m.radius)
            : Glass.surface(sk().m.radius, sk().cyan, 0.55f));
        box.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
        blp.topMargin = dp(10);
        box.setLayoutParams(blp);
        box.addView(a.tv(Loc.s(R.string.pat_label), UiKit.T_MICRO, sk().cyan, true));
        TextView line = a.tv(patternLine(r), UiKit.T_SMALL, sk().txt, true);
        line.setPadding(0, dp(5), 0, 0);
        box.addView(line);
        LinearLayout btns = new LinearLayout(a);
        btns.setPadding(0, dp(11), 0, 0);
        // white on the fill, not the darkened tone used for text on a pale background
        TextView go = a.tv(Loc.s(R.string.pat_preview), UiKit.T_MICRO,
                UiKit.inkOnSolid(UiKit.solid(sk().cyan)), true);
        go.setGravity(Gravity.CENTER);
        go.setPadding(dp(10), dp(9), dp(10), dp(9));
        go.setBackground(sk().m.flat ? a.box(UiKit.solid(sk().cyan), 0, Ctrl.CORNER) : Glass.accent(12, sk().cyan));
        go.setOnClickListener(v -> patternSheet(r, mk, ps));
        TextView no = a.tv(Loc.s(R.string.pat_not_now), UiKit.T_MICRO, sk().muted, true);
        no.setGravity(Gravity.CENTER);
        no.setPadding(dp(10), dp(9), dp(10), dp(9));
        no.setBackground(sk().m.flat ? a.box(android.graphics.Color.TRANSPARENT, sk().line, Ctrl.CORNER) : a.chipOff());
        no.setOnClickListener(v -> { a.sp.edit().putString("patDismissMonth", mk).apply(); a.render(); });
        btns.addView(go, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1);
        nlp.setMarginStart(dp(6));
        btns.addView(no, nlp);
        box.addView(btns);
        return box;
    }

    /** The shift a pattern repeats, in words: «Night on Sun & Mon» reads, «N on Sun & Mon» does not. */
    String patternKind(int k) {
        if (k == 0) return Loc.en ? "Day" : "\u0646\u0647\u0627\u0631";
        if (k == 1) return Loc.en ? "Night" : "\u0644\u064a\u0644";
        // A, B, AC and BC are kinds 5, 6, 8 and 9: a five-entry table threw ArrayIndexOutOfBounds on a week led by
        // any of them and took the whole month screen down with it. The names come from the same table the rest of
        // the app prints, and an index outside it is answered rather than thrown.
        if (k >= 0 && k < MainActivity.KIND_NAME.length) {
            String n = MainActivity.KIND_NAME[k];
            if (n != null && n.length() > 0) return n;
        }
        // an index outside the table, or a name that is not loaded yet, is not a day shift: saying "Day" for it
        // showed a retired shift as a morning one, and a null name printed "null" into the line
        return Loc.en ? "?" : "\u061f";
    }

    /** «آخر ٣ شهور: نابت يوم الحد والاتنين» when the cycle is a week, otherwise the cycle itself. */
    String patternLine(PatternLearn.Result r) {
        if (r.cycle == 7) {
            boolean[] hit = new boolean[7];
            int any = 0;
            int[] tally = new int[10];   // one slot per shift kind: A, B, AC and BC are 5, 6, 8 and 9
            for (java.util.Map.Entry<String, int[]> e : r.fills.entrySet()) {
                int[] sh = e.getValue();
                if (ShiftStore.off(sh[0])) continue;
                tally[sh[0]]++;
                Calendar c = PatternLearn.cal(e.getKey());
                int i = (c.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
                if (!hit[i]) { hit[i] = true; any++; }
            }
            if (any > 0 && any < 7) {
                // the line names the pattern the way a colleague would say it: the shift, then the days it lands on
                int best = 0;
                for (int k = 1; k < tally.length; k++) if (tally[k] > tally[best]) best = k;
                // three or more days running are a span, not a list: «Sat – Thu» names the pattern, six «&» do not
                int first = -1, last = -1, n = 0;
                boolean run = true;
                for (int i = 0; i < 7; i++) if (hit[i]) {
                    if (first < 0) first = i;
                    else if (i != last + 1) run = false;
                    last = i;
                    n++;
                }
                String days;
                // the short names are Latin abbreviations, which Arabic does not abbreviate: it says «من السبت إلى الخميس»
                String[] names = Loc.en ? UiKit.DAYS_SHORT : UiKit.DAYS;
                if (n >= 3 && run) days = Loc.f(Loc.en ? R.string.pat_week_span : R.string.pat_week_span_ar, names[first], names[last]);
                else {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < 7; i++) if (hit[i]) {
                        if (sb.length() > 0) sb.append(Loc.s(R.string.s299));
                        sb.append(names[i]);
                    }
                    days = sb.toString();
                }
                return Loc.f(R.string.pat_week_line, patternKind(best), days);
            }
        }
        return Loc.f(R.string.pat_cycle, a.numLoc(r.cycle), r.start.length() > 0 ? dayShort(r.start) : "—");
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
        TextView v = a.tv(value, UiKit.T_TITLE, sk().txt, true);
        v.setGravity(Gravity.CENTER);
        TextView l = a.tv(label, UiKit.T_MICRO, sk().muted, false);
        l.setGravity(Gravity.CENTER);
        col.addView(v);
        col.addView(l);
        return col;
    }

    void patternSheet(final PatternLearn.Result r, final String mk, Calendar ps) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        android.graphics.drawable.GradientDrawable sheet = new android.graphics.drawable.GradientDrawable();
        sheet.setColor(sk().card);
        sheet.setCornerRadius(dp(26));
        if (UiKit.guardBorderDp() > 0) sheet.setStroke(Math.max(1, dp(UiKit.guardBorderDp())), sk().cyan);
        box.setBackground(sheet);
        box.setPadding(dp(16), dp(14), dp(16), dp(14));
        box.addView(a.tv(Loc.f(R.string.pat_title, MainActivity.MONTHS[ps.get(Calendar.MONTH)]), UiKit.T_TITLE, sk().cyan, true));
        TextView learned = a.tv(Loc.s(R.string.pat_learned), UiKit.T_MICRO, sk().muted, false);
        learned.setPadding(0, dp(3), 0, 0);
        box.addView(learned);
        TextView cy = a.tv(Loc.f(R.string.pat_cycle, a.numLoc(r.cycle), r.start.length() > 0 ? dayShort(r.start) : "—"), UiKit.T_SMALL, sk().txt, false);
        cy.setPadding(0, dp(9), 0, 0);
        box.addView(cy);
        LinearLayout row = new LinearLayout(a);
        row.setPadding(0, dp(11), 0, 0);
        row.addView(fig(Loc.s(R.string.pat_match), a.numLoc(Math.round(r.match * 100)) + "%"), a.weight());
        // the number belongs with the word: «أيام» on its own says nothing, and this is the count he is agreeing to
        row.addView(fig(Loc.s(R.string.pat_fill_days), a.numLoc(r.fill) + " " + Loc.plural(r.fill, R.string.day_1, R.string.day_2, R.string.day_few, R.string.day_many)), a.weight());
        row.addView(fig(Loc.s(R.string.pat_unsure), a.numLoc(r.unsure) + " " + Loc.plural(r.unsure, R.string.day_1, R.string.day_2, R.string.day_few, R.string.day_many)), a.weight());
        box.addView(row);
        LinearLayout br = new LinearLayout(a);
        br.setPadding(0, dp(12), 0, 0);
        TextView fill = a.pill(Loc.s(R.string.pat_fill), sk().cyan, true);
        fill.setMinimumHeight(dp(48));
        fill.setOnClickListener(v -> fillPattern(r, mk));
        TextView no = a.pill(Loc.s(R.string.pat_not_now), sk().muted, false);
        no.setMinimumHeight(dp(48));
        no.setOnClickListener(v -> { a.sp.edit().putString("patDismissMonth", mk).apply(); a.render(); });
        br.addView(fill, a.weight());
        br.addView(no, a.weight());
        box.addView(br);
        TextView note = a.tv(Loc.s(R.string.pat_undo_note), UiKit.T_MICRO, sk().muted, false);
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
                // a past day is locked, and the pattern has no business writing into the roster behind him
                if (a.ex.locked(PatternLearn.cal(e.getKey()))) continue;
                List<int[]> l = a.shiftsOnL("d_", e.getKey());
                a.putShift(e.getKey(), l, e.getValue()[0], e.getValue()[1]);
                a.saveShifts(e.getKey(), l, false);
            }
        } catch (RuntimeException bx) { a.batchFail(); throw bx; } finally { a.endBatch(); }
        a.syncOut();
        a.sp.edit().putString("patDismissMonth", mk).apply();
        a.render();
        a.showUndo(Loc.f(R.string.pat_filled, Loc.plural(days0.size(), R.string.day_1, R.string.day_2, R.string.day_few, R.string.day_many)),
                () -> {
                    a.restoreSnap(snap, days0);
                    // the month is empty again, so the offer it dismissed comes back with it
                    a.sp.edit().remove("patDismissMonth").apply();
                    a.render();
                });
    }

    void clearWishes() {
        new Dlg.Builder(a).setMessage(Loc.s(R.string.s6))
            .setPositiveButton(Loc.s(R.string.s7), (dd, w) -> {
                int n = clearWishesNow();
                a.showUndo(Loc.s(R.string.s50) + MainActivity.ar(n) + " " + Loc.plural(n, R.string.day_1, R.string.day_2, R.string.day_few, R.string.day_many),
                        lastUndo);
            }).setNegativeButton(Loc.s(R.string.s8), null).show();
    }

    /**
     * Clears the period's wishes and the notes written on them, as one change, and keeps the undo on {@link #lastUndo}.
     * Only the roster on screen's wishes go: another roster's wish on the same date stays, as a save leaves it.
     *
     * The notes used to stay behind: the wishes were deleted and their notes were not, so the next wish written on that
     * day wore a note he had written for a different shift. The walk also stepped with the period's own Calendar and
     * compared it to a day of another kind; both ends now come from {@link DataLayer#dayCursor}.
     *
     * @return how many days held a wish
     */
    int clearWishesNow() {
        final java.util.LinkedHashMap<String, String> rows = new java.util.LinkedHashMap<>();
        final java.util.LinkedHashMap<String, String> notes = new java.util.LinkedHashMap<>();
        int n = 0;
        a.beginBatch();
        try {
            for (Calendar c = DataLayer.dayCursor(a.periodStart()), e = DataLayer.dayCursor(a.periodEnd()); !c.after(e); c.add(Calendar.DAY_OF_MONTH, 1)) {
                String k = MainActivity.key(c);
                List<int[]> ws = a.shiftsOnL("r_", k);
                if (ws.isEmpty()) continue;
                String raw = a.db().getRaw("r_" + k);
                if (raw != null) rows.put(k, raw);
                // another roster's wish on this date is not his to lose here: the day is one row for every roster,
                // and the clear deleted the whole row, so a wish he never saw went with it. The keep rule is the one
                // a save uses, so the two cannot disagree (the review of 54006797).
                List<int[]> keep = new ArrayList<>();
                if (raw != null) {
                    List<Integer> mine = a.hids();
                    for (int[] x : ShiftStore.parseAll(raw))
                        if (!MainActivity.off(x[0]) && !mine.contains(x[1]) && a.allHids().contains(x[1])) keep.add(x);
                }
                for (int[] x : ws) {
                    String note = a.db().getNote("r", k, x[0], x[1]);
                    if (note != null) notes.put(k + "|" + x[0] + "|" + x[1], note);
                }
                n++;
                a.db().putRaw("r_" + k, keep.isEmpty() ? null : ShiftStore.encode(keep));
                for (int[] x : ws) a.db().setNote("r", k, x[0], x[1], null);
            }
        } catch (RuntimeException bx) { a.batchFail(); throw bx; } finally { a.endBatch(); }
        a.selected.clear(); a.render();
        lastUndo = () -> {
            a.beginBatch();
            try {
                for (java.util.Map.Entry<String, String> e2 : rows.entrySet()) a.db().putRaw("r_" + e2.getKey(), e2.getValue());
                for (java.util.Map.Entry<String, String> e2 : notes.entrySet()) {
                    String[] q = e2.getKey().split("\\|");
                    a.db().setNote("r", q[0], Integer.parseInt(q[1]), Integer.parseInt(q[2]), e2.getValue());
                }
            } catch (RuntimeException bx) { a.batchFail(); throw bx; } finally { a.endBatch(); }
            a.render();
        };
        return n;
    }

    /** The undo of the last wish clear, so the dialog and a test reach the same action. */
    Runnable lastUndo;

    /**
     * The bar that carries what a selection can do. It is a view the host places: in the app it floats above the tab
     * bar, and on the first run it goes into the page's own column above the footer, because a floating bar over a
     * page that has a footer under it rides on the Back / Skip / Next row (his screenshot, 27 December).
     */
    View selBar;
    void selectionBar() {
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(Glass.surface(Ctrl.CORNER, UiKit.solid(sk().cyan), 1f));
        bar.setPadding(dp(8), dp(8), dp(8), dp(8));
        TextView add = a.pill(Loc.s(R.string.s9) + MainActivity.ar(a.selected.size()) + " " + Loc.plural(a.selected.size(), R.string.day_1, R.string.day_2, R.string.day_few, R.string.day_many), sk().cyan, true);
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
            a.showUndo(Loc.s(R.string.s12) + MainActivity.ar(days0.size()) + " " + Loc.plural(days0.size(), R.string.day_1, R.string.day_2, R.string.day_few, R.string.day_many), () -> a.restoreSnap(snap, days0));
        });
        bar.addView(add, a.weight()); bar.addView(del, a.weight());
        selBar = bar;
        if (a.inSetup) return;      // the first run puts it in the page, above its footer
        a.setOverlay(bar, 98);
    }

    /** The phone's own text scale, never below 1: the cell and what it holds are sized from it. */
    float fontScale() { return Math.max(1f, a.getResources().getConfiguration().fontScale); }

    /** The phone's own scale, not floored: the grid needs to know when the text is being read larger than usual. */
    float rawScale() { return a.getResources().getConfiguration().fontScale; }

    /**
     * The air between two cells, and the card's air at its sides. Seven columns have to hold two lines of text, and at
     * a larger font the width is worth more to the circles than the gaps are: the space between the cells is given up
     * first, then the card's own side padding, so the diameter grows instead of the words shrinking.
     */
    int cellGap() { return rawScale() >= 1.2f ? dp(1) : dp(2); }
    int cardSide() { return rawScale() >= 1.2f ? dp(4) : dp(8); }

    /**
     * The month grid: the weekday row over a cell per day, with the geometry, colours and type scale the calendar
     * screen draws. The copy preview draws this same card instead of a grid of its own, so a preview cannot look like
     * a different app.
     */
    LinearLayout monthCard(Calendar ps, Calendar pe, Calendar td) {
    LinearLayout cal = a.card(0);
    // the same air above the header and below the last row: the card wraps the grid, it does not float it
    cal.setPadding(cardSide(), dp(12), cardSide(), dp(12));
    LinearLayout hdr = new LinearLayout(a);
    for (int i = 0; i < 7; i++) {
        // the sheet names the days in full over the grid; the single letters stay on the glass themes, which
        // were drawn with them
        TextView t = sk().m.flat
            ? a.tv(UiKit.DAYS[i], UiKit.T_MICRO, i == 6 ? sk().amberTxt : sk().muted, true)
            : a.tv(MainActivity.DAYS_SHORT[i], 13, i == 6 ? sk().amberTxt : sk().muted, true);
        t.setMaxLines(1);
        // a weekday name is never cut: it gives up a point of size instead, the way a hospital name does
        if (android.os.Build.VERSION.SDK_INT >= 26)
            t.setAutoSizeTextTypeUniformWithConfiguration(7, UiKit.T_MICRO, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        t.setGravity(Gravity.CENTER);
        // the same margins the day cells use, or the weekday row and the grid sit on two different grids
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(0, -2, 1);
        hp.setMargins(cellGap(), dp(2), cellGap(), dp(6));
        hdr.addView(t, hp);
    }
    cal.addView(hdr);
    int lead = (ps.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
    List<Calendar> days = new ArrayList<>();
    Calendar cc = DataLayer.dayCursor(ps), lastDay = DataLayer.dayCursor(pe);
    while (!cc.after(lastDay)) { days.add((Calendar) cc.clone()); cc.add(Calendar.DAY_OF_MONTH, 1); }
    int idx = -lead, rowN = 0;
    while (idx < days.size()) {
        LinearLayout row = new LinearLayout(a);
        for (int col = 0; col < 7; col++, idx++) {
            // an empty slot is a square cell with nothing in it, so a short last row is the same height as the rest
            if (idx < 0 || idx >= days.size()) row.addView(new SquareCell(a), cellLp());
            else {
                View cell = cell(days.get(idx), td);
                row.addView(cell, cellLp());
                // a wave of pop-ins from the first cell
                // a preview opens already built: the pop-in wave is the screen arriving, not a month being previewed
                if (a.curAnim && pv == null) Glass.pop(cell, rowN * MotionFx.STAGGER);
            }
        }
        cal.addView(row);
        rowN++;
    }
    return cal;
    }

    /**
     * What the marks in the cells mean, one line under the grid: the same five states the day sheet offers, each in
     * its own colour, so a reader who was not told can read the month without tapping it.
     */
    View marksKey() {
        // The six entries wrap onto a second line when the width runs out. In one row that neither wrapped nor
        // scrolled, the last entry was squeezed until the phrase broke inside itself: «في» on one line and «الميعا»
        // «د» on the next, which reads as a different word. A whole entry on the next line is the honest layout.
        FlowRow row = new FlowRow(a, dp(6));
        for (int i = 0; i < UiKit.ST_MARK.length; i++) {
            TextView t = a.tv(UiKit.ST_MARK[i].trim() + " " + UiKit.ST_NAME[i], 10, sk().stCol[i], false);
            t.setPadding(dp(4), dp(8), dp(4), 0);
            row.addView(t);
        }
        // on time is the one state with no mark of its own, and the grid draws it in green: a colour with no entry
        // in this line is a colour the reader has to guess at. It goes last, in the same type, and the five that were
        // here keep their order and their size.
        TextView onTime = a.tv(UiKit.ST_ON_MARK + " " + Loc.s(R.string.lead_on_time), 10, sk().green, false);
        onTime.setPadding(dp(4), dp(8), dp(4), 0);
        row.addView(onTime);
        return row;
    }

    // ---- preview mode: the same month, drawn from a roster that has not been saved yet -------------------------
    /** Day key to the shifts it would take, or null when the screen is drawing the real roster. */
    java.util.Map<String, java.util.List<int[]>> pv;
    /** The days he has tapped out of the preview. */
    java.util.Set<String> pvOut;
    /** Redraws the preview after a tap. */
    Runnable pvRedraw;

    /**
     * A day cell that is always a square: its height is its own width, whatever the font scale does to the row. At 1.3
     * the cell used to grow to 56dp x fontScale while its width stayed a seventh of the grid, so the circle it draws at
     * the default size became a vertical pill. The two lines inside share the square and give up size instead.
     */
    static class SquareCell extends LinearLayout {
        SquareCell(android.content.Context c) { super(c); }
        /**
         * False on a theme whose days are four-sided. There the words get the whole width of the day instead of the
         * chord of a circle, and the two lines' boxes are allowed to share the blank leading between them: that is
         * what lets the shift's code be read at arm's length instead of sitting at the size a circle leaves it.
         */
        boolean round = true;
        /** The air between the ring's stroke and the words: the stroke is 2dp, and a word on the stroke reads as cut. */
        private int inset() { return Glass.dp(5); }
        /** The fixed air between the number and the line under it, which does not shrink with the share. */
        private int gap() { return Glass.dp(2); }
        /**
         * The circle's diameter: the background is drawn inside the cell's own padding (a dp at the sides, seven above
         * and two below), so the circle is the shorter of the padded box's two sides, and it is not centred on the
         * cell - the content is centred on the circle, not on the square around it.
         */
        private int circle(int side) {
            int w = side - getPaddingLeft() - getPaddingRight();
            int h = side - getPaddingTop() - getPaddingBottom();
            return Math.max(1, Math.min(w, h));
        }
        /**
         * The square that fits inside the circle, its side the diameter over the root of two. A line laid to the
         * cell's own edges leaves the circle at the corners - at 1.3 that cut the descent of «Off» and put the foot of
         * «D» outside the circle on the left - so every line is laid inside this square, where its box cannot leave the
         * circle whatever the line says. The lines then give up size until each one's own ink fits its box.
         */
        private int usable(int side) { return Math.max(1, Math.round(circle(side) * 0.7071f)); }
        /** The shares of the usable square, top to bottom: the number leads, and a third line gets the least. */
        private float[] shares(int n) {
            if (n == 2) return new float[]{0.58f, 0.42f};
            if (n >= 3) return new float[]{0.42f, 0.36f, 0.22f};
            return new float[]{1f};
        }
        /**
         * Each line's box, from the circle's centre: a line sits at its own height in the circle, so it may be as wide
         * as the circle is at that height, which near the middle is the full diameter and at the edges is nothing. The
         * inscribed square was too strict - it gave every line the width of the narrowest place in the circle, and at
         * 1.3 that made the day number smaller than it is at the default font, which is the opposite of what a larger
         * font is for.
         */
        private int[][] boxes(int w) {
            int n = getChildCount();
            int[][] out = new int[n][4];
            if (n == 0) return out;
            if (!round) {
                int l = getPaddingLeft(), r0 = w - getPaddingRight();
                int t0 = getPaddingTop(), h0 = w - getPaddingTop() - getPaddingBottom();
                if (n == 1) { out[0] = new int[]{l, t0, r0, t0 + h0}; return out; }
                // the number over the code, each in a little more than half the day
                int part = Math.round(h0 * 0.60f);
                out[0] = new int[]{l, t0, r0, t0 + part};
                out[1] = new int[]{l, t0 + h0 - part, r0, t0 + h0};
                for (int i = 2; i < n; i++) out[i] = new int[]{l, t0 + h0 - part / 2, r0, t0 + h0};
                return out;
            }
            int d = circle(w), r = d / 2;
            int vIn = Math.round(d * 0.08f);
            int avail = Math.max(n, d - 2 * vIn - gap() * (n - 1));
            float[] share = shares(n);
            int cx = (getPaddingLeft() + w - getPaddingRight()) / 2;
            int cy = (getPaddingTop() + w - getPaddingBottom()) / 2;
            if (n == 2) {
                // the number over the code. A line's box carries a third of its height as blank leading, so the two
                // boxes overlap by that much and both lines are drawn larger than half a circle each would allow
                int part = Math.round(d * 0.58f), up = Math.round(d * 0.06f);
                for (int i = 0; i < 2; i++) {
                    int top = i == 0 ? cy - r + up : cy + r - part - up / 2;
                    double off = Math.abs(top + part / 2 - cy);
                    int lw = Math.max(1, (int) Math.floor(2 * Math.sqrt(Math.max(0, (double) r * r - off * off))) - Glass.dp(4));
                    out[i] = new int[]{cx - lw / 2, top, cx + lw / 2, top + part};
                }
                return out;
            }
            // the lines are centred on the circle, not stacked from its top: started at the top, the day number sat
            // where the circle is narrowest, its box was the chord there, and at the largest font it gave up size until
            // it hit the floor - the number read at 6sp in a cell three times its width (his screenshot, 27 December).
            // Centred, the number sits in the widest band, where the chord is the diameter.
            int[] hs = new int[n];
            int total = 0;
            int used0 = 0;
            for (int i = 0; i < n; i++) {
                hs[i] = i == n - 1 ? Math.max(1, avail - used0)
                        : Math.max(1, Math.round(avail * share[Math.min(i, share.length - 1)]));
                used0 += hs[i];
                total += hs[i];
            }
            int y = cy - (total + gap() * (n - 1)) / 2;
            int used = 0;
            for (int i = 0; i < n; i++) {
                int h = hs[i];
                used += h;
                // the chord is measured at the middle of the line's band, not at its worst edge: a line's ink sits
                // centred in its box, so the widest place its words reach is the band's own middle. Measured at the
                // edge, the two markers of a two-shift day were given the chord near the bottom of the circle, the row
                // squeezed the first marker to its padding, and its letter disappeared (the dark 1.3 frame, day 7).
                double dy = Math.abs(y + h / 2 - cy);
                double half = Math.sqrt(Math.max(0, (double) r * r - dy * dy));
                int lw = Math.max(1, (int) Math.floor(2 * half) - Glass.dp(1));
                out[i] = new int[]{cx - lw / 2, y, cx + lw / 2, y + h};
                y += h + gap();
            }
            return out;
        }
        @Override protected void onMeasure(int wSpec, int hSpec) {
            // first for the width the column gives, then each line into its own box inside the circle: a measured
            // height is what lets a line give up a point of size instead of being pushed out of the cell
            super.onMeasure(wSpec, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
            int w = getMeasuredWidth();
            int[][] box = boxes(w);
            for (int i = 0; i < box.length; i++) fit(getChildAt(i), box[i][2] - box[i][0], box[i][3] - box[i][1]);
            setMeasuredDimension(w, w);
        }

        /**
         * The size each line was given, before the cell ever took any of it away. Recorded as the line is added, not
         * on the first fit: a line measured once before it reached this cell - a platform autosize step, a first pass
         * at a narrower width - had already given up size by then, and the cell took that smaller number as the size
         * it was meant to draw at, so the day number settled at 36px where the type scale asks for 66 (the 1.3 frames,
         * 27 December).
         */
        private final java.util.Map<View, Float> given = new java.util.WeakHashMap<>();

        @Override public void addView(View child, int index, android.view.ViewGroup.LayoutParams p) {
            if (child instanceof TextView) given.put(child, ((TextView) child).getTextSize());
            super.addView(child, index, p);
        }

        /**
         * A line gives up size until its own ink sits in its box. The platform's shrink-to-fit measures the box a line
         * is laid into, not the ink, and at the default font it took the code all the way to its floor - so the code
         * was smaller at 1.0 than at 0.85, which is the one thing a larger font must never do.
         */
        private void fit(View ch, int w, int h) {
            if (ch instanceof TextView) {
                TextView t = (TextView) ch;
                Float was = given.get(t);
                if (was == null) { was = t.getTextSize(); given.put(t, was); }
                String s = String.valueOf(t.getText());
                android.text.TextPaint p = t.getPaint();
                // the intended size, on a whole dp like every size this cell hands out: 0.85 of the design size is not
                // a whole dp, so a line that kept it read a point larger than the same line at the default font, whose
                // size was cut down to the same whole dp by the search below. One grid for both, and the smaller font
                // can no longer come out ahead of the larger one.
                float floor = Glass.dp(6);
                float px = Math.max(floor, (float) Math.floor(was / Glass.dp(1)) * Glass.dp(1));
                if (!inkFits(p, s, px, w, h)) {
                    // the largest size that fits, not a step down until something does: the answer depends on the box
                    // alone, so the same box always gives the same size and a bigger box always gives a bigger one -
                    // a larger font can then never come back with smaller words
                    float lo = floor, hi = was;
                    for (int i = 0; i < 22; i++) {
                        float mid = (lo + hi) / 2f;
                        if (inkFits(p, s, mid, w, h)) lo = mid; else hi = mid;
                    }
                    // and on a whole dp: a box a pixel wider must not come back with a point more of type, or a
                    // larger font can lose a pixel to rounding and read smaller than the one below it
                    px = Math.max(floor, (float) Math.floor(lo / Glass.dp(1)) * Glass.dp(1));
                }
                t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, px);
            }
            // measured twice: the first pass builds the line layout at the size just set, and a view measured once at
            // a new size keeps the layout it came in with, which then draws a line taller than the box it was given
            ch.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
            ch.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
        }

        /**
         * Whether the line's own ink sits inside the box at this size: the advance width, and the glyphs' own bounds -
         * the ink, not the font's line box. The line box carries the font's leading above and below, about a third of
         * the size again, and a line was giving that leading away before it gave away anything anyone can see: the day
         * number at the largest font stopped at 36px where the box held 57px of real ink (his frames, 27 December).
         */
        private boolean inkFits(android.text.TextPaint p, String s, float px, int w, int h) {
            p.setTextSize(px);
            android.graphics.Rect b = new android.graphics.Rect();
            p.getTextBounds(s, 0, s.length(), b);
            if (p.measureText(s) > w) return false;
            // the line box is centred in the view, and the ink sits inside that box at the font's own ascent: a line
            // whose ink is shorter than the box can still hang below it when the box is taller than the view, which is
            // what a page check found at the largest font - the ink ended 9px under a 57px view. Both edges are asked
            // both: the line box the view lays the text into has to fit the box it is given, or a line can sit partly
            // outside a view it "fits" - the page check found the ink 9px under a 57px view that way - and the ink
            // itself has to sit inside it once the box is centred
            android.graphics.Paint.FontMetricsInt fm = p.getFontMetricsInt();
            int line = fm.bottom - fm.top;
            if (line > h) return false;
            int inkTop = (h - line) / 2 - fm.top + b.top;
            return inkTop >= 0 && inkTop + b.height() <= h;
        }
        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int w = r - l;
            if (getChildCount() == 0) { super.onLayout(changed, l, t, r, b); return; }
            int[][] box = boxes(w);
            for (int i = 0; i < box.length; i++) getChildAt(i).layout(box[i][0], box[i][1], box[i][2], box[i][3]);
        }
    }

    LinearLayout.LayoutParams cellLp() {
        // 56 dp holds the number and the code at the default size only: the cell grows with the system font (B-5)
        float fs = fontScale();
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Math.round(dp(56) * fs), 1);
        // the ruled page has no air between its days: the line under one day runs into the line under the next
        boolean ruled = Face.now() == Face.INK;
        p.setMargins(ruled ? 0 : cellGap(), ruled ? dp(1) : dp(2), ruled ? 0 : cellGap(), ruled ? dp(1) : dp(2));
        return p;
    }

    /**
     * A day on a theme whose days are four-sided: the number, the code under it at a size that reads, and the
     * hospital's own colour where this theme puts it. A day with two shifts shows both codes, and the surface carries
     * both hospitals' colours in the same order as the codes.
     */
    private void faceCell(SquareCell c, int face, List<int[]> l, String dn, boolean isToday, boolean past, boolean clash) {
        List<int[]> w = new ArrayList<>();
        for (int[] x : l) if (!MainActivity.off(x[0])) w.add(x);
        boolean shift = !w.isEmpty();
        int colour = shift ? a.hospColor(w.get(0)[1]) : sk().muted;
        int second = w.size() > 1 ? a.hospColor(w.get(1)[1]) : 0;
        c.setBackground(new Face.Day(face, sk(), colour, second, shift, isToday));
        int foot = face == Face.AMOLED && shift ? 7 : face == Face.INK ? 5 : 2;
        c.setPadding(dp(2), dp(face == Face.SAND && shift ? 6 : 2), dp(2), dp(foot));
        int ink = second != 0 ? sk().txt : Face.numberInk(face, sk(), colour, shift);
        if (!shift && past) ink = sk().muted;
        TextView num = a.cellText(dn, 17, ink, isToday || shift);
        if (clash) Loc.direction(num);
        c.addView(num);
        if (l.isEmpty()) return;
        if (w.size() < 2) {
            int[] x = shift ? w.get(0) : l.get(0);
            int code = a.answeredOnTime(x) && face != Face.EMERALD && face != Face.CONTRAST
                    ? UiKit.readable(sk().green, Face.surface(face, sk(), colour, true), sk().txt, 4.5)
                    : Face.codeInk(face, sk(), colour, !shift);
            c.addView(a.cellText(a.kindLbl(x), shift ? 16 : 12, code, shift));
            return;
        }
        // two shifts or more: the codes side by side, each in the ink that reads on its own half
        LinearLayout codes = new LinearLayout(a);
        codes.setGravity(Gravity.CENTER);
        Loc.applyDirection(codes);
        boolean solid = face == Face.EMERALD || face == Face.CONTRAST;
        for (int q = 0; q < 2; q++) {
            int[] x = w.get(q);
            int hc = a.hospColor(x[1]);
            TextView t = a.cellText(MainActivity.KIND_NAME[x[0]], 13, solid ? UiKit.inkOnSolid(hc)
                    : Face.codeInk(face, sk(), hc, false), true);
            if (android.os.Build.VERSION.SDK_INT >= 26)
                t.setAutoSizeTextTypeUniformWithConfiguration(7, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            codes.addView(t, new LinearLayout.LayoutParams(0, -1, 1));
        }
        if (w.size() > 2) codes.addView(a.cellText("+" + MainActivity.ar(w.size() - 2), 9, ink, true),
                new LinearLayout.LayoutParams(-2, -1));
        c.addView(codes);
    }

    View cell(Calendar d, Calendar td) {
        final String k = MainActivity.key(d);
        // in a preview the cell shows what the day would take, not what it holds: same cell, different source
        List<int[]> l = new ArrayList<>(pv == null ? a.shiftsOn(k)
                : (pv.get(k) == null ? java.util.Collections.<int[]>emptyList() : pv.get(k)));
        Collections.sort(l, (x, y) -> Integer.compare(x[1], y[1]));
        boolean hidAny = false;
        String hf = a.sp.getString("hfilt", "");
        if (hf.length() > 0) for (int q = l.size() - 1; q >= 0; q--) if (!MainActivity.off(l.get(q)[0]) && hf.indexOf(ShiftStore.idChar(l.get(q)[1])) >= 0) { l.remove(q); hidAny = true; }
        boolean isToday = k.equals(MainActivity.key(td));
        List<DataLayer.Clash> dayClashes = a.clashesOn(k);
        boolean clash = !dayClashes.isEmpty();
        // the day number stays a number: the clash is a quiet dot on the cell now, not a sign inside the date
        // (his list of 24 December, item 2), because a sign beside the number made every other day look wrong too
        String dn = MainActivity.ar(d.get(Calendar.DAY_OF_MONTH));
        boolean sel = a.selected.contains(k);
        boolean past = d.before(td) && !isToday;
        int wd = (d.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        SquareCell c = new SquareCell(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        final int face = Face.now();
        c.round = Face.roundDays(face);
        if (!c.round) {
            faceCell(c, face, l, dn, isToday, past, clash);
        } else if (l.size() <= 1) {
            int ink = l.isEmpty() ? (isToday ? MainActivity.txtOn(sk().cyan) : (past ? sk().muted : sk().txt)) : a.inkOf(l.get(0));
            android.graphics.drawable.Drawable bg = l.isEmpty() ? (wd == 6 ? Glass.surface(DAY_R, sk().amber, 0f) : Glass.faint(DAY_R)) : Glass.accent(DAY_R, a.fillOf(l.get(0)));
            // on the sheet themes a day is a pale tint with its own hairline, and today is the dashed one: the
            // colour marks the cell instead of flooding it, which is what keeps a month readable at a glance
            // a rest cell has no colour of its own, so it is tinted from the muted ink: tinted from the header
            // colour it would be the card's own value, and the word on it would read as an empty cell
            if (sk().m.flat) {
                boolean rest = !l.isEmpty() && MainActivity.off(l.get(0)[0]) && l.get(0)[0] == 3;
                int sc = l.isEmpty() ? sk().muted : rest ? sk().muted : a.fillOf(l.get(0));
                // the tint is the day's own colour and the ring is the theme's accent, which is how the sheets mark
                // today on every direction
                bg = isToday ? a.todayCell(sc, DAY_R) : a.tinted(sc, DAY_R, false);
                if (!l.isEmpty()) ink = sk().txt;
            }
            // a preview is a month of what would be written, not a month of blank cells: an empty day carries no
            // surface at all there, so the days that would take a shift are the only ones with weight
            if (pv != null && l.isEmpty()) bg = null;
            c.setBackground(bg);
            c.setPadding(dp(1), dp(7), dp(1), dp(2));
            TextView dn1 = a.cellText(dn, 17, ink, true);
            if (clash) Loc.direction(dn1);
            c.addView(dn1);
            // a day with no record is blank on the sheet: printing «Off» under it says he is off on a day nothing
            // has been written for, which is a different claim. A real Off day still shows its own code below.
            if (l.isEmpty() && pv == null && !a.reqMode && !hidAny && !sk().m.flat) c.addView(a.cellText(Loc.s(R.string.s13), 11, MainActivity.al(0xCC, sk().muted), false));
            if (!l.isEmpty()) {
                int[] x = l.get(0);
                // the code carries the shift's own colour on the sheet, not white on the hospital's colour.
                // A rest day is the same state whether it is a recorded Off or an empty day, so it reads Off in both
                // languages - it used to read «راحة» here and Off there, two words for one state on one screen.
                boolean rest = MainActivity.off(x[0]) && x[0] == 3;
                // an answered shift with nothing wrong with it is drawn in the green the day screen gives
                // «في الميعاد»: on time has no glyph of its own, and without this the month could not tell it from a
                // shift he had never touched. The five marks keep their own colours and the counts do not change.
                TextView code = a.cellText(a.kindLbl(x), 15,
                        sk().m.flat ? (rest ? a.readableOn(sk().muted) : a.answeredOnTime(x) ? a.readableOn(sk().green) : a.scText(x)) : ink, true);
                // the second line takes half the square, like the number above it: sharing it keeps both, and a line
                // that does not fit gives up a point of size rather than disappearing (his rule, 27 December)
                c.addView(code, new LinearLayout.LayoutParams(-1, 0, 1f));
            }
        } else {
            c.setBackground(Glass.surface(DAY_R, sk().cyan, 0.35f));
            c.setPadding(dp(3), dp(4), dp(3), dp(3));
            // a day with a shift at each hospital has to fit the same cell height as a day with one: the number
            // and two codes are set at sizes that add up inside it, instead of splitting the height by weight and
            // letting the second code spill out of the cell
            // one sizer for the cell, not two: the platform's autosize was cutting this line down to its own floor
            // before the cell's fit ever saw it, so at the largest font the day number drew smaller than the two
            // markers under it (the dark 1.3 frame, day 7). The cell's fit is the only thing that decides a size here.
            // the day number is the same size in every cell: at 13 it drew smaller than the two markers under it in
            // the largest font (11.5sp against 15.4sp on a one-shift day), and the cell's fit decides what it can hold
            TextView num = a.cellText(dn, 17, isToday ? MainActivity.txtOn(sk().cyan) : sk().txt, true);
            if (clash) Loc.direction(num);
            // the number takes the top of the square and the code the bottom, so each line has a height to fit into
            c.addView(num, new LinearLayout.LayoutParams(-1, 0, 1f));
            int shown2 = Math.min(2, l.size()), more = l.size() - shown2;
            // two shifts share one line, and each carries its own hospital's colour and its own letter (his voice
            // note of 24 December): the mark glyph is what made each chip wider than the cell could give it, so the
            // two ran over one another. In a cell with more than one shift the letter and the colour say which
            // shift and whose it is, and a third or fourth is a count beside them rather than a fourth thing here
            LinearLayout codes = new LinearLayout(a);
            codes.setGravity(Gravity.CENTER_HORIZONTAL);
            // the halves' order is stated here and not inherited: the row used to take its direction from whatever
            // parent it happened to be attached to, and two render paths produced the same day with the hospitals on
            // opposite sides. The corners are drawn from UiKit.RTL already, so the order is drawn from it too.
            Loc.applyDirection(codes);
            for (int q = 0; q < shown2; q++) {
                int[] x = l.get(q);
                TextView h2 = a.cellText(MainActivity.KIND_NAME[x[0]], 9, a.inkOf(x), true);
                // one block split down the middle: the two halves meet, and only the outer corners are rounded, so a
                // day with two shifts reads as one day with two, not as two chips that happen to sit together
                // a compact rounded square per shift, not two halves of one capsule: he rejected the capsule on
                // 22 December and approved these markers, and two halves read as one control split in two rather
                // than as two shifts on one day (his screenshot of 27 December, the pill on day 7)
                android.graphics.drawable.GradientDrawable half = new android.graphics.drawable.GradientDrawable();
                half.setColor(a.answeredOnTime(x) ? sk().green : a.fillOf(x));
                float rr = dp(5);
                half.setCornerRadii(new float[]{rr, rr, rr, rr, rr, rr, rr, rr});
                h2.setBackground(half);
                h2.setPadding(dp(3), dp(1), dp(3), dp(1));
                h2.setMaxLines(1);
                h2.setGravity(Gravity.CENTER);
                if (android.os.Build.VERSION.SDK_INT >= 26)
                    h2.setAutoSizeTextTypeUniformWithConfiguration(7, 9, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
                // a chip is as wide as its own letter and no wider: with weight 1 the two of them took the whole
                // row and the count beside them was pushed into the cell's edge
                LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-2, -2);
                if (q > 0) hp.setMarginStart(dp(2));
                codes.addView(h2, hp);
            }
            if (more > 0) {
                TextView pm = a.cellText("+" + MainActivity.ar(more), 9, sk().txt, true);
                pm.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2);
                pl.setMarginStart(dp(2));
                codes.addView(pm, pl);
            }
            c.addView(codes, new LinearLayout.LayoutParams(-1, 0, 1f));
        }
        if (sel) c.setBackground(ringed(c.getBackground(), sk().txt, c.round ? DAY_R : 8, c.round ? 2 : 3));
        // on the sheet themes today is the dashed hairline and nothing else: a solid ring on top of it marks the
        // same day twice, and a faded past day is not what the sheet draws either
        else if (isToday && c.round && !sk().m.flat) c.setBackground(ringed(c.getBackground(), sk().cyan, DAY_R, 2));
        a.pressFx(c);
        if (past && !sel && !sk().m.flat && face != Face.CONTRAST) c.setAlpha(0.62f);
        if (isToday) {
            final android.animation.ObjectAnimator px = android.animation.ObjectAnimator.ofFloat(c, "scaleX", 1f, 1.05f);
            final android.animation.ObjectAnimator py = android.animation.ObjectAnimator.ofFloat(c, "scaleY", 1f, 1.05f);
            for (android.animation.ObjectAnimator o : new android.animation.ObjectAnimator[]{px, py}) {
                // a breath, not a heartbeat: the cell grew and shrank forever, which cost a frame every 16 ms for as
                // long as the screen was open. Two passes, then it rests at its own size.
                o.setStartDelay(1400); o.setDuration(1300); o.setRepeatCount(1); o.setRepeatMode(android.animation.ValueAnimator.REVERSE);
                o.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
            }
            // the breath ends on its own, and the layer it borrowed goes with it: a cell kept on a hardware layer for
            // the life of the screen holds a texture for nothing (the beta4 work order, item 8)
            final android.animation.Animator.AnimatorListener done = new android.animation.AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(android.animation.Animator an) { c.setLayerType(View.LAYER_TYPE_NONE, null); }
            };
            px.addListener(done); py.addListener(done);
            c.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View x) {
                    android.os.PowerManager pm = (android.os.PowerManager) x.getContext().getSystemService(android.content.Context.POWER_SERVICE);
                    // no endless pulse when the phone is saving power, on AMOLED, or when he has turned motion down:
                    // the setting was ignored here and the pulse ran on a phone that asked for less movement
                    if ((pm != null && pm.isPowerSaveMode()) || MainActivity.AMOLED || !MotionFx.on(a)) return;
                    x.setLayerType(View.LAYER_TYPE_HARDWARE, null);
                    px.start(); py.start();
                }
                @Override public void onViewDetachedFromWindow(View x) { px.cancel(); py.cancel(); x.setLayerType(View.LAYER_TYPE_NONE, null); }
            });
        }
        StringBuilder desc = new StringBuilder(MainActivity.DAYS[wd] + " " + MainActivity.ar(d.get(Calendar.DAY_OF_MONTH)) + " " + MainActivity.MONTHS[d.get(Calendar.MONTH)]);
        // the clash is part of the one description the cell carries: it used to be set here and then written over by
        // the line below, so a day that clashed said nothing about it (the beta4 work order, item 8)
        for (DataLayer.Clash cl : dayClashes) desc.append(" \u00b7 ").append(a.ex.clashLine(cl));
        if (isToday) desc.append(Loc.s(R.string.s14));
        if (l.isEmpty()) desc.append(a.reqMode ? Loc.s(R.string.s15) : Loc.s(R.string.s16));
        for (int[] x : l) {
            desc.append(Loc.s(R.string.s17)).append(a.shiftLabel(x).replace(" ● ", " - "));
            if (!a.reqMode && x.length > 2 && ShiftStore.any(x[2])) desc.append(" (").append(MainActivity.stText(x[2])).append(")");
        }
        c.setContentDescription(desc.toString());
        final Calendar dd = (Calendar) d.clone();
        a.cellViews.put(k, c);
        if (pv != null && pvOut.contains(k)) c.setAlpha(0.45f);
        c.setOnClickListener(v -> {
            if (pv != null) {
                if (!pvOut.remove(k)) pvOut.add(k);
                if (pvRedraw != null) pvRedraw.run();
                return;
            }
            if (a.selMode) { if (!a.selected.remove(k)) a.selected.add(k); a.render(); }
            // item 5: an empty day takes the short path; a day that already holds a shift opens the full sheet
            else if (a.shiftsOn(k).isEmpty()) a.quickEntry(dd);
            else a.dayDialog(dd);
        });
        // the quiet dot: one small mark in the cell's own corner, the same amber the rest of the app warns with, and
        // the day itself untouched. The long explanation stays in the content description and in the sheet.
        View cellRoot = c;
        if (clash) {
            android.widget.FrameLayout wrap = new android.widget.FrameLayout(a);
            wrap.addView(c, new android.widget.FrameLayout.LayoutParams(-1, -1));
            View dot = new View(a);
            android.graphics.drawable.GradientDrawable dg = new android.graphics.drawable.GradientDrawable();
            dg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            dg.setColor(sk().amber);
            dot.setBackground(dg);
            android.widget.FrameLayout.LayoutParams dl = new android.widget.FrameLayout.LayoutParams(dp(5), dp(5),
                    Gravity.TOP | Gravity.START);
            // inside the cell, clear of the selection ring and of the cell's own rounded edge (his note, 24 Dec):
            // at five dp the dot sat on the border and the ring that marks the selected day painted over it
            // the margin is a start margin, not a left one: an absolute left margin is ignored by a cell that lays
            // out from the right, so the dot sat on the cell's edge with the selection ring running through it
            dl.setMarginStart(dp(9));
            dl.topMargin = dp(9);
            wrap.addView(dot, dl);
            wrap.bringChildToFront(dot);
            wrap.setContentDescription(c.getContentDescription());
            wrap.setOnClickListener(v -> c.performClick());
            wrap.setOnLongClickListener(v -> c.performLongClick());
            cellRoot = wrap;
        }
        c.setOnLongClickListener(v -> {
            if (pv != null) return false;
            if (a.selMode) return false;
            a.selMode = true; a.selected.clear(); a.selected.add(k);
            v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
            a.render();
            return true;
        });
        return cellRoot;
    }

    /**
     * Which month on the wheel a day lives in, in the app's own offsets: 0 is the month on screen, positive is a month
     * still ahead and negative one behind. The search used to walk backwards only, so a hit in a future month landed
     * on the wrong month and the day it named was not the day it opened.
     */
    static int periodOffsetOf(MainActivity a, Calendar day) {
        for (int off = 0; off <= MAX_SEARCH_MONTHS; off++) if (inPeriod(a, day, off)) return off;
        for (int off = -1; off >= -MAX_SEARCH_MONTHS; off--) if (inPeriod(a, day, off)) return off;
        return 0;
    }

    private static boolean inPeriod(MainActivity a, Calendar day, int off) {
        Calendar ps = PeriodCalc.start(a.today(), a.startDay(), off), pe = PeriodCalc.end(ps);
        return !day.before(ps) && !day.after(pe);
    }

    /** How far the search will step to find the month a result lives in, in either direction. */
    static final int MAX_SEARCH_MONTHS = 24;
}
