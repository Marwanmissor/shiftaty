package com.marwan.shifts;

import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * The first run, as four full screens: the hospital, the roster, the reckoning, and the settings, then Save.
 *
 * Every step fills the phone and writes through the code the rest of the app uses - createHospital, setUnit,
 * setTarget, the calendar's own day writer, and the same preference keys the settings switches write - so nothing
 * here can disagree with the screens afterwards. Nothing is a dialog and nothing is a sheet: he said that twice.
 */
class SetupScreen extends Screen {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    static final int STEPS = 4;   // the steps page he picked, hospital, roster (reckoning under it), alerts
    static final String K_RUNNING = "setupRunning", K_STEP = "setupStep", K_HID = "setupHid";
    /** The hospital the form was on before «ضيف مستشفى تاني» opened a fresh record: where cancelling returns him. */
    static final String K_PREV = "setupPrevHid";
    /**
     * The roster being built from inside the app, and 0 when this is the first run (his voice note, 24 December).
     *
     * The same hospital step serves both, because they ask the same question: name, colour, unit, target, and a
     * button that adds another. What differs is the header (there is no «خطوة ٢ من ٤» outside the first run), the
     * one button at the bottom, and where the roster is written: a new roster is made by its first Save, so backing
     * out of this page leaves no roster and no nameless hospital behind.
     */
    static final String K_NEW_ROSTER = "setupNewRoster";

    SetupScreen(MainActivity a) { super(a); }

    /** The hospital the step is about: the one he made in step one, or a fresh record for it. */
    int hid() {
        int want = a.sp.getInt(K_HID, -1);
        // a roster being built has no hospital until its own Save makes one: falling back to the roster that is
        // still open would open this page on another roster's first hospital and write over it
        if (rosterMode()) return want;
        List<Integer> hs = a.hospitals();
        if (want >= 0) return want;   // a record, or the free id a step is about to make its record on
        return hs.isEmpty() ? -1 : hs.get(0);
    }

    /** True while a roster is being built from inside the app rather than during the first run. */
    boolean rosterMode() { return a.sp.getInt(K_NEW_ROSTER, 0) > 0; }

