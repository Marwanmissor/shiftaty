package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.os.Build;
import android.widget.LinearLayout;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

/**
 * The ring's one permission is asked for inside the app, in the place every other permission already lives.
 *
 * Android 14 made the full-screen intent a permission the user grants from the phone's own page. Without it the
 * alert still fires, but only as a normal notification - so the alerts page asks for it while the answer is no, in
 * plain words, and says what an alert looks like without it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AlarmPermissionRowTest {

    /** The row's own words, written here as he would read them, so the check does not read them from the code. */
    static final String ROW = "اسمح بالمنبه على شاشة القفل";

    private MainActivity a;
    private SettingsScreen s;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH);
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12).commit();
        a.hidsC = null;
        s = new SettingsScreen(a);
    }

    @After public void real() { TestClock.real(); }

    private List<String> page() {
        LinearLayout root = new LinearLayout(a);
        s.alertsPage(root);
        return LeaveCycleTest.texts(root);
    }

    @Test public void theRowIsAskedForWhileThePhoneWillNotLetTheAlarmTakeTheScreen() {
        boolean allowed = Awake.fullScreenOk(a);
        List<String> t = page();
        if (Build.VERSION.SDK_INT >= 34 && !allowed) {
            assertTrue("the row is on the alerts page while the answer is no: " + t, t.contains(ROW));
            assertTrue("and it says what an alert looks like without the permission: " + t,
                    t.contains("من غير الإذن ده التنبيه بيجيلك إشعار عادي ومش بيرن على شاشة القفل."));
        } else {
            assertFalse("granted, so there is nothing to ask: " + t, t.contains(ROW));
        }
    }
}
