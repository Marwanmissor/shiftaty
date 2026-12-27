package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The custom panel's own fit: the count reads with one space, every badge line sits on its badge's centre, and the
 * same-for-all boxes stand on the rows' columns exactly. Each of these was wrong in the build at ee0e49a.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CustomPanelFitTest {

    private void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(Duration.ofSeconds(2)); }

    private void all(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) all(g.getChildAt(i), out);
        }
    }

    private List<View> tree(View root) { List<View> o = new ArrayList<>(); all(root, o); return o; }

    private AlertDialog open(String lang) {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("lang", lang)
                .putString("hids", "0,1").putString("h0", "صيدناوي").putInt("htu_0", 12).putString("hrs0", "1")
                .putString("h1", "الجوي").putInt("htu_1", 12).putString("hrs1", "1")
                .putInt("roster", 1).commit();
        a.hidsC = null;
        Loc.attach(a);
        a.tab = 1;
        a.render();
        idle();
        Calendar c = (Calendar) a.periodStart().clone();
        a.selMode = true;
        a.selected.clear();
        for (int i = 0; i < 5; i++) { a.selected.add(a.key(c)); c.add(Calendar.DAY_OF_MONTH, 1); }
        a.render();
        idle();
        a.selKind = 1;
        a.selHosp = 0;
        a.bulkDialog();
        idle();
        AlertDialog bulk = (AlertDialog) ShadowDialog.getLatestDialog();
        assertNotNull(bulk);
        View entry = null;
        for (View v : tree(bulk.getWindow().getDecorView()))
            if (v instanceof TextView && String.valueOf(((TextView) v).getText()).startsWith(Loc.s(R.string.custom_open))) entry = v;
        assertNotNull("the add sheet carries the way into the panel", entry);
        entry.performClick();
        idle();
        AlertDialog panel = (AlertDialog) ShadowDialog.getLatestDialog();
        assertNotNull(panel);
        idle();
        return panel;
    }

    /** One space, never two: the day word brings its own. */
    @Test public void theCountReadsWithOneSpace() {
        AlertDialog p = open("en");
        for (View v : tree(p.getWindow().getDecorView())) {
            if (!(v instanceof TextView)) continue;
            String t = String.valueOf(((TextView) v).getText());
            if (!t.startsWith("Custom") && !t.startsWith("Save")) continue;
            assertTrue("two spaces in \"" + t + "\"", !t.contains("  "));
            assertTrue("a stray space before the comma or after it in \"" + t + "\"", !t.contains(" ,") && !t.contains(",  "));
        }
        AlertDialog q = open("ar");
        boolean sawTitle = false;
        for (View v : tree(q.getWindow().getDecorView())) {
            if (!(v instanceof TextView)) continue;
            String t = String.valueOf(((TextView) v).getText());
            if (!t.startsWith(Loc.s(R.string.custom_title).split("%")[0])) continue;
            sawTitle = true;
            assertTrue("two spaces in \"" + t + "\"", !t.contains("  "));
        }
        assertTrue("the panel's title was on screen", sawTitle);
    }

    /** Every line of a day badge fills its badge and sits on its centre. */
    @Test public void theBadgeLinesSitOnTheCentre() {
        AlertDialog p = open("en");
        int badges = 0;
        for (View v : tree(p.getWindow().getDecorView())) {
            if (!(v instanceof LinearLayout)) continue;
            LinearLayout l = (LinearLayout) v;
            if (l.getOrientation() != LinearLayout.VERTICAL || l.getChildCount() != 2) continue;
            if (!(l.getChildAt(0) instanceof TextView) || !(l.getChildAt(1) instanceof TextView)) continue;
            String top = String.valueOf(((TextView) l.getChildAt(0)).getText());
            if (!top.matches("[0-9]+")) continue;
            badges++;
            for (int i = 0; i < 2; i++) {
                TextView t = (TextView) l.getChildAt(i);
                assertEquals("badge line " + i + " (\"" + t.getText() + "\") is not centred on the badge",
                        Gravity.CENTER_HORIZONTAL, t.getGravity() & Gravity.HORIZONTAL_GRAVITY_MASK);
                assertEquals("badge line " + i + " (\"" + t.getText() + "\") does not fill the badge",
                        l.getWidth() - l.getPaddingLeft() - l.getPaddingRight(), t.getWidth());
            }
        }
        assertEquals("five day badges were on screen", 5, badges);
    }

    /** The same-for-all boxes stand on the rows' columns exactly. */
    @Test public void theSameForAllSharesTheRowColumns() {
        AlertDialog p = open("en");
        LinearLayout allLine = null, firstRow = null;
        for (View v : tree(p.getWindow().getDecorView())) {
            if (!(v instanceof LinearLayout)) continue;
            LinearLayout l = (LinearLayout) v;
            if (l.getOrientation() != LinearLayout.HORIZONTAL || l.getChildCount() != 3) continue;
            boolean twoBoxes = (l.getChildAt(1) instanceof TextView) && (l.getChildAt(2) instanceof TextView);
            if (!twoBoxes) continue;
            View head = l.getChildAt(0);
            if (head instanceof LinearLayout && ((LinearLayout) head).getChildCount() == 2) {
                if (firstRow == null) firstRow = l;   // the day badge, then its two boxes
            } else if (!(head instanceof TextView)) {
                allLine = l;                          // the blank day column, then its two boxes
            }
        }
        assertNotNull("the same-for-all line is up", allLine);
        assertNotNull("a day row is up", firstRow);
        for (int i = 1; i < 3; i++) {
            View a = allLine.getChildAt(i), b = firstRow.getChildAt(i);
            assertEquals("box " + i + " left edge", b.getLeft(), a.getLeft());
            assertEquals("box " + i + " width", b.getWidth(), a.getWidth());
        }
    }

    /** One number: the header's count is the number of day rows actually in the list, and the save's matches it. */
    @Test public void theCountIsTheListItself() {
        for (String lang : new String[]{"en", "ar"}) {
            AlertDialog p = open(lang);
            int rows = 0;
            String title = null, save = null;
            for (View v : tree(p.getWindow().getDecorView())) {
                if (!(v instanceof TextView)) continue;
                String t = String.valueOf(((TextView) v).getText());
                if (t.startsWith(Loc.s(R.string.custom_title).split("%")[0])) title = t;
                if (t.startsWith(Loc.s(R.string.custom_save).split("%")[0])) save = t;
            }
            for (View v : tree(p.getWindow().getDecorView())) {
                if (!(v instanceof LinearLayout)) continue;
                LinearLayout l = (LinearLayout) v;
                if (l.getOrientation() != LinearLayout.HORIZONTAL || l.getChildCount() != 3) continue;
                View head = l.getChildAt(0);
                if (head instanceof LinearLayout && ((LinearLayout) head).getChildCount() == 2) rows++;
            }
            assertNotNull(lang + ": the header is up", title);
            assertNotNull(lang + ": the save is up", save);
            assertEquals(lang + ": header count is not the rows in the list (\"" + title + "\", " + rows + " rows)",
                    rows, firstNumber(title));
            assertEquals(lang + ": save count is not the rows in the list (\"" + save + "\", " + rows + " rows)",
                    rows, firstNumber(save));
            assertEquals(lang + ": the panel opens with five days selected", 5, rows);
        }
    }

    private int firstNumber(String s) {
        StringBuilder d = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= '0' && c <= '9') d.append(c);
            else if (c >= '\u0660' && c <= '\u0669') d.append((char) ('0' + c - '\u0660'));
            else if (d.length() > 0) break;
        }
        assertTrue("no count in \"" + s + "\"", d.length() > 0);
        return Integer.parseInt(d.toString());
    }
}
