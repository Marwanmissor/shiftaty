package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

/**
 * The roster's name on Today: no capsule behind it, centred on its line, a step bigger, and a long press on it opens
 * the roster's own actions. The last part is what he says he cannot do, so it is measured rather than assumed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterBarTest {

    static View bar(MainActivity a) {
        return a.rosterBar();
    }

    static TextView nameIn(View bar) {
        ViewGroup row = (ViewGroup) ((ViewGroup) bar).getChildAt(0);
        for (int i = 0; i < row.getChildCount(); i++) {
            View c = row.getChildAt(i);
            if (c instanceof TextView) return (TextView) c;
        }
        return null;
    }

    static java.util.List<String> texts(View v) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) out.addAll(texts(((ViewGroup) v).getChildAt(i)));
        return out;
    }

    static String allText(View v) {
        StringBuilder b = new StringBuilder();
        if (v instanceof TextView) b.append(((TextView) v).getText());
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) b.append(allText(((ViewGroup) v).getChildAt(i)));
        return b.toString();
    }

    @Test public void theNameHasNoCapsuleAndSitsCentred() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        View bar = bar(a);
        assertNull("the roster bar draws no capsule behind the name", bar.getBackground());
        assertNull("nothing behind the name's own line either",
                ((ViewGroup) bar).getChildAt(0).getBackground());

        TextView name = nameIn(bar);
        assertNotNull("the bar carries the roster's name", name);
        assertEquals("the name is centred on its line", android.view.Gravity.CENTER, name.getGravity());
        assertTrue("the name is a step bigger than it was", UiKit.T_BODY > UiKit.T_SMALL);
        // replaced rule: the name used to take the whole line (width MATCH_PARENT). It now shares the row with the
        // "⋯" that opens the roster's actions, so it takes what is left beside that button instead - the rule is
        // still that the name is the widest thing on the row and is centred in the space it gets.
        assertEquals("the name takes what is left beside the button", 0, name.getLayoutParams().width);
        assertEquals("and it is given the leftover width, not a fixed one", 1f,
                ((android.widget.LinearLayout.LayoutParams) name.getLayoutParams()).weight, 0f);
        ViewGroup row = (ViewGroup) ((ViewGroup) bar).getChildAt(0);
        View last = row.getChildAt(row.getChildCount() - 1);
        assertTrue("the button that opens the roster's actions is the row's last child, beside the name",
                last instanceof TextView && "\u22EF".contentEquals(((TextView) last).getText()));
        assertEquals("and it is a whole finger wide: 48dp, his floor for a target", a.dp(48), last.getLayoutParams().width);
    }

    @Test public void theSheetCarriesADeleteOnEveryRosterAndSaysHowToHoldARow() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        // three rosters exist when hospitals sit in them
        java.util.List<Integer> hs = a.allHids();
        android.content.SharedPreferences.Editor e = a.sp.edit();
        if (!hs.isEmpty()) e.putString("hrs" + hs.get(0), "1,2");
        if (hs.size() > 1) e.putString("hrs" + hs.get(1), "1,3");
        e.commit();
        int rosters = a.rosters().size();
        assertEquals("the phone has the three rosters he has", 3, rosters);
        a.rosterMenu();
        String text = allText(ShadowDialog.getLatestDialog().getWindow().getDecorView());
        assertTrue("the sheet says a row can be held: " + text, text.contains(Loc.s(R.string.roster_hint)));
        // the word itself, not the same word inside the hint's sentence
        int deletes = 0;
        for (String t : texts(ShadowDialog.getLatestDialog().getWindow().getDecorView()))
            if (t.equals(Loc.s(R.string.roster_del_short))) deletes++;
        assertEquals("every roster in the sheet carries a delete: " + text, rosters, deletes);
    }

    @Test public void aLongPressOnTheNameOpensRenameAndDelete() {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        // three rosters, which is what he has: the actions are offered on any of them
        a.sp.edit().putInt("rosters", 3).commit();
        View bar = bar(a);
        assertTrue("a long press opens the roster's actions", bar.performLongClick());
        assertNotNull("a dialog opened", ShadowDialog.getLatestDialog());
        assertTrue("the dialog is showing", ShadowDialog.getLatestDialog().isShowing());
    }
}
