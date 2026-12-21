package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Muse's finding: the copy preview filtered last month to the hospitals he ticked, and the apply copied the whole
 * source day. He ticked one hospital, previewed one, tapped copy, and every hospital's shifts landed.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CopyChosenHospitalsTest {

    @Test public void onlyTheTickedHospitalsAreCopied() {
        MainActivity a = AbsentPayTest.app();
        AbsentPayTest.clearCurrent(a);
        a.sp.edit().putString("hids", "0,1").putString("h0", "صيدناوي").putString("h1", "الجوي")
                .putInt("htu_0", 12).putInt("htu_1", 12).commit();
        a.hidsC = null;
        Calendar src = AbsentPayTest.day(a, 1);
        Calendar dst = (Calendar) src.clone();
        dst.add(Calendar.DAY_OF_MONTH, 7);
        // the source day holds a shift at both hospitals
        a.saveShifts(MainActivity.key(src), new ArrayList<>(java.util.Arrays.asList(new int[][]{{0, 0, 0, 0}, {1, 1, 0, 0}})), false);
        assertEquals("two shifts on the source day", 2, a.shiftsOn(MainActivity.key(src)).size());
        List<String[]> pairs = new ArrayList<>();
        pairs.add(new String[]{MainActivity.key(src), MainActivity.key(dst)});
        Set<Integer> only = new HashSet<>();
        only.add(0);
        new Extras(a).applyCopy(pairs, only, "نسخ");
        List<int[]> landed = a.shiftsOn(MainActivity.key(dst));
        assertEquals("only the ticked hospital's shift landed", 1, landed.size());
        assertEquals("and it is hospital 0's", 0, landed.get(0)[1]);
        assertTrue("nothing from the other hospital", !MainActivity.off(landed.get(0)[0]));
    }
}
