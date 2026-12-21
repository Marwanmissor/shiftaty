package com.marwan.shifts;

import java.util.Calendar;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * What he sees the moment the first-run flow ends: the month he painted and the Today screen that opens on it.
 * The flow is the same one FirstRunFlowTest walks; this only draws the result, in both languages.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FirstRunAfterShotTest {

    @Before public void fresh() { RosterDb.reset(); }

    static MainActivity afterFlow(String lang) {
        MainActivity a = ShotTest.open(lang, UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean(SetupScreen.K_RUNNING, true).putInt(SetupScreen.K_STEP, 0).commit();
        a.hidsC = null;
        a.render();
        SetupScreen ss = new SetupScreen(a);
        FirstRunFlowTest.hospitalStep(a, ss, "صيدناوي", "17");
        // a plausible month, not every day painted: two days on, one day off, nights where he works them, and the
        // rest of the month left empty - which is what a real roster looks like on the day he finishes the flow
        Calendar c = (Calendar) a.periodStart().clone(), end = a.periodEnd();
        int i = 0;
        while (!c.after(end)) {
            // today is always a working day: the Today screen is half of what this pair has to prove
            boolean today = a.key(c).equals(a.key(a.today()));
            if (today || i % 3 != 2) FirstRunFlowTest.paint(a, a.key(c), i % 6 >= 3 ? 1 : 0);
            c.add(Calendar.DAY_OF_MONTH, 1);
            i++;
        }
        ss.finish();
        return a;
    }

    @Test public void arabic() throws Exception {
        MainActivity a = afterFlow("ar");
        a.tab = 0;
        ThemeShotsTest.shot(a, "after-flow-today-ar-light");
        a.tab = 1;
        ThemeShotsTest.shot(a, "after-flow-month-ar-light");
    }

    @Test public void english() throws Exception {
        MainActivity a = afterFlow("en");
        a.tab = 0;
        ThemeShotsTest.shot(a, "after-flow-today-en-light");
        a.tab = 1;
        ThemeShotsTest.shot(a, "after-flow-month-en-light");
    }
}
