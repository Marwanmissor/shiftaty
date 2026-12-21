package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.Calendar;
import java.util.List;

/**
 * Today with a shift on it: the hospital's colour dot, the countdown, and the five answers reading exactly as the
 * notification reads them.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TodayAskShotTest {

    static MainActivity withShift(String lang, int mark) throws Exception {
        MainActivity a = PerHospitalShotTest.seeded(lang);
        UiKit.RTL = !"en".equals(lang);
        RosterDb.reset();
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        if (mark != 0) for (int i = 0; i < l.size(); i++) if (l.get(i)[0] == 0 && l.get(i)[1] == 0)
            l.set(i, new int[]{0, 0, mark, -1});
        a.saveShifts(k, l);
        // and tomorrow, so the «بكرة» line has something to carry
        Calendar tm = (Calendar) a.today().clone();
        tm.add(Calendar.DAY_OF_MONTH, 1);
        String kt = a.key(tm);
        List<int[]> lt = a.shiftsOn(kt);
        a.putShift(kt, lt, 1, 0);
        a.saveShifts(kt, lt);
        a.tab = 0;
        a.render();
        return a;
    }

    @Test public void todayWithAShift() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = withShift(lang, 0);
            EmptyStateShotTest.shot(a, "today-shift-" + lang);
        }
    }

    @Test public void todayWithTheEarlyAnswer() throws Exception {
        MainActivity a = withShift("ar", ShiftStore.ST_EARLY);
        EmptyStateShotTest.shot(a, "today-shift-early-ar");
    }
}
