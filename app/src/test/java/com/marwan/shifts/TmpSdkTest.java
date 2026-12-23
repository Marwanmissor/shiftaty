package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 21, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TmpSdkTest {

    @Test public void todayWithAStartedShift() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        ShotTest.seed(a);
        // a shift that has started today: the day shift on today's key
        java.util.Calendar td = a.today();
        String k = a.key(td);
        java.util.List<int[]> l = a.shiftsOnL("d_", k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        a.tab = 0;
        try {
            a.render();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            System.out.println("RENDER OK");
        } catch (Throwable t) {
            java.io.StringWriter sw = new java.io.StringWriter();
            t.printStackTrace(new java.io.PrintWriter(sw));
            System.out.println("RENDER THREW:\n" + sw);
        }
    }
}
