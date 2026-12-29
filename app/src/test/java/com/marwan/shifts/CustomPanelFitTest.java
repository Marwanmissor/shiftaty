package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertFalse;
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

    /** No same-for-all row at the top, and a way back to the multi-day screen that saves nothing. */
    @Test public void thePanelOpensOnTheDaysAndHasAWayBack() {
        AlertDialog p = open("en");
        View decor = p.getWindow().getDecorView();
        for (View v : tree(decor)) {
            if (!(v instanceof TextView)) continue;
            String t = String.valueOf(((TextView) v).getText());
            assertFalse("the same-for-all label is still on the panel: «" + t + "»", t.equals("Same for all"));
            assertFalse("a same-for-all label in Arabic is still there: «" + t + "»", t.equals("كلهم زي بعض"));
        }
        TextView back = null;
        for (View v : tree(decor))
            if (v instanceof TextView && String.valueOf(((TextView) v).getText()).contains("Back")) back = (TextView) v;
        assertNotNull("the panel carries a way back", back);
        // in English the reading side is the left edge; getGravity() hands back the resolved side, not START
        assertEquals("and it sits on the reading side", Gravity.LEFT, back.getGravity() & Gravity.HORIZONTAL_GRAVITY_MASK);
        int before = p.getWindow().getDecorView().getWidth();
        back.performClick();
        idle();
        AlertDialog bulk = (AlertDialog) ShadowDialog.getLatestDialog();
        assertNotNull("the multi-day sheet is back", bulk);
        assertTrue("it is a different dialog from the panel", bulk != p);
        assertNotNull("and the days he picked are still picked",
                findText(bulk.getWindow().getDecorView(), Loc.s(R.string.s48)));
        assertEquals("the panel did not save anything", 0, RosterDb.countForTest(RuntimeEnvironment.getApplication()));
        // and in Arabic the same control sits on the right
        AlertDialog q = open("ar");
        TextView backAr = null;
        for (View v : tree(q.getWindow().getDecorView()))
            if (v instanceof TextView && String.valueOf(((TextView) v).getText()).contains(Loc.s(R.string.setup_back)))
                backAr = (TextView) v;
        assertNotNull("the Arabic panel carries the way back", backAr);
        assertEquals("on the right in Arabic", Gravity.RIGHT, backAr.getGravity() & Gravity.HORIZONTAL_GRAVITY_MASK);
    }

    private String findText(View v, String prefix) {
        for (View x : tree(v))
            if (x instanceof TextView && String.valueOf(((TextView) x).getText()).startsWith(prefix))
                return String.valueOf(((TextView) x).getText());
        return null;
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

    /**
     * One scroller, the sheet's own. The panel wrapped its rows in a second ScrollView of a fixed 300dp, and two
     * scrollers inside each other fight: a long list could not be scrolled to its end.
     */
    @Test public void thePanelHasNoScrollerOfItsOwn() {
        AlertDialog p = open("ar");
        for (View v : tree(p.getWindow().getDecorView())) {
            if (!(v instanceof android.widget.ScrollView)) continue;
            android.view.ViewGroup.LayoutParams lp = v.getLayoutParams();
            assertTrue("a scroller with a height of its own: " + (lp == null ? "none" : lp.height),
                    lp == null || lp.height <= 0);
        }
    }
}
