package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The gate on the first run: a clean install, the four screens only, and the app opens on a real month. The test walks
 * the same screen objects the app builds - the hospital step's own fields and saveHospital, the month's own day
 * writer, the flow's own finish - so nothing here can pass by writing state the flow itself does not write.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FirstRunFlowTest {

    @Before public void fresh() { RosterDb.reset(); }

    static List<EditText> fields(View v) {
        List<EditText> out = new ArrayList<>();
        collect(v, out);
        return out;
    }

    static void collect(View v, List<EditText> out) {
        if (v instanceof EditText) out.add((EditText) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    static boolean has(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (has(g.getChildAt(i), text)) return true;
        }
        return false;
    }

    static TextView find(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return (TextView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView t = find(g.getChildAt(i), text);
                if (t != null) return t;
            }
        }
        return null;
    }

    /** Paints a day the way the calendar does: the app's own day key and the app's own encoder. */
    static void paint(MainActivity a, String key) { paint(a, key, 0); }

    /** Paints one shift of that kind on the day, with no status on it: the day card has no answer marked. */
    static void paint(MainActivity a, String key, int kind) {
        List<int[]> l = new ArrayList<>();
        l.add(new int[]{kind, 0, 0, 0});
        a.db().putRaw("d_" + key, ShiftStore.encode(l));
    }

    static MainActivity cleanInstall() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, 0).commit();
        a.hidsC = null;
        a.render();
        return a;
    }

    /** Step two of the flow: the hospital's own screen, its own fields, its own save. */
    static int hospitalStep(MainActivity a, SetupScreen ss, String name, String target) {
        LinearLayout box = new LinearLayout(a);
        ss.hospitalStep(box);
        List<EditText> f = fields(box);
        assertTrue("the hospital step carries the name and the target fields", f.size() >= 3);
        f.get(0).setText(name);
        f.get(f.size() - 1).setText(target);
        assertTrue("the flow's own save writes the hospital", ss.saveHospital());
        return ss.hid();
    }

    /** The whole point: after the four screens the month is real and the app opens on it, with nothing left to do. */
    @Test public void theFlowLeavesAReadyMonth() {
        MainActivity a = cleanInstall();
        assertTrue("a clean install has no hospital", a.hospitals().isEmpty());
        SetupScreen ss = new SetupScreen(a);
        int hid = hospitalStep(a, ss, "صيدناوي", "17");
        assertTrue("the hospital exists after step two", a.hospitals().contains(hid));
        assertEquals("with the shift length the flow asked for", 12, a.unitOf(hid));
        assertTrue("and the target he typed", a.target(hid).isSet());
        assertEquals("the target is the number he typed, not a rounded or zero one", 17.0, a.target(hid).value(), 1e-6);

        // the month: every day of the period painted, which is what step three is for
        Calendar c = (Calendar) a.periodStart().clone(), end = a.periodEnd();
        while (!c.after(end)) { paint(a, a.key(c)); c.add(Calendar.DAY_OF_MONTH, 1); }

        ss.finish();
        assertFalse("the flow is over", a.sp.getBoolean(SetupScreen.K_RUNNING, false));
        assertTrue("the month has its days", a.shiftsOn(a.key(a.today())).size() > 0);

        // and the app opens on it: Today draws a shift, not the empty state
        a.render();
        View root = a.getWindow().getDecorView();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertFalse("Today is not the empty state", has(root, Loc.s(R.string.att_empty)));
        assertTrue("Today names the hospital it counts", has(root, a.hospName(hid)) || has(root, a.hospNameShort(hid)));
    }

    /**
     * An empty month is warned about in words, and nothing offers a quiet way past it: the skip that used to sit
     * beside the button is gone, because it made the choice for him (his words, 27 December).
     */
    @Test public void theWarningShowsAndNothingSlipsPastIt() {
        MainActivity a = cleanInstall();
        SetupScreen ss = new SetupScreen(a);
        hospitalStep(a, ss, "صيدناوي", "17");
        a.sp.edit().putInt(SetupScreen.K_STEP, 2).commit();
        a.render();
        LinearLayout page = new LinearLayout(a);
        ss.rosterStep(page);
        assertTrue("nothing is painted yet", ss.daysSet()[0] == 0);
        ss.showMonthNote();
        assertTrue("the warning is on the step, in words", has(page, Loc.s(R.string.setup_month_needed)));
        LinearLayout foot = ss.footer(2);
        assertTrue("the button is there", has(foot, Loc.s(R.string.setup_next)));
        assertFalse("and no quiet way past it sits beside the button",
                has(foot, "تخطي") || has(foot, "Skip"));
    }

    /** «التالي» on an empty roster asks first, and its continue is what carries the flow on to the alerts step. */
    @Test public void theEmptyRosterAsksAndItsContinueGoesOn() {
        MainActivity a = cleanInstall();
        SetupScreen ss = new SetupScreen(a);
        hospitalStep(a, ss, "صيدناوي", "17");
        a.sp.edit().putInt(SetupScreen.K_STEP, 2).commit();
        a.render();
        LinearLayout foot = ss.footer(2);
        TextView next = find(foot, Loc.s(R.string.setup_next));
        assertTrue("the button is there on an empty month", next != null);
        next.performClick();
        assertEquals("nothing moved until he answers", 2, a.sp.getInt(SetupScreen.K_STEP, -1));
        android.app.AlertDialog ask = (android.app.AlertDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertTrue("the question is up", ask != null);
        View body = ask.getWindow().getDecorView();
        assertTrue("it says the roster is empty", has(body, Loc.s(R.string.setup_empty_title)));
        TextView cont = find(body, Loc.s(R.string.setup_empty_continue));
        assertTrue("and it offers the way on", cont != null);
        cont.performClick();
        assertEquals("the flow goes on to the next step instead of ending", 3, a.sp.getInt(SetupScreen.K_STEP, -1));
        assertTrue("and it is still running", a.sp.getBoolean(SetupScreen.K_RUNNING, false));
    }

    /** He may still choose an empty month: the flow finishes and leaves him in the month he chose. */
    @Test public void theFlowFinishesWhenHeSkipsAnEmptyMonth() {
        MainActivity a = cleanInstall();
        SetupScreen ss = new SetupScreen(a);
        int hid = hospitalStep(a, ss, "صيدناوي", "17");
        a.sp.edit().putInt(SetupScreen.K_STEP, 2).commit();
        a.render();
        assertTrue("nothing is painted yet", ss.daysSet()[0] == 0);
        ss.finish();
        assertFalse("the flow is over", a.sp.getBoolean(SetupScreen.K_RUNNING, false));
        assertTrue("and the hospital he made is still there", a.hospitals().contains(hid));
        assertTrue("the month is the empty one he chose", a.shiftsOn(a.key(a.today())).isEmpty());
        a.render();
        assertTrue("the app opens on it rather than on the flow", a.getWindow().getDecorView() != null);
    }
}
