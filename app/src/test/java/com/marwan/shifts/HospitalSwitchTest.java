package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/**
 * The target card says which hospital it edits and lets him change it from inside the page: a row of his hospitals
 * across the top, one selected at a time, and the target and unit below edit whichever one is selected.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HospitalSwitchTest {

    static void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    static List<View> all(View v) {
        List<View> out = new ArrayList<>();
        collect(v, out);
        return out;
    }

    /** The chip that stands for one of his hospitals, found by the name it carries. */
    static TextView chip(MainActivity a, int id) {
        String want = a.hospNameShort(id).trim();
        for (View v : all(a.sv)) {
            if (!(v instanceof TextView) || v.getContentDescription() == null) continue;
            if (want.equals(((TextView) v).getText().toString().trim())) return (TextView) v;
        }
        return null;
    }

    /** How many hospital chips the card carries: the ones whose description is a target and a hospital name. */
    static int chips(MainActivity a) {
        String want = Loc.s(R.string.sb_target) + " ";
        int n = 0;
        for (View v : all(a.sv)) {
            if (v instanceof TextView && v.getContentDescription() != null
                    && v.getContentDescription().toString().startsWith(want)) n++;
        }
        return n;
    }

    /** The add chip inside the target card only: the hospitals card that holds add is a separate card. */
    static TextView addChip(MainActivity a) {
        for (View v : all((View) targetBox(a).getParent())) {
            if (!(v instanceof TextView)) continue;
            if (((TextView) v).getText().toString().trim().startsWith("+")) return (TextView) v;
        }
        return null;
    }

    /** The first box on the page is the target: it is the first thing in the first card. */
    static EditText targetBox(MainActivity a) {
        for (View v : all(a.sv)) if (v instanceof EditText) return (EditText) v;
        return null;
    }

    /** The figure in ASCII digits, so the check does not depend on which digits the device prints. */
    static String num(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= 0x0660 && c <= 0x0669) b.append((char) ('0' + (c - 0x0660)));
            else if (c >= '0' && c <= '9') b.append(c);
            else if (c == '.' || c == 0x066B) b.append('.');
        }
        return b.toString();
    }

    static MainActivity openRoster() {
        MainActivity a = ShotTest.open("ar", 1, true);
        ShotTest.seed(a);
        ShotTest.seedTargets(a);
        a.openSettings();
        a.settings.page = SettingsScreen.PAGE_ROSTER;
        a.settings.sel = 0;
        a.render();
        return a;
    }

    @Test public void theChipsSayWhichHospitalTheCardEdits() {
        MainActivity a = openRoster();
        assertEquals("the card opens on the first hospital", "15", num(targetBox(a).getText().toString()));
        assertNotNull("صيدناوي has a chip", chip(a, 0));
        assertNotNull("الجوي has a chip", chip(a, 1));
        assertNotNull("and the one he made up too", chip(a, 2));

        chip(a, 1).performClick();
        assertEquals("pressing a chip picks that hospital", 1, a.settings.sel);
        assertEquals("and the box below holds its own target", "17", num(targetBox(a).getText().toString()));
    }

    @Test public void theFieldsBelowWriteTheHospitalTheChipsPicked() {
        MainActivity a = openRoster();
        chip(a, 1).performClick();
        EditText box = targetBox(a);
        box.setText("20");
        box.getOnFocusChangeListener().onFocusChange(box, false);   // the target saves when the field loses focus
        assertEquals("twenty shifts at the second hospital, as he typed them", TargetCount.of(20, 1), a.target(1));
        assertEquals("the first hospital keeps the target it had (180 hours at twelve)", TargetCount.of(15, 1), a.target(0));
    }

    /**
     * A hospital created after a deletion takes the lowest free slot, so it must not inherit the deleted hospital's
     * unit: an eighteen hour unit left behind would start the new hospital at eighteen and change every number on
     * its card.
     */
    @Test public void aNewHospitalDoesNotInheritTheUnitOfTheOneItReplaced() {
        MainActivity a = openRoster();
        a.sp.edit().putInt("htu_2", 18).putInt("htl_2", 180).commit();
        assertEquals("the third hospital counts in eighteen hour units", 18, a.unitOf(2));
        a.settings.removeHospital(2);
        assertEquals("the unit went with it", 12, a.sp.getInt("htu_2", 12));
        a.settings.addHospital();                    // takes the free slot back, which is number two again
        assertEquals("and the new hospital starts on twelve", 12, a.unitOf(2));
        assertEquals("so a twelve hour shift is one unit there, not two thirds", 1.0,
                DataLayer.unitsOf(12, a.unitOf(2)), 0.0001);
    }

    @Test public void deletingAnotherHospitalKeepsTheOneHeIsEditing() {
        MainActivity a = openRoster();
        a.settings.sel = 1;
        a.settings.removeHospital(2);
        assertEquals("the card stays on the hospital he was editing", 1, a.settings.sel);
    }

    /**
     * The row is his hospitals and nothing else. Adding one is a program-wide action and it lives on the board's
     * hospitals card; a second add inside the target card read as if the add belonged to that target.
     */
    @Test public void theRowCarriesHisHospitalsAndNoAddOfItsOwn() {
        MainActivity a = openRoster();
        for (int id : a.hids()) assertNotNull("a chip for hospital " + id, chip(a, id));
        assertNull("no add chip inside the target card", addChip(a));
        assertEquals("one chip per hospital", a.hids().size(), chips(a));
    }
}
