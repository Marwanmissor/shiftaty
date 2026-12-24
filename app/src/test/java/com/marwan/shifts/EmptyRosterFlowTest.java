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
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * Starting a new roster empty lands on the hospital page, and the roster is made by its first Save (his voice note,
 * 24 December).
 *
 * The empty door used to make the roster and a nameless hospital at once and drop him on the calendar with a card
 * that had no name on it. It opens the first run's hospital step now, with its own head and one button at the
 * bottom, and nothing is written until he saves: backing out leaves no roster and no nameless record behind.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class EmptyRosterFlowTest {

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0")
                .putString("h0", "مستشفى أ").putInt("htu_0", 12).putInt("hk0", 0).commit();
        a.hidsC = null;
        return a;
    }

    private static TextView byText(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return (TextView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView r = byText(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) out.add(((TextView) v).getText().toString());
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
    }

    /** Types a hospital on the page and presses the button at the bottom. */
    private void save(MainActivity a, String name, String target) {
        assertNotNull("the hospital page is on screen", a.setupPage);
        assertNotNull("with its name field", a.setupPage.pendingAr);
        a.setupPage.pendingAr.setText(name);
        a.setupPage.pendingTgt.setText(target);
        TextView go = byText(a.root, Loc.s(R.string.roster_start_shifts));
        assertNotNull("the page carries its one button", go);
        go.performClick();
    }

    @Test public void theEmptyDoorOpensTheHospitalPage() {
        MainActivity a = open();
        a.startEmptyRoster();
        assertEquals("the page is running", true, a.sp.getBoolean(SetupScreen.K_RUNNING, false));
        assertEquals("as a roster, not a first run", 2, a.sp.getInt(SetupScreen.K_NEW_ROSTER, 0));
        a.render();
        List<String> shown = new ArrayList<>();
        texts(a.root, shown);
        assertTrue("the hospital step is what he sees: " + shown, shown.contains(Loc.s(R.string.setup_hosp_title)));
        assertTrue("with its add button", shown.contains(Loc.s(R.string.setup_add_hosp)));
        assertTrue("and the one button at the bottom", shown.contains(Loc.s(R.string.roster_start_shifts)));
        boolean counter = false;
        for (String t : shown) if (t.startsWith("خطوة ") || t.startsWith("Step ")) counter = true;
        assertFalse("no step counter: this is not a first run: " + shown, counter);
    }

    @Test public void theFirstSaveMakesTheRosterAndLandsOnItsCalendar() {
        MainActivity a = open();
        a.startEmptyRoster();
        a.render();
        save(a, "مستشفى جديد", "20");
        assertEquals("the roster exists", true, a.rosters().contains(2));
        assertEquals("and it is the one he is on", 2, a.activeRoster());
        assertEquals("with his hospital in it", 1, a.hospitals().size());
        assertEquals("named as he typed it", "مستشفى جديد", a.sp.getString("h" + a.hospitals().get(0), ""));
        assertEquals("the flow is over", false, a.sp.getBoolean(SetupScreen.K_RUNNING, false));
        assertEquals("and the page is gone", 0, a.sp.getInt(SetupScreen.K_NEW_ROSTER, 0));
        assertEquals("he is on the calendar, ready to paint", MainActivity.TAB_CAL, a.tab);
        assertEquals("with the target he typed", 20.0, a.target(a.hospitals().get(0)).value(), 1e-9);
    }

    @Test public void theSecondHospitalJoinsTheSameRoster() {
        MainActivity a = open();
        a.startEmptyRoster();
        a.render();
        a.setupPage.pendingAr.setText("الأول");
        a.setupPage.pendingTgt.setText("10");
        // «ضيف مستشفى تاني» saves what is on the page and opens a fresh record in its place, without leaving it
        TextView add = byText(a.root, Loc.s(R.string.setup_add_hosp));
        assertNotNull("the add button is on the page", add);
        add.performClick();
        assertNotNull("a fresh record is open", a.setupPage.pendingAr);
        assertEquals("and the page is still the roster's", 2, a.sp.getInt(SetupScreen.K_NEW_ROSTER, 0));
        save(a, "التاني", "5");
        assertEquals("two hospitals on the new roster", 2, a.hospitals().size());
        assertEquals("both in the same roster",
                a.rostersOf(a.hospitals().get(0)), a.rostersOf(a.hospitals().get(1)));
        assertEquals("and it is the roster he started", 2, a.activeRoster());
        assertEquals("with its own target", 5.0, a.target(a.hospitals().get(1)).value(), 1e-9);
    }

    @Test public void backingOutMakesNothing() {
        MainActivity a = open();
        int hospitals = a.allHids().size();
        a.startEmptyRoster();
        a.render();
        a.handleBack();
        assertEquals("no roster was made", false, a.rosters().contains(2));
        assertEquals("no hospital was made", hospitals, a.allHids().size());
        assertEquals("and the page is gone", false, a.sp.getBoolean(SetupScreen.K_RUNNING, false));
        assertEquals("nothing is left pending", 0, a.sp.getInt(SetupScreen.K_NEW_ROSTER, 0));
        assertEquals("he is back on the tab he came from", MainActivity.TAB_TODAY, a.tab);
    }

    @Test public void anEmptyNameIsRefusedOnThisPageToo() {
        MainActivity a = open();
        a.startEmptyRoster();
        a.render();
        TextView go = byText(a.root, Loc.s(R.string.roster_start_shifts));
        assertNotNull(go);
        a.setupPage.pendingAr.setText("");
        go.performClick();
        assertEquals("nothing was made", false, a.rosters().contains(2));
        assertEquals("and the page stays", 2, a.sp.getInt(SetupScreen.K_NEW_ROSTER, 0));
    }
}
