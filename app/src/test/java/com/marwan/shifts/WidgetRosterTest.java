package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** The widget draws the roster on screen, not every hospital on the phone (R-28, the widget mixing rosters). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class WidgetRosterTest {

    @Test public void theMaskHoldsOnlyTheRosterOnScreen() {
        Context c = RuntimeEnvironment.getApplication();
        SharedPreferences sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().clear()
                .putString("hids", "0,1,2")
                .putInt("hr0", 1).putInt("hr1", 1).putInt("hr2", 2)
                .putInt("roster", 1).apply();
        boolean[] m = DataLayer.onScreenMask(sp);
        assertTrue("the first roster's two hospitals are on screen", m[0] && m[1]);
        assertFalse("the other roster's hospital is not", m[2]);

        sp.edit().putInt("roster", 2).apply();
        m = DataLayer.onScreenMask(sp);
        assertFalse(m[0] || m[1]);
        assertTrue("switching rosters switches what the widget reads", m[2]);
    }
}
