package com.marwan.shifts;

import android.content.Context;
import android.content.SharedPreferences;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * A night shift runs past midnight and is not clamped for it. His words: a shift starting at 8pm on the 9th ends at
 * 8am on the 10th, and that is a valid shift, so nothing may require start plus length to fit inside one day.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class ShiftTimesNightTest {

    static SharedPreferences sp() {
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences s = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        s.edit().clear().commit();
        return s;
    }

    @Test public void anEightToEightNightIsKeptAsItIs() {
        SharedPreferences s = sp();
        s.edit().putInt("st_1", 20 * 60).putInt("sh_1", 12).commit();   // night, 8pm to 8am
        ShiftTimes.load(s);
        assertEquals("the start is kept", 20 * 60, ShiftTimes.START[1]);
        assertEquals("and so is the length", 12, ShiftTimes.HOURS[1]);
    }

    @Test public void aStartThatIsNotATimeFallsBackToTheDefault() {
        SharedPreferences s = sp();
        s.edit().putInt("st_1", 1500).putInt("sh_1", 12).commit();
        ShiftTimes.load(s);
        assertEquals(ShiftTimes.START_DEF[1], ShiftTimes.START[1]);
    }

    @Test public void aLengthThatIsNotALengthFallsBackToTheDefault() {
        SharedPreferences s = sp();
        s.edit().putInt("st_1", 20 * 60).putInt("sh_1", 0).commit();
        ShiftTimes.load(s);
        assertEquals(ShiftTimes.HOURS_DEF[1], ShiftTimes.HOURS[1]);
        s.edit().putInt("sh_1", 40).commit();
        ShiftTimes.load(s);
        assertEquals(ShiftTimes.HOURS_DEF[1], ShiftTimes.HOURS[1]);
    }
}
