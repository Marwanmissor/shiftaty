package com.marwan.shifts;

import static org.junit.Assert.assertNotEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Muse's finding 21: the ask notification's id and its alarm code were built from h % 10 while hospital records run
 * past ten, so hospital 3 and hospital 13 shared both, and one shift's question replaced the other's.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AskCodeCollisionTest {

    @Test public void hospitalsTenApartDoNotShareAnIdOrACode() {
        for (int kind = 0; kind < 8; kind++) {
            assertNotEquals("kind " + kind + ": the notification ids differ",
                    Reminder.askId("2026-12-22", kind, 3), Reminder.askId("2026-12-22", kind, 13));
            assertNotEquals("kind " + kind + ": the alarm codes differ",
                    Reminder.askCode(900, kind, 3), Reminder.askCode(900, kind, 13));
        }
    }

    @Test public void twoHospitalsInTheSameDayDoNotShareACodeEither() {
        assertNotEquals(Reminder.askCode(900, 1, 3), Reminder.askCode(900, 0, 13));
        assertNotEquals(Reminder.askId("2026-12-22", 1, 3), Reminder.askId("2026-12-22", 0, 13));
    }
}
