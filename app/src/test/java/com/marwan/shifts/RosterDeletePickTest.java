package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * His rule of 27 December for deleting a roster: the sheet lists its hospitals with a box each, the ones he ticks go
 * with the roster, the ones he leaves unticked move to the roster that remains. The boxes start unticked, so the safe
 * outcome is what a stray tap gets.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterDeletePickTest {

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0,1")
                .putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "2")
                .putString("h1", "الجوي").putInt("htu_1", 12).putString("hrs1", "2")
                .putInt("roster", 2).commit();
        a.hidsC = null;
        return a;
    }

    private AlertDialog sheet(MainActivity a) {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = (AlertDialog) d;
        assertNotNull("the delete sheet opened", dlg);
        return dlg;
    }

    /** The row that carries this hospital's name, which is the one with the box on it. */
    private static View rowFor(View v, String name) {
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = rowFor(g.getChildAt(i), name);
                if (hit != null) return hit;
            }
        }
        if (v instanceof TextView && name.contentEquals(((TextView) v).getText())) {
            View p = (View) v.getParent();
            while (p != null && !p.isClickable()) p = p.getParent() instanceof View ? (View) p.getParent() : null;
            return p;
        }
        return null;
    }

    private static void click(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) { v.performClick(); return; }
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) click(((ViewGroup) v).getChildAt(i), text);
    }

    private void tick(MainActivity a, AlertDialog dlg, String name) {
        View row = rowFor(dlg.getWindow().getDecorView(), name);
        assertNotNull("the sheet lists " + name, row);
        row.performClick();
    }


    /**
     * The box on a row: the same size whether it is ticked or not, and air between it and the name. As typed glyphs
     * the two states came from the font and the gap went to the outside edge, so the box sat hard against the name.
     */
    @Test public void theBoxKeepsItsSizeAndItsDistance() {
        MainActivity a = open();
        a.confirmDeleteRoster(2);
        AlertDialog dlg = sheet(a);
        View decor = dlg.getWindow().getDecorView();
        View row = rowFor(decor, a.hospName(0));
        assertNotNull("the sheet lists " + a.hospName(0), row);
        row.measure(View.MeasureSpec.makeMeasureSpec(a.dp(300), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        row.layout(0, 0, row.getMeasuredWidth(), row.getMeasuredHeight());
        View box = ((ViewGroup) row).getChildAt(0);
        View name = ((ViewGroup) row).getChildAt(1);
        assertTrue("the box is drawn, not a font glyph", box instanceof UiKit.TickBox);
        int w0 = box.getMeasuredWidth(), h0 = box.getMeasuredHeight();
        assertEquals("the box is square", w0, h0);
        int gap = Math.max(name.getLeft() - box.getRight(), box.getLeft() - name.getRight());
        assertTrue("air between the box and the name: " + gap + "px, wanted " + a.dp(8), gap >= a.dp(8));
        tick(a, dlg, a.hospName(0));
        assertTrue("the box reads as ticked", ((UiKit.TickBox) box).on);
        row.measure(View.MeasureSpec.makeMeasureSpec(a.dp(300), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        row.layout(0, 0, row.getMeasuredWidth(), row.getMeasuredHeight());
        assertEquals("the same width ticked", w0, box.getMeasuredWidth());
        assertEquals("the same height ticked", h0, box.getMeasuredHeight());
        int gap2 = Math.max(name.getLeft() - box.getRight(), box.getLeft() - name.getRight());
        assertEquals("and the same distance from the name", gap, gap2);
    }

    @Test public void tickOneGoesAndTheOtherMoves() {
        MainActivity a = open();
        a.confirmDeleteRoster(2);
        AlertDialog dlg = sheet(a);
        tick(a, dlg, a.hospName(0));
        click(dlg.getWindow().getDecorView(), Loc.s(R.string.roster_delete));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertFalse("roster 2 is gone", a.rosters().contains(2));
        assertFalse("the ticked hospital went with it", a.allHids().contains(0));
        assertTrue("the unticked one moved", a.allHids().contains(1));
        assertTrue("into the roster that remains", a.inRoster(1, 1));
    }

    @Test public void tickBothDeletesBoth() {
        MainActivity a = open();
        a.confirmDeleteRoster(2);
        AlertDialog dlg = sheet(a);
        tick(a, dlg, a.hospName(0));
        tick(a, dlg, a.hospName(1));
        click(dlg.getWindow().getDecorView(), Loc.s(R.string.roster_delete));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertFalse("roster 2 is gone", a.rosters().contains(2));
        assertFalse("the first ticked hospital went", a.allHids().contains(0));
        assertFalse("and so did the second", a.allHids().contains(1));
    }

    @Test public void tickNoneMovesEveryHospital() {
        MainActivity a = open();
        a.confirmDeleteRoster(2);
        AlertDialog dlg = sheet(a);
        click(dlg.getWindow().getDecorView(), Loc.s(R.string.roster_delete));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertFalse("roster 2 is gone", a.rosters().contains(2));
        assertTrue("the first hospital survived", a.allHids().contains(0));
        assertTrue("and the second", a.allHids().contains(1));
        assertTrue("both in the roster that remains", a.inRoster(0, 1) && a.inRoster(1, 1));
    }
}
