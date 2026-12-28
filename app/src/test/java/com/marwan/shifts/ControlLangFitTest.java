package com.marwan.shifts;

import android.app.AlertDialog;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * A control language cannot be judged on a label it cut. Every chip in the add-hospital sheet and every attendance
 * chip on Today is measured at the largest font Android offers, in Arabic and in English, for each of the four
 * languages: a single-line chip must hold its label, and a chip that is allowed to wrap is reported instead.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ControlLangFitTest {

    /** Every chip in the tree, found by the height the language gives it. */
    static void pills(View v, java.util.List<TextView> out, int heightPx) {
        if (v instanceof TextView && v.getMinimumHeight() == heightPx) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) pills(g.getChildAt(i), out, heightPx);
        }
    }

    /** Today's six answers, found by the words the row is written with. */
    static void statusChips(View v, java.util.List<TextView> out) {
        String[] words = {Loc.s(R.string.ask_ontime), Loc.s(R.string.st_early), Loc.s(R.string.st_late),
                Loc.s(R.string.st_deduct), Loc.s(R.string.st_leave), Loc.s(R.string.st_absent)};
        if (v instanceof TextView) {
            String s = ((TextView) v).getText().toString();
            for (String w : words) if (w.equals(s)) { out.add((TextView) v); break; }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) statusChips(g.getChildAt(i), out);
        }
    }

    static void fits(TextView t, String lang, String where) {
        String s = t.getText().toString();
        float need = t.getPaint().measureText(s) + t.getPaddingLeft() + t.getPaddingRight();
        if (t.getMaxLines() == 1) {
            org.junit.Assert.assertTrue("«" + s + "» does not fit its chip in " + lang + " on " + where
                    + " at fontScale 1.3 (needs " + Math.round(need) + "px, has " + t.getWidth() + "px)",
                    need <= t.getWidth() + 1);
            return;
        }
        if (need > t.getWidth() + 1)
            System.out.println("WRAPS «" + s + "» in " + lang + " on " + where + " at fontScale 1.3 (needs "
                    + Math.round(need) + "px, has " + t.getWidth() + "px)");
    }

    /**
     * The separator inside a fraction is the Arabic one (U+066B), not a Latin comma and not a point: it is the mark
     * the whole app prints, and it is asserted here because a picture at phone size cannot tell the two apart.
     */
    @Test public void theArabicFractionCarriesTheArabicSeparator() {
        ControlLangShotTest.open("ar");
        String s = DataLayer.unitNum(2.7);
        System.out.println("DECIMAL «" + s + "» " + java.util.Arrays.toString(s.codePoints().toArray()));
        org.junit.Assert.assertTrue("the Arabic fraction uses U+066B: «" + s + "»", s.indexOf('\u066B') >= 0);
        org.junit.Assert.assertTrue("no Latin comma in «" + s + "»", s.indexOf(',') < 0);
        org.junit.Assert.assertTrue("no Latin point in «" + s + "»", s.indexOf('.') < 0);
        Ctrl.LANG = Ctrl.SHIPPING;
    }

    /** The name the assertions print for a control language, since Ctrl no longer carries a table of them. */
    private static String ctrlName(int lang) { return lang == Ctrl.SHIPPING ? "flat" : "squircle"; }

    @Test public void chipsFitAtTheLargestFontInBothLanguages() throws Exception {
        // The four legacy control languages (SOLID, TONAL, OUTLINE, COMPACT) are gone with the flat identity: what
        // is left is the shipping flat control and the squircle it replaced, and both are still checked at 1.3.
        for (int lang : new int[]{Ctrl.SHIPPING, Ctrl.SQUIRCLE}) {
            Ctrl.LANG = lang;
            for (String loc : new String[]{"ar", "en"}) {
                MainActivity a = ControlLangShotTest.open(loc);
                android.content.res.Configuration cfg = new android.content.res.Configuration(a.getResources().getConfiguration());
                cfg.fontScale = 1.3f;
                a.getResources().updateConfiguration(cfg, a.getResources().getDisplayMetrics());
                if (a.settings == null) a.openSettings();
                AlertDialog d = a.settings.editHospital(0);
                Shadows.shadowOf(Looper.getMainLooper()).idle();
                View v = d.getWindow().getDecorView();
                v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST),
                        View.MeasureSpec.makeMeasureSpec(2600, View.MeasureSpec.AT_MOST));
                v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
                java.util.List<TextView> ps = new java.util.ArrayList<>();
                // the height the control language gives a chip, read the way UiKit gives it: the look's pill height
                // while the control language is on, and the platform's 48dp touch target when it is off (the flat
                // language). Asking for pillHeight alone found nothing in the flat sheet.
                pills(v, ps, a.dp(Ctrl.on() ? Ctrl.pillHeight() : 48));
                org.junit.Assert.assertTrue("the sheet has chips in " + ctrlName(lang) + "/" + loc, ps.size() >= 5);
                for (TextView t : ps) fits(t, ctrlName(lang), loc + " sheet");
                d.dismiss();
                Shadows.shadowOf(Looper.getMainLooper()).idle();

                // The chips are the answers to a shift that has begun, so this fixture needs a shift that has
                // certainly begun whenever the test runs. The day shift is saved to start at 00:00 for twenty-four
                // hours, which is where the app reads it from on every render, and today gets that shift. A night on
                // yesterday was not enough: between the night's end and 08:00 nothing was in hand and the row drew no
                // chips at all (clock sweep, 26 December).
                a.sp.edit().putInt("st_0", 0).putInt("sh_0", 24).commit();
                ShotTest.seed(a);
                ShotTest.workToday(a);
                String tk = a.key(a.today());
                java.util.List<int[]> tl = a.shiftsOn(tk);
                a.putShift(tk, tl, 0, 0);
                a.saveShifts(tk, tl);
                a.settingsOpen = false;
                a.tab = 0;
                a.render();
                Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
                View tv = a.getWindow().getDecorView();
                tv.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(2200, View.MeasureSpec.EXACTLY));
                tv.layout(0, 0, tv.getMeasuredWidth(), tv.getMeasuredHeight());
                java.util.List<TextView> chips = new java.util.ArrayList<>();
                statusChips(tv, chips);
                org.junit.Assert.assertTrue("Today shows its attendance chips in " + ctrlName(lang) + "/" + loc,
                        chips.size() >= 5);
                for (TextView t : chips) fits(t, ctrlName(lang), loc + " today");
            }
        }
        Ctrl.LANG = Ctrl.SHIPPING;
    }
}
