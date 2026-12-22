package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The governmental assignment: the one hospital whose shift is kept when two clash (his rule, 22 Dec). It is a mark
 * he sets, never a name in the code, and marking a second hospital moves the mark instead of adding one.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class GovPriorityTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1")
                .putString("h0", "النور").putInt("htu_0", 12).putInt("hk0", 0)      // تكليف
                .putString("h1", "الجوي").putInt("htu_1", 12).putInt("hk1", 1)     // تعاقد
                .putInt("travelgap", 45).commit();
        a.hidsC = null;
    }

    /** The same shift taken at two hospitals on one day, painted and saved the way his own data is. */
    private void twoHospitalsSameDay() {
        String k = a.key(a.today());
        java.util.List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        l = a.shiftsOn(k);
        a.putShift(k, l, 0, 1);
        a.saveShifts(k, l);
    }

    @Test public void theAssignedHospitalWinsTheClashAndTheOtherIsNamed() {
        twoHospitalsSameDay();
        List<DataLayer.Clash> c = a.clashesOn(a.key(a.today()));
        assertEquals("the pair is still reported", 1, c.size());
        assertEquals("تكليف is the one he keeps", 0, c.get(0).winner);
        assertEquals("and the warning names the one that gives way", 1, c.get(0).loser());
    }

    @Test public void itIsTheWorkTypeThatDecidesNotTheHospital() {
        a.sp.edit().putInt("hk0", 1).putInt("hk1", 0).commit();
        twoHospitalsSameDay();
        List<DataLayer.Clash> c = a.clashesOn(a.key(a.today()));
        assertEquals("the same pair, the other way round", 1, c.get(0).winner);
        assertEquals("and the other side gives way", 0, c.get(0).loser());
    }

    @Test public void twoOfTheSameKindSettleNothing() {
        a.sp.edit().putInt("hk1", 0).commit();
        twoHospitalsSameDay();
        List<DataLayer.Clash> c = a.clashesOn(a.key(a.today()));
        assertEquals("both تكليف is still one warning", 1, c.size());
        assertEquals("and neither side is kept on the strength of it", -1, c.get(0).winner);
        assertEquals("so no hospital is named as the one giving way", -1, c.get(0).loser());
    }

    @Test public void theRuleItselfAnswersForAnyPair() {
        assertEquals("تكليف over تعاقد", 0, a.clashWinner(0, 1));
        assertEquals("whichever side of the pair it is written on", 0, a.clashWinner(1, 0));
        a.sp.edit().putInt("hk1", 0).commit();
        assertEquals("two تكليف settle nothing", -1, a.clashWinner(0, 1));
    }
}
