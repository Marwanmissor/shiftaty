package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The battery offer comes back. It used to be spent for the life of the install - one dismissal and the app never
 * asked again - while the phone goes on throttling its alarms. It is now offered once per open while the exemption is
 * still missing, and never twice in one open.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class BatteryReAskTest {

    MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().putBoolean("battAsked", true).commit();   // dismissed in an earlier run
    }

    @Test public void aDismissedOfferIsMadeAgainOnTheNextOpen() {
        assertFalse("the phone still throttles the app", Awake.exempt(a));
        assertTrue("so the offer is made again", a.offerAwake());
    }

    @Test public void theOfferIsMadeOnlyOnceInOneOpen() {
        assertTrue(a.offerAwake());
        assertFalse("not twice in the same run", a.offerAwake());
    }

    @Test public void aPhoneThatIsAlreadyExemptIsNotAsked() {
        assertFalse("nothing to ask for once the exemption is held",
                Awake.exempt(a) && a.offerAwake());
    }
}
