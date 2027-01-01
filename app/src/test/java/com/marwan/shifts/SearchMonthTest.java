package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

/**
 * A month search in English found nothing: the query is folded to lower case before it is matched and the month names
 * are capitalised, so «december» was compared against «December» and lost. Arabic was unaffected, which is why it went
 * unnoticed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
public class SearchMonthTest {

    @Test public void anEnglishMonthFindsItsDays() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        MainActivity a = ShotTest.open("en", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0").putString("h0", "Sednaoui").putInt("htu_0", 12).commit();
        a.hidsC = null;
        java.util.Calendar d = java.util.Calendar.getInstance();
        d.set(2026, java.util.Calendar.DECEMBER, 9, 12, 0, 0);
        String k = a.key(d);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);

        List<RosterSearch.Hit> hits = new RosterSearch(a).find("december");
        assertTrue("a December day is found by its month in English: " + hits.size(), hits.size() > 0);
    }
}
