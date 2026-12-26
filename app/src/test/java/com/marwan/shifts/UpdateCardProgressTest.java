package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * «نزّل» starts the download and the card shows it coming down, with nothing in between.
 *
 * The card said «بيدور…» the moment he pressed «نزّل», because a download and a check shared one flag: the tap looked
 * like it had asked for a check instead of starting the file, and there was no bar at all, so the only sign of progress
 * was the sheet he had not opened.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UpdateCardProgressTest {

    /** Every ProgressBar in the card, so the bar can be found without knowing where it is drawn. */
    static ProgressBar bar(View v) {
        if (v instanceof ProgressBar) return (ProgressBar) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ProgressBar p = bar(g.getChildAt(i));
                if (p != null) return p;
            }
        }
        return null;
    }

    static String text(View v) {
        StringBuilder sb = new StringBuilder();
        collect(v, sb);
        return sb.toString();
    }

    static void collect(View v, StringBuilder sb) {
        if (v instanceof TextView) sb.append(((TextView) v).getText()).append('\n');
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), sb);
        }
    }

    static MainActivity offering() {
        MainActivity a = UpdateCardTest.open();
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v5.0.0-beta7")
                .putLong(Sync.A_AT, System.currentTimeMillis()).commit();
        return a;
    }

    @Test public void pressingDownloadShowsTheBarAndNotTheCheckingWord() {
        MainActivity a = offering();
        a.installUpdate();
        View card = new SettingsScreen(a).updateCard();
        assertNotNull("the bar is on the card the moment he taps: " + text(card), bar(card));
        assertFalse("and the card is not pretending to check: " + text(card),
                text(card).contains(Loc.s(R.string.upd_checking)));
        assertTrue("it says what it is doing: " + text(card),
                text(card).contains(Loc.s(R.string.upd_dl_pct).substring(0, 8)));
    }

    @Test public void aCardWithNothingRunningHasNoBar() {
        MainActivity a = offering();
        View card = new SettingsScreen(a).updateCard();
        assertTrue("no download, no bar", bar(card) == null);
    }

    @Test public void theBarCarriesThePercentageTheDownloadIsAt() {
        MainActivity a = offering();
        a.installUpdate();
        Sync.UPD_PCT = 42;
        View card = new SettingsScreen(a).updateCard();
        ProgressBar p = bar(card);
        assertNotNull(p);
        assertFalse("a figure is a figure, not a spinner", p.isIndeterminate());
        org.junit.Assert.assertEquals("the bar is where the file is", 42, p.getProgress());
        assertTrue("and the number is printed: " + text(card),
                text(card).contains(Loc.f(R.string.upd_dl_pct, a.numLoc(42))));
    }

    @Test public void theDownloadCannotBeStartedTwice() {
        MainActivity a = offering();
        assertTrue("an offer with nothing running can be downloaded", a.canDownload());
        a.installUpdate();
        assertFalse("and not while it is coming down", a.canDownload());
    }
}
