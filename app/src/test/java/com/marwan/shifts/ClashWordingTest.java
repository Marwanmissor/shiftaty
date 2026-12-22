package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The travel warning says what happened and when, and prefers no hospital (his words, 22 Dec). The old line named
 * two hospitals and a gap, which read as two shifts clashing on one day, and it ended by naming the shift the app
 * kept, which is a preference he does not want in the code at all.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ClashWordingTest {

    private MainActivity open() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "النور").putInt("htu_0", 12).putInt("hk0", 0)
                .putString("h1", "الجوي").putInt("htu_1", 12).putInt("hk1", 1)
                .putInt("travelgap", 45).commit();
        a.hidsC = null;
        return a;
    }

    @Test public void aNightThenTheOtherHospitalIsSaidWithItsDays() {
        MainActivity a = open();
        // a night at hospital 0 today, and a day at hospital 1 tomorrow
        Calendar today = a.today();
        String k = a.key(today);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);
        a.saveShifts(k, l);
        Calendar tom = (Calendar) today.clone();
        tom.add(Calendar.DAY_OF_MONTH, 1);
        String k2 = a.key(tom);
        List<int[]> l2 = a.shiftsOn(k2);
        a.putShift(k2, l2, 0, 1);
        a.saveShifts(k2, l2);
        List<DataLayer.Clash> cs = a.clashesOn(k2);
        assertFalse("the pair is a warning", cs.isEmpty());
        String line = a.ex.clashLine(cs.get(0));
        assertTrue("it names the first day: " + line, line.contains(a.ex.dayWord(k)));
        assertTrue("and the second: " + line, line.contains(a.ex.dayWord(k2)));
        assertTrue("and both hospitals: " + line, line.contains("النور") && line.contains("الجوي"));
    }

    @Test public void noHospitalIsEverPreferred() {
        MainActivity a = open();
        Calendar today = a.today();
        String k = a.key(today);
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 1, 0);
        a.putShift(k, l, 1, 1);
        a.saveShifts(k, l);
        List<DataLayer.Clash> cs = a.clashesOn(k);
        assertFalse("two shifts on one day overlap", cs.isEmpty());
        String line = a.ex.clashLine(cs.get(0));
        assertFalse("the sentence does not say which shift is kept: " + line, line.contains("يفضل"));
        assertFalse("nor which one gives way", line.contains("يتشال"));
    }
}