    @Override void build(LinearLayout root) {
        if (rosterMode()) { buildRosterPage(root); return; }
        final int step = Math.max(0, Math.min(STEPS - 1, a.sp.getInt(K_STEP, 0)));
        // A full screen means one screen: the page takes the height of the glass and the body is what moves inside
        // it. The activity's own column lives in a scroll view, where a weighted child has no height to share, so
        // the page states its height instead of asking for the rest - without this the last step's button fell
        // below the fold.
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(header(step));
        // a returning man does not have to build his hospitals again: the same restore Settings offers is on the
        // first screen, above the steps page, before anything is typed
        if (step == 0) page.addView(restoreLink());
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(6), dp(18), dp(6));
        // the body takes the height of what is in it, not the rest of the glass: a weighted body left a band of
        // nothing between the last control and the button under it (his recording, 24 December)
        page.addView(body, new LinearLayout.LayoutParams(-1, -2));
        if (a.calendar != null) a.calendar.selBar = null;   // the calendar is reused: no bar from the last render
        if (step == 0) introStep(body);
        else if (step == 1) hospitalStep(body);
        else if (step == 2) rosterStep(body);
        else settingsStep(body);
        // the selection bar sits in the page's own column, directly above the footer: a floating bar over a page that
        // has a footer under it rode on the Back / Skip / Next row and covered the hint line (his screenshot, 27 Dec)
        if (a.calendar != null && a.calendar.selBar != null) page.addView(a.calendar.selBar);
        if (step > 0) page.addView(footer(step));   // the intro carries its own one button
        root.addView(page, new LinearLayout.LayoutParams(-1, -2));
    }

    /**
     * A new roster from inside the app: the first run's hospital step, with its own head and one button.
     *
     * Nothing is written until he saves: the roster is made by its first hospital, and the button at the bottom
     * takes him to the calendar of that roster to paint the shifts.
     */
    private void buildRosterPage(LinearLayout root) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(rosterHeader());
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(6), dp(18), dp(6));
        // the body takes its own height and the page wraps it, so the step scrolls inside the activity's one scroll
        // view instead of in a second one: a ScrollView nested in a ScrollView swallows or strangles the scroll, and
        // this page is drawn inside a.sv. The page was cut to one viewport before, so at 1.3x or on a small screen the
        // target field and the «add another» button were clipped with nothing to scroll them into view.
        page.addView(body, new LinearLayout.LayoutParams(-1, -2));
        hospitalStep(body);
        page.addView(rosterFooter());
        root.addView(page, new LinearLayout.LayoutParams(-1, -2));
    }

    /** «روستر جديد» and the way out of it: no step counter, because this is not a first run. */
    private LinearLayout rosterHeader() {
        LinearLayout h = new LinearLayout(a);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(dp(18), dp(10), dp(18), dp(2));
        TextView title = a.tv(Loc.s(R.string.roster_new), UiKit.T_TITLE, sk().txt, true);
        h.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView cancel = a.tv(Loc.s(R.string.copy_prev_cancel), UiKit.T_SMALL, sk().muted, true);
        cancel.setPadding(dp(10), dp(8), dp(10), dp(8));
        cancel.setOnClickListener(v -> cancelRoster());
        a.pressFx(cancel);
        h.addView(cancel);
        return h;
    }

    /** The one button: it saves what is on the page and lands him on the calendar of the roster it made. */
    private LinearLayout rosterFooter() {
        LinearLayout f = new LinearLayout(a);
        f.setPadding(dp(18), dp(8), dp(18), dp(14));
        // the ink the fill needs, the pairing every other filled button in the app uses: the theme's on-accent grey
        // on a solid fill is the same defect this page's «التالي» carried until it took btnInk
        int goFill = UiKit.solid(sk().cyan);
        TextView go = a.tv(Loc.s(R.string.roster_start_shifts), UiKit.T_BODY, a.btnInk(goFill), true);
        go.setGravity(Gravity.CENTER);
        go.setBackground(a.btn(goFill));
        go.setPadding(dp(10), dp(14), dp(10), dp(14));
        go.setOnClickListener(v -> finishRoster());
        a.pressFx(go);
        f.addView(go, new LinearLayout.LayoutParams(-1, -2));
        return f;
    }

    /**
     * The roster's first Save is what makes the roster, then he is on its calendar.
     *
     * The step is the calendar, not اليوم: he came here to put shifts in, and the month is the screen that takes
     * them. The number is the calendar tab's own, read from the activity rather than written here.
     */
    void finishRoster() {
        final int r = a.sp.getInt(K_NEW_ROSTER, 0);
        if (!saveHospital()) return;
        a.sp.edit().putBoolean(K_RUNNING, false).putInt(K_STEP, 0).remove(K_HID).remove(K_NEW_ROSTER).apply();
        if (r > 0) a.switchRoster(r);
        a.hidsC = null;
        a.tab = MainActivity.TAB_CAL;
        a.animNext = true;
        a.render();
    }

    /** Out of the page without saving: no roster was made, so there is nothing to undo and nothing left behind. */
    void cancelRoster() {
        a.sp.edit().putBoolean(K_RUNNING, false).putInt(K_STEP, 0).remove(K_HID).remove(K_NEW_ROSTER).apply();
        a.hidsC = null;
        a.animNext = true;
        a.render();
    }

    /** «خطوة ٢ من ٤» with four marks, so he knows how much is left without counting screens. */
    LinearLayout header(int step) {
        LinearLayout h = new LinearLayout(a);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setPadding(dp(18), dp(10), dp(18), dp(2));
        TextView count = a.tv(Loc.f(R.string.setup_step_of, MainActivity.ar(step + 1), MainActivity.ar(STEPS)),
                UiKit.T_MICRO, sk().cyan, true);
        h.addView(count);
        LinearLayout marks = new LinearLayout(a);
        marks.setOrientation(LinearLayout.HORIZONTAL);
        marks.setPadding(0, dp(8), 0, dp(4));
        for (int i = 0; i < STEPS; i++) {
            View mark = new View(a);
            // a three-dp mark: the corner comes from the capped shape, so nothing here hands in half a height
            mark.setBackground(new Glass.Soft(i <= step ? UiKit.solid(sk().cyan) : sk().line, 0, 0));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(3), 1);
            lp.setMarginEnd(dp(4));
            marks.addView(mark, lp);
        }
        h.addView(marks);
        return h;
    }

    /** «استرجع نسخة احتياطية», a quiet link on the first screen. */
    TextView restoreLink() {
        TextView restore = a.tv(Loc.s(R.string.setup_restore), UiKit.T_SMALL, sk().cyan, true);
        restore.setGravity(Gravity.CENTER);
        restore.setPadding(dp(10), dp(6), dp(10), dp(2));
        restore.setOnClickListener(v -> a.pickBackup());
        a.pressFx(restore);
        return restore;
    }

    LinearLayout footer(final int step) {
        LinearLayout f = new LinearLayout(a);
        f.setGravity(Gravity.CENTER_VERTICAL);
        f.setPadding(dp(18), dp(8), dp(18), dp(14));
        if (step > 0) {
            TextView back = a.tv(Loc.s(R.string.setup_back), UiKit.T_BODY, sk().muted, true);
            back.setGravity(Gravity.CENTER);
            back.setPadding(dp(10), dp(14), dp(10), dp(14));
            back.setOnClickListener(v -> back(step));
            a.pressFx(back);
            f.addView(back);
        }
        // the ink is the one that fill needs, the pairing every other filled button in the app uses: on the dark
        // directions solid(cyan) is a deep green, and the theme's on-accent grey on it read as a disabled button
        // (his screen recording, 24 December)
        int nextFill = UiKit.solid(sk().cyan);
        TextView next = a.tv(Loc.s(step == STEPS - 1 ? R.string.setup_save : R.string.setup_next),
                UiKit.T_BODY, a.btnInk(nextFill), true);
        next.setGravity(Gravity.CENTER);
        next.setBackground(a.btn(nextFill));
        next.setPadding(dp(10), dp(14), dp(10), dp(14));
        // the skip is gone: a quiet way past the roster beside the button let an empty roster through as if he had
        // chosen it. «التالي» with no day added now asks him first (his words, 27 December)
        next.setOnClickListener(v -> {
            if (step == STEPS - 1) { finish(); return; }
            if (step == 1 && !saveHospital()) return;
            if (step == 2 && daysSet()[0] == 0) { askEmptyRoster(step); return; }
            go(step + 1);
        });
        a.pressFx(next);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMarginStart(dp(8));
        f.addView(next, lp);
        return f;
    }

    /**
     * An empty roster does not pass quietly. «التالي» on the roster step with no day added asks him first: continue
     * takes him on, and going back leaves him on the roster step with nothing completed, so he can add his shifts.
     * The skip that used to sit beside the button is gone - it made the same choice for him without asking.
     */
    void askEmptyRoster(final int step) {
        final LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.setup_empty_title), UiKit.T_BODY, sk().txt, true));
        TextView body = a.tv(Loc.s(R.string.setup_empty_body), UiKit.T_SMALL, sk().muted, false);
        body.setPadding(0, dp(6), 0, dp(14));
        box.addView(body);
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        final android.app.AlertDialog[] self = new android.app.AlertDialog[1];
        TextView back = a.tv(Loc.s(R.string.setup_empty_back), UiKit.T_BODY, sk().cyan, true);
        back.setGravity(Gravity.CENTER);
        back.setPadding(dp(10), dp(14), dp(10), dp(14));
        // back closes the question and stops there: the roster step stays as he left it, with nothing saved and
        // nothing completed, which is what lets him add the days he came for
        back.setOnClickListener(v -> self[0].dismiss());
        a.pressFx(back);
        row.addView(back, new LinearLayout.LayoutParams(0, -2, 1));
        int fill = UiKit.solid(sk().cyan);
        TextView cont = a.tv(Loc.s(R.string.setup_empty_continue), UiKit.T_BODY, a.btnInk(fill), true);
        cont.setGravity(Gravity.CENTER);
        cont.setBackground(a.btn(fill));
        cont.setPadding(dp(10), dp(14), dp(10), dp(14));
        cont.setOnClickListener(v -> { self[0].dismiss(); go(step + 1); });
        a.pressFx(cont);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMarginStart(dp(8));
        row.addView(cont, lp);
        box.addView(row);
        android.app.AlertDialog dlg = a.styled(box);
        self[0] = dlg;
        dlg.show();
    }

    /**
     * The one way out of a step. A hospital form whose record was never saved asks first, because leaving it throws
     * away a hospital he opened by mistake; every other step just steps back, so a back press is never a question
     * about work he has already saved.
     */
    void back(final int step) {
        if (step == 1 && unsavedHospital()) { askCancelForm(); return; }
        go(step - 1);
    }

    /**
     * True while the hospital form is open on a record that was never saved: the free id a step is opened on before
     * its own Save makes the record. The first hospital of a first run answers false, because it has no id yet.
     */
    boolean unsavedHospital() {
        int h = hid();
        return h >= 0 && !a.allHids().contains(h);
    }

    /**
     * «متأكد عايز تلغي؟», his words: cancelling a form he never saved returns him to the hospital he came from, and
     * staying leaves him in the form he was filling with what he typed still in it.
     */
    void askCancelForm() {
        final LinearLayout box = a.dialogBox();
        box.addView(a.tv(Loc.s(R.string.setup_cancel_title), UiKit.T_BODY, sk().txt, true));
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(14), 0, 0);
        final android.app.AlertDialog[] self = new android.app.AlertDialog[1];
        TextView stay = a.tv(Loc.s(R.string.setup_cancel_no), UiKit.T_BODY, sk().cyan, true);
        stay.setGravity(Gravity.CENTER);
        stay.setPadding(dp(10), dp(14), dp(10), dp(14));
        stay.setOnClickListener(v -> self[0].dismiss());
        a.pressFx(stay);
        row.addView(stay, new LinearLayout.LayoutParams(0, -2, 1));
        int fill = UiKit.solid(sk().cyan);
        TextView cancel = a.tv(Loc.s(R.string.setup_cancel_yes), UiKit.T_BODY, a.btnInk(fill), true);
        cancel.setGravity(Gravity.CENTER);
        cancel.setBackground(a.btn(fill));
        cancel.setPadding(dp(10), dp(14), dp(10), dp(14));
        cancel.setOnClickListener(v -> {
            self[0].dismiss();
            int prev = a.sp.getInt(K_PREV, -1);
            SharedPreferences.Editor e = a.sp.edit().putInt(K_STEP, 1).remove(K_PREV);
            if (prev >= 0 && a.allHids().contains(prev)) e.putInt(K_HID, prev); else e.remove(K_HID);
            e.apply();
            a.hidsC = null;
            a.animNext = false;
            a.render();
        });
        a.pressFx(cancel);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMarginStart(dp(8));
        row.addView(cancel, lp);
        box.addView(row);
        android.app.AlertDialog dlg = a.styled(box);
        self[0] = dlg;
        dlg.show();
    }

    void go(int step) {
        a.sp.edit().putInt(K_STEP, step).putBoolean(K_RUNNING, true).apply();
        a.animNext = true;
        a.render();
    }

    /** The last screen saves and hands him the app: hospital in, roster in, target counted, nothing left to do. */
    void finish() {
        a.sp.edit().putBoolean(K_RUNNING, false).putInt(K_STEP, 0).remove(K_HID).apply();
        a.hidsC = null;
        a.tab = 0;
        a.animNext = true;
        a.render();
    }

    /**
     * Screen one: the steps page he approved, kept as it is, with its one button now opening the next screen instead
     * of the add-hospital sheet.
     */
    void introStep(LinearLayout body) {
        if (a.stepsPage == null) a.stepsPage = new StepsScreen(a);
        a.stepsPage.onStart = () -> go(1);
        LinearLayout inner = new LinearLayout(a);
        inner.setOrientation(LinearLayout.VERTICAL);
        a.stepsPage.build(inner);
        body.addView(inner, new LinearLayout.LayoutParams(-1, 0, 1));

    }

    // ---------- 2. the hospital ----------
    void hospitalStep(LinearLayout body) {
        final int hid = hid();
        body.addView(a.tv(Loc.s(R.string.setup_hosp_title), UiKit.T_DISPLAY, sk().txt, true));
        TextView sub = a.tv(Loc.s(R.string.setup_hosp_sub), UiKit.T_BODY, sk().muted, false);
        sub.setPadding(0, dp(6), 0, dp(12));
        Loc.direction(sub);
        body.addView(sub);

        // what he is typing stays in the fields: a rebuild of this screen used to fill them from the saved record
        // alone, so a rebuild in the middle of a word emptied the form and put the last saved text back (his
        // recording of build 83). The same hospital's fields are the source, while the step is still on it.
        final boolean keep = pendingHid == hid && pendingAr != null;
        final EditText ar = a.field(keep ? pendingAr.getText().toString()
                : (hid >= 0 ? a.sp.getString("h" + hid, "") : ""), false);
        ar.setHint(Loc.s(R.string.sb_ar_hint));
        body.addView(a.label(Loc.s(R.string.setup_name_ar)));
        body.addView(ar, a.gap());
        final EditText en = a.field(keep && pendingEn != null ? pendingEn.getText().toString()
                : (hid >= 0 ? a.sp.getString("he" + hid, "") : ""), false);
        en.setHint(Loc.s(R.string.sb_en_hint));
        body.addView(a.label(Loc.s(R.string.setup_name_en)));
        body.addView(en, a.gap());

        body.addView(a.label(Loc.s(R.string.start_colour)));
        // the dot he tapped is part of what he typed: it lived only in this view's array, so a rebuild put the
        // record's stored colour back and his purple was silently gone - the same rebuild that emptied the name
        // field, and the reason both hospitals came out the same blue (video 3, item 1)
        // a colour another hospital of this roster already wears is shown locked, not refused after the tap: the
        // swatch recedes and the line under the row says whose it is (his voice note, 24 December). Inside another
        // roster the same colour is free again.
        final int rosterForColour = hid >= 0 ? a.rosterOf(hid) : a.activeRoster();
        // a record that has never picked a colour starts on the first one nobody in this roster wears: defaulting to
        // the palette's first gave a second hospital the colour the first one already had
        final int[] colour = {keep && pendingColour != null ? pendingColour[0]
                : (hid >= 0 ? a.sp.getInt("hc" + hid, a.firstFreeColour(rosterForColour, hid))
                            : a.firstFreeColour(rosterForColour, hid))};
        final View[] dots = new View[MainActivity.PALETTE.length];
        LinearLayout cr = new LinearLayout(a);
        cr.setPadding(0, dp(6), 0, dp(10));
        StringBuilder locked = new StringBuilder();
        for (int i = 0; i < MainActivity.PALETTE.length; i++) {
            final int c = MainActivity.PALETTE[i];
            final int index = i;
            final int owner = a.colourOwner(c, rosterForColour, hid);
            View dot = new View(a);
            dot.setBackground(dotDrawable(c, colour[0] == c));
            dot.setContentDescription(owner >= 0
                    ? Loc.f(R.string.colour_taken_by, a.hospName(owner))
                    : Loc.s(R.string.start_colour));
            if (owner >= 0) {
                dot.setAlpha(0.32f);
                if (locked.length() > 0) locked.append(Loc.listSep());
                locked.append(a.hospName(owner));
            } else {
                dot.setOnClickListener(v -> {
                    colour[0] = c;
                    for (int q = 0; q < dots.length; q++)
                        dots[q].setBackground(dotDrawable(MainActivity.PALETTE[q], q == index));
                });
            }
            dots[i] = dot;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(26), dp(26), 1);
            lp.setMarginEnd(dp(6));
            cr.addView(dot, lp);
        }
        body.addView(cr);
        if (locked.length() > 0) {
            TextView lk = a.tv(Loc.f(R.string.colour_locked_line, locked.toString()), UiKit.T_MICRO, sk().muted, false);
            lk.setPadding(0, 0, 0, dp(8));
            Loc.direction(lk);
            body.addView(lk);
        }

        body.addView(a.label(Loc.s(R.string.start_unit)));
        // the field is the divisor that turns hours into a shift count, and nothing on the screen said so: «الشيفت
        // عندك كام ساعة» read as the length of his own shift, which is a different question with the same numbers
        TextView unitHint = a.tv(Loc.s(R.string.start_unit_hint), UiKit.T_MICRO, sk().muted, false);
        unitHint.setPadding(0, 0, 0, dp(4));
        Loc.direction(unitHint);
        body.addView(unitHint);
        final int[] unit = {keep && pendingUnit != null ? pendingUnit[0] : (hid >= 0 ? a.unitOf(hid) : 12)};
        final TextView[] up = new TextView[DataLayer.UNITS.length];
        LinearLayout ur = new LinearLayout(a);
        ur.setPadding(0, dp(4), 0, dp(8));
        for (int i = 0; i < up.length; i++) {
            final int u = DataLayer.UNITS[i];
            // the number and the word are separate runs: with the «س» stuck to the digits the whole label was shaped
            // as one Arabic run and «١٢» came out «٢١». The accent is the app's own, the same one the button carries
            // one accent on the page: the pills take the same colour as the button under them, so the selected
            // unit is not a second accent beside it (his note on the frames, 24 December)
            up[i] = a.pill(MainActivity.ar(u) + " " + Loc.s(R.string.target_unit_h), sk().cyan, unit[0] == u);
            up[i].setOnClickListener(v -> {
                unit[0] = u;
                for (int q = 0; q < up.length; q++) a.setPillOn(up[q], sk().cyan, DataLayer.UNITS[q] == u);
            });
            ur.addView(up[i], a.weight());
        }
        body.addView(ur);

        body.addView(a.label(Loc.s(R.string.start_target)));
        TargetCount t0 = hid >= 0 ? a.target(hid) : TargetCount.NONE;
        // the target can be a half shift (8.5), and TargetCount.parse below reads one: this box has to offer the
        // decimal key, as the same box does in Settings and in the day sheet. It was the one place that refused it,
        // and it is the place a new man meets first
        final EditText tgt = a.fieldFrac(keep && pendingTgt != null ? pendingTgt.getText().toString()
                : (t0.isSet() ? DataLayer.numLoc(t0.value()) : ""));
        tgt.setHint(Loc.s(R.string.setup_target_hint));
        tgt.setHintTextColor(sk().muted);
        body.addView(tgt, a.gap());

        // a pill, the same shape as the calendar's copy control: one control shape across the app
        TextView add = a.tv(Loc.s(R.string.setup_add_hosp), UiKit.T_SMALL, sk().cyan, true);
        add.setGravity(Gravity.CENTER);
        int aph = dp(18), apv = dp(9);
        add.setPadding(aph, apv, aph, apv);
        add.setBackground(a.softBox(android.graphics.Color.TRANSPARENT, UiKit.al(0x88, sk().cyan)));
        add.setOnClickListener(v -> addHospital());
        a.pressFx(add);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
        alp.gravity = Gravity.CENTER_HORIZONTAL;
        alp.topMargin = dp(10);
        body.addView(add, alp);

        pendingAr = ar; pendingEn = en; pendingTgt = tgt; pendingColour = colour; pendingUnit = unit;
        pendingHid = hid;
    }

    /**
     * «ضيف مستشفى تاني»: what is on the screen is saved first, then a fresh record opens in its place, so the second
     * hospital is written by the same setters as the first and the step never loses a name he typed.
     */
    void addHospital() {
        if (!saveHospital()) return;
        // the next hospital is not written here: a nameless record was left in the roster whenever he backed out of
        // this step, and Setup has no way to delete it. Its own Save makes it, the way the editor's add button does.
        int nid = SettingsScreen.canAddHospital(a);
        // the cap speaks for itself: the step stays where it is rather than moving on to a record that cannot be made
        if (nid < 0) {
            android.widget.Toast.makeText(a, Loc.s(nid == -1 ? R.string.sb_hosp_max : R.string.sb_hosp_records),
                    android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        a.sp.edit().putInt(K_PREV, hid()).putInt(K_HID, nid).putInt(K_STEP, 1).apply();
        a.hidsC = null;
        a.animNext = true;
        a.render();
    }

    // what step one is holding while the footer's Next is tapped
    EditText pendingAr, pendingEn, pendingTgt;   // the sheet's fields, read by the sweep test
    private int pendingHid = Integer.MIN_VALUE;  // which hospital those fields belong to, so a rebuild keeps them
    int[] pendingColour, pendingUnit;   // the dot and the unit pill, read by the same tests

    /** Writes the hospital through the app's own setters. False when the screen has to stay and say why. */
    boolean saveHospital() {
        String name = pendingAr.getText().toString().trim();
        if (name.length() == 0) { a.refuse(pendingAr, Loc.s(R.string.name_needed)); return false; }
        TargetCount typed = TargetCount.parse(pendingTgt.getText().toString());
        if (typed == null) { a.refuse(pendingTgt, Loc.s(R.string.target_bad)); return false; }
        // a name already used in this roster is refused here too, not only in the hospital editor: the first run is a
        // way in like any other, and two hospitals with one name in one roster cannot be told apart (the fifth
        // review, item 4)
        if (a.nameTakenInRoster(hid(), name)) { a.refuse(pendingAr, Loc.s(R.string.name_taken)); return false; }
        int hid = hid();
        if (hid < 0) {
            hid = a.createHospital();
            if (hid < 0) return false;      // at the cap: nothing is written against a record that does not exist
        } else if (!a.allHids().contains(hid)) {
            // the free id a step was opened on: its own Save is what makes the record, so backing out of this step
            // leaves no nameless hospital behind
            a.persistHospital(hid);
        }
        a.sp.edit().putString("h" + hid, name)
                .putString("he" + hid, pendingEn.getText().toString().trim())
                .putInt("hc" + hid, pendingColour[0]).apply();
        a.setUnit(hid, pendingUnit[0]);
        a.setTarget(hid, typed);
        // the roster being built takes the hospital on its own Save: before this the hospital would sit in whichever
        // roster was open, and the new roster would have nothing in it
        int building = a.sp.getInt(K_NEW_ROSTER, 0);
        if (building > 0) {
            SharedPreferences.Editor e = a.sp.edit();
            DataLayer.setRosters(e, hid, Arrays.asList(building));
            e.putInt("roster", building);
            e.apply();
            a.switchRoster(building);
        }
        a.hidsC = null;
        return true;
    }

    android.graphics.drawable.GradientDrawable dotDrawable(int colour, boolean chosen) {
        // a rounded tile with the ring inside it, the same corner as every other control
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setCornerRadius(dp(6));
        d.setColor(colour);
        // the dot carries the hospital's colour and nothing else; the ring is the selection, so it takes the accent
        if (chosen) d.setStroke(dp(2), sk().acc);
        return d;
    }

    // ---------- 2. the roster ----------
    void rosterStep(LinearLayout body) {
        body.addView(a.tv(Loc.s(R.string.setup_roster_title), UiKit.T_DISPLAY, sk().txt, true));
        TextView sub = a.tv(Loc.s(R.string.setup_roster_sub), UiKit.T_BODY, sk().muted, false);
        sub.setPadding(0, dp(6), 0, dp(8));
        Loc.direction(sub);
        body.addView(sub);
        // the calendar he paints in, the same screen: tapping a day there sets his shifts, so the roster he builds
        // here is the roster the app will count
        LinearLayout cal = new LinearLayout(a);
        cal.setOrientation(LinearLayout.VERTICAL);
        if (a.calendar == null) a.calendar = new CalendarScreen(a);
        // the same calendar, without the copy-last-month line: on the first run there is no last month to copy, and
        // that line lives on the calendar screen inside the app, where it was agreed to belong
        boolean wasSetup = a.inSetup;
        a.inSetup = true;
        try { a.calendar.build(cal); } finally { a.inSetup = wasSetup; }

        android.widget.ScrollView sc = new android.widget.ScrollView(a);
        sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
        // the reckoning goes after the month inside the same scroll, never pinned over it: a bar across the grid
        // hides the end of the month, which is the part he paints last
        int hid = hid();
        if (hid >= 0) {
            int[] days = daysSet();
            // nothing below the grid while the month is empty: he does not want to be told the roster is empty. Once
            // he paints a day the count appears on its own, and there is no third state. The comparison with the
            // target and the pace line stay on the calendar screen inside the app; on this step they would be two
            // more sentences over a grid he is still filling.
            int off = Math.max(0, days[1] - days[0]);
            String mix = DataLayer.monthMixLine(days[0], off);
            if (mix != null) {
                TextView set = a.tv(mix, UiKit.T_MICRO, sk().muted, false);
                set.setPadding(dp(4), dp(10), dp(4), dp(4));
                Loc.direction(set);
                cal.addView(set);
            }
            monthNote = a.tv(Loc.s(R.string.setup_month_needed), UiKit.T_SMALL, sk().amberTxt, true);
            monthNote.setPadding(dp(4), dp(4), dp(4), dp(4));
            monthNote.setVisibility(View.GONE);
            Loc.direction(monthNote);
            cal.addView(monthNote);
        }
        sc.addView(cal);
        body.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    /** The month note, so the refusal lands where the month is, not as a toast that comes and goes. */
    private TextView monthNote;

    /** The warning on the month step: there is nothing in the month yet, and the app would open on an empty one. */
    void showMonthNote() {
        if (monthNote == null) return;
        monthNote.setText(Loc.s(R.string.setup_month_needed));
        monthNote.setVisibility(View.VISIBLE);
    }

    /** {days with a shift in this period, days in the period}: what he has painted out of what the month holds. */
    int[] daysSet() {
        // a day cursor, not a raw clone: a midnight that falls on the clock change skipped or repeated a day
        // both ends are day cursors: the start walked from noon but the end was still midnight, so the last day of
        // the month sat after it and went uncounted - a 31-day month read as 29 work-and-off days on the line
        Calendar c = DataLayer.dayCursor(a.periodStart()), end = DataLayer.dayCursor(a.periodEnd());
        int set = 0, total = 0;
        while (!c.after(end)) {
            if (!a.shiftsOn(MainActivity.key(c)).isEmpty()) set++;
            total++;
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return new int[]{set, total};
    }

    /**
     * «لو كملت كده هتوصل ١٥ من ١٧»: what the month holds so far against the target. Nothing is claimed before a
     * few days are in, and nothing is said when no target is set.
     */
    String paceLine(Attendance at, int[] days) {
        TargetCount t = at.target;
        if (t == null || !t.isSet() || days[0] < 3 || days[1] <= days[0]) return null;
        // what the month already holds, and nothing extrapolated: carrying the painted days' average over the
        // remaining ones assumed every remaining day is a work day, which he never said, and capping it at the
        // target made it print the target for any healthy month, which contradicts a target being a minimum
        // (Claude's finding 7). Every number here is one the app already counts.
        // the same rule as every other roster against a target: the figure printed is the effective roster
        double projected = at.effectiveRoster();
        return Loc.f(R.string.setup_predict, DataLayer.numLoc(Math.round(projected)), DataLayer.numLoc(Math.round(t.value())));
    }

    // ---------- 3. the alerts ----------
    void settingsStep(LinearLayout body) {
        body.addView(a.tv(Loc.s(R.string.setup_settings_title), UiKit.T_DISPLAY, sk().txt, true));
        TextView sub = a.tv(Loc.s(R.string.setup_settings_sub), UiKit.T_BODY, sk().muted, false);
        sub.setPadding(0, dp(6), 0, dp(12));
        Loc.direction(sub);
        body.addView(sub);
        android.widget.ScrollView sc = new android.widget.ScrollView(a);
        sc.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        // the same keys the settings switches write, so a switch flipped here is the switch in Settings
        list.addView(toggle(R.string.setup_prayers, "prayOn"));
        list.addView(toggle(R.string.setup_shift_alerts, "remind"));
        // one alert, not two: the lead itself is picked in Settings, and this switch is that same setting's on and off
        final boolean[] leadOn = {a.leadMin() > 0};
        list.addView(a.switchRow(Loc.s(R.string.setup_before_shift), leadOn, () -> {
            // switching it on gives him the twelve hours he chose, not the hour the old switch left behind, and
            // switching it off keeps the list he had instead of wiping it: the next on restores it (item 10)
            if (leadOn[0]) {
                String kept = a.sp.getString(LEAD_KEPT, "");
                int[] back = leadsFromCsv(kept);
                a.setLeadList(back.length > 0 ? back : new int[]{720});
            } else {
                a.sp.edit().putString(LEAD_KEPT, csvOf(a.leadList())).apply();
                a.setLeadList(new int[0]);
            }
            a.rescheduleReminders();
        }));
        // the lead itself, under the switch it belongs to and above the question: the same picker the settings row
        // opens, reading and writing the same stored list, so there is one value and two places to set it
        int[] leadNow = a.leadList();
        LinearLayout leadRow = new LinearLayout(a);
        leadRow.setGravity(Gravity.CENTER_VERTICAL);
        leadRow.setMinimumHeight(dp(46));
        leadRow.addView(a.tv(Loc.s(R.string.setup_lead_when), 14, sk().txt, false), new LinearLayout.LayoutParams(0, -2, 1));
        TextView leadVal = a.tv(SettingsScreen.leadsWord(leadNow), 13, sk().muted, true);
        leadVal.setPaddingRelative(dp(10), 0, 0, 0);
        leadRow.addView(leadVal);
        TextView leadChev = a.tv(Loc.en ? "\u203a" : "\u2039", 20, sk().muted, false);
        Loc.ltrRun(leadChev);   // an arrow is drawn in its own direction, not the paragraph's
        leadChev.setPaddingRelative(dp(6), 0, 0, 0);
        leadRow.addView(leadChev);
        leadRow.setOnClickListener(v -> a.leadPicker());
        a.pressFx(leadRow);
        list.addView(leadRow);
        // the question at the shift's start is a notification, so it has its own switch next to the others
        list.addView(toggle(R.string.ask_title, "askShift"));
        // the same notification the reminder posts, so he can hear it and see it before he trusts it with a shift
        TextView tryIt = a.tv(Loc.s(R.string.setup_test_alert), UiKit.T_SMALL, sk().cyan, true);
        tryIt.setGravity(Gravity.CENTER);
        tryIt.setPadding(dp(10), dp(16), dp(10), dp(10));
        tryIt.setOnClickListener(v -> {
            boolean shown = Reminder.notifyMsg(a, "shift", Loc.s(R.string.setup_shift_alerts), 990,
                    Loc.s(R.string.setup_test_title), Loc.s(R.string.setup_test_body), false);
            android.widget.Toast.makeText(a, Loc.s(shown ? R.string.setup_alert_sent : R.string.setup_alert_refused),
                    android.widget.Toast.LENGTH_SHORT).show();
        });
        a.pressFx(tryIt);
        list.addView(tryIt);
        sc.addView(list);
        body.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    LinearLayout toggle(int labelRes, final String key) {
        final boolean[] on = {a.sp.getBoolean(key, key.equals("prayOn") || key.equals("askShift"))};
        LinearLayout row = a.switchRow(Loc.s(labelRes), on, () -> {
            a.sp.edit().putBoolean(key, on[0]).apply();
            // every switch here books its own alarms: the prayer alerts and the shift question were written but
            // never rescheduled, so a switch flipped on the setup page did nothing until the next launch (item 10)
            a.rescheduleReminders();
        });
        return row;
    }

    /** The list the before-shift switch keeps while it is off, so turning it back on gives him his own alerts. */
    static final String LEAD_KEPT = "leadKept";

    static int[] leadsFromCsv(String csv) {
        if (csv == null || csv.trim().length() == 0) return new int[0];
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (String t : csv.split(",")) {
            try { int v = Integer.parseInt(t.trim()); if (v > 0) out.add(v); } catch (Exception ignored) { }
        }
        int[] r = new int[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }

    static String csvOf(int[] leads) {
        StringBuilder b = new StringBuilder();
        for (int l : leads) { if (b.length() > 0) b.append(','); b.append(l); }
        return b.toString();
    }
}
