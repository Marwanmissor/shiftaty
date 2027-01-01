package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.content.DialogInterface;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import java.util.Calendar;
import java.util.List;

/**
 * A valid older backup can be restored after one question (reviewer M9).
 *
 * The floor refused a file carrying fewer than half the phone's days outright: it named both counts and stopped, so a
 * backup he knew was old - the one from the phone before a reset, say - could not be restored at all. The counts are
 * still shown and nothing is written until he answers, but the answer can be yes.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RestoreFloorAskTest {

    private static MainActivity open() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        return a;
    }

    private static void tenDays(MainActivity a) {
        Calendar c = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 10; i++) {
            a.saveShifts(a.key(c), new java.util.ArrayList<>(java.util.Arrays.asList(new int[]{0, 0, 0, -1})), false);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    /**
     * A file that carries one day while the phone holds ten: the data map itself, which is what the reader reads. The
     * wrapper the document is wrapped in is stripped by the picker before a restore is applied.
     */
    private static JSONObject oneDayFile(MainActivity a) throws Exception {
        JSONObject data = new JSONObject();
        data.put("d_" + a.key(a.periodStart()), new JSONObject().put("t", "s").put("v", "0000"));
        return data;
    }

    /** The dialog's own text: the builder draws its message and its buttons as text views, not as alert buttons. */
    private static String dialogText(AlertDialog d) {
        StringBuilder b = new StringBuilder();
        collect(d.getWindow().getDecorView(), b);
        return b.toString();
    }

    private static void collect(android.view.View v, StringBuilder b) {
        if (v instanceof android.widget.TextView) b.append(((android.widget.TextView) v).getText()).append('\n');
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), b);
        }
    }

    /** The dialog's button that carries this word. */
    private static android.widget.TextView button(AlertDialog d, String word) {
        return find(d.getWindow().getDecorView(), word);
    }

    private static android.widget.TextView find(android.view.View v, String word) {
        if (v instanceof android.widget.TextView && word.contentEquals(((android.widget.TextView) v).getText()))
            return (android.widget.TextView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.TextView r = find(g.getChildAt(i), word);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static int daysOnPhone(MainActivity a) {
        int days = 0;
        Calendar c = (Calendar) a.periodStart().clone();
        for (int i = 0; i < 10; i++) {
            if (!a.shiftsOn(a.key(c)).isEmpty()) days++;
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return days;
    }

    @Test public void theFileIsAskedAboutWithBothCountsAndNothingIsWrittenYet() throws Exception {
        MainActivity a = open();
        tenDays(a);
        a.applyBackup(oneDayFile(a));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog ask = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("a file that would drop the month is asked about", ask);
        String msg = dialogText(ask);
        assertTrue("the file's days are named: " + msg, msg.contains(UiKit.ar(1)));
        assertTrue("and the phone's: " + msg, msg.contains(UiKit.ar(10)));
        assertEquals("nothing is written until he answers", 10, daysOnPhone(a));
    }

    @Test public void yesRestoresTheFile() throws Exception {
        MainActivity a = open();
        tenDays(a);
        a.applyBackup(oneDayFile(a));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog ask = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("the question was asked", ask);
        android.widget.TextView yes = button(ask, Loc.s(R.string.s97));
        assertNotNull("the question offers the restore", yes);
        yes.performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        // the writing is off the main thread
        if (DataLayer.lastWork != null) DataLayer.lastWork.join(10000);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        List<int[]> day = a.shiftsOn(a.key(a.periodStart()));
        assertTrue("the file's own day is what the phone holds now", day.size() == 1);
        assertEquals("and the other nine are gone, as he agreed", 1, daysOnPhone(a));
    }

    @Test public void noLeavesThePhoneAlone() throws Exception {
        MainActivity a = open();
        tenDays(a);
        a.applyBackup(oneDayFile(a));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog ask = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("the question was asked", ask);
        android.widget.TextView no = button(ask, Loc.s(R.string.s8));
        assertNotNull("the question offers the way out", no);
        no.performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("the phone kept its ten days", 10, daysOnPhone(a));
    }
}
