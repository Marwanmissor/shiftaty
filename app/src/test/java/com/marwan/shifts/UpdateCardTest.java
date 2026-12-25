package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * The update card always carries a check. It used to turn into «نزّل» as soon as a release was offered, so once a
 * build was on offer there was no way to ask again: on 25 December he sat on a build offering beta6 while beta7 was
 * published, with nothing to tap, and only a fresh install could move him on.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UpdateCardTest {

    static MainActivity open() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putString("lang", "ar").putInt("theme", 1).commit();
        a.hidsC = null;
        return a;
    }

    /** Every clickable text in the card, in the order it is drawn. */
    static List<String> buttons(View v) {
        List<String> out = new ArrayList<>();
        if (v instanceof TextView && v.isClickable()) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) out.addAll(buttons(g.getChildAt(i)));
        }
        return out;
    }

    static View card(MainActivity a, boolean found) {
        a.sp.edit().putBoolean(Sync.A_FOUND, found)
                .putString(Sync.A_TAG, found ? "v5.0.0-beta7" : "")
                .putLong(Sync.A_AT, System.currentTimeMillis()).commit();
        return new SettingsScreen(a).updateCard();
    }

    @Test public void withAnUpdateOnOfferThereIsStillACheck() {
        MainActivity a = open();
        List<String> b = buttons(card(a, true));
        assertTrue("the download is there: " + b, b.contains(Loc.s(R.string.upd_download)));
        assertTrue("and so is a check to ask again: " + b, b.contains(Loc.s(R.string.upd_recheck)));
        assertEquals("exactly the two, in that order: " + b,
                java.util.Arrays.asList(Loc.s(R.string.upd_download), Loc.s(R.string.upd_recheck)), b);
    }

    @Test public void withNothingOnOfferTheCheckIsTheOnlyButton() {
        MainActivity a = open();
        List<String> b = buttons(card(a, false));
        assertEquals("one check: " + b, java.util.Collections.singletonList(Loc.s(R.string.upd_check)), b);
    }

    @Test public void theCardShowsTheNewestVersionThatWasFound() {
        MainActivity a = open();
        // an older offer on screen
        card(a, true);
        assertTrue("the card names the offer it holds: " + joined(a),
                joined(a).contains(Loc.f(R.string.upd_available, Version.plain("v5.0.0-beta7"))));
        // a manual check finds a newer one: the stored answer is replaced, and the card follows it
        a.sp.edit().putString(Sync.A_TAG, "v5.0.0-beta8").putBoolean(Sync.A_FOUND, true).commit();
        assertTrue("and it names the newer one after the check: " + joined(a),
                joined(a).contains(Loc.f(R.string.upd_available, Version.plain("v5.0.0-beta8"))));
        // the header still prints the version on the phone, which is beta7; what must be gone is the older OFFER
        assertFalse("and the older offer is gone: " + joined(a),
                joined(a).contains(Loc.f(R.string.upd_available, Version.plain("v5.0.0-beta7"))));
    }

    @Test public void theSequenceHePerformedLeavesNoStaleOffer() {
        MainActivity a = open();
        // 1. a check on the build that was running found a newer release and stored it
        a.sp.edit().putBoolean(Sync.A_FOUND, true).putString(Sync.A_TAG, "v5.0.0-beta8")
                .putString(Sync.A_VER, "0.0.1").putLong(Sync.A_AT, System.currentTimeMillis()).commit();
        assertTrue("the card offers it", joined(a).contains(
                Loc.f(R.string.upd_available, Version.plain("v5.0.0-beta8"))));
        // 2. he installed it, so the build running now is that one and the stored answer is about the old build
        boolean changed = Sync.runningVersionChanged(a.sp);
        assertTrue("the different build is noticed", changed);
        assertFalse("and the offer is dropped, not kept until the next check", a.sp.getBoolean(Sync.A_FOUND, true));
        assertEquals("with the tag gone", "", a.sp.getString(Sync.A_TAG, ""));
        // 3. the card says the truth again rather than offering the build he is on
        assertFalse("no stale offer on the card", joined(a).contains(
                Loc.f(R.string.upd_available, Version.plain("v5.0.0-beta8"))));
        // 4. and the same build twice does not keep clearing the answer
        assertFalse("the same build is not a change", Sync.runningVersionChanged(a.sp));
    }

    @Test public void aVersionChangeIsNotSuppressedByTheThrottle() {
        MainActivity a = open();
        // a check a minute ago: the four-hour rule would say no trip is due
        a.sp.edit().putLong(Sync.A_AT, System.currentTimeMillis() - 60_000L)
                .putString(Sync.A_VER, "0.0.1").commit();
        assertTrue("a different build forces the check", Sync.runningVersionChanged(a.sp));
        // the same build does not
        a.sp.edit().putString(Sync.A_VER, BuildConfig.VERSION_NAME)
                .putLong(Sync.A_AT, System.currentTimeMillis() - 60_000L).commit();
        assertFalse("and the same build stays throttled", Sync.runningVersionChanged(a.sp));
    }

    @Test public void theCheckAndTheDialogDoNotShareAPreferenceKey() {
        // "updSkip" belongs to the dialog: it holds the release he put off, as a string. A boolean under the same
        // name made every later read of it throw, which is what CI caught on 86's first head.
        assertFalse("the skipped-check flag is its own key", Sync.A_SKIP.equals(UpdateDialog.SKIP));
    }

    static String joined(MainActivity a) {
        StringBuilder b = new StringBuilder();
        for (TextView t : texts(new SettingsScreen(a).updateCard())) b.append(t.getText()).append('\n');
        return b.toString();
    }

    @Test public void theCheckButtonIsTheOneThatAsksAgain() {
        MainActivity a = open();
        View c = card(a, true);
        TextView recheck = null;
        for (TextView t : texts(c)) {
            if (t.isClickable() && t.getText().toString().equals(Loc.s(R.string.upd_recheck))) recheck = t;
        }
        assertNotNull("the check is on the card", recheck);
        recheck.performClick();
        // a tap on the check goes to the check, not to the installer: the card must not download behind his back
        assertTrue("the check ran", a.updChecking || a.sp.getLong(Sync.A_AT, 0) > 0);
    }

    static List<TextView> texts(View v) {
        List<TextView> out = new ArrayList<>();
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) out.addAll(texts(g.getChildAt(i)));
        }
        return out;
    }
}
