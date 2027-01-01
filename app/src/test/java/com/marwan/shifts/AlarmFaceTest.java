package com.marwan.shifts;

import static org.junit.Assert.assertNotSame;

import android.content.Intent;
import android.graphics.Typeface;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The ring draws in the app's own face. An alarm can start the app in a process where no screen has ever been drawn -
 * the full-screen intent brings this screen up over the lock screen without MainActivity ever opening - and the faces
 * are loaded by the screen that draws, so the ring has to load them itself. It drew in the system face instead.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AlarmFaceTest {

    @Test public void theRingDrawsInTheAppsOwnFace() {
        Intent in = AlarmActivity.ring(RuntimeEnvironment.getApplication(), 1, "t", "b");
        Robolectric.buildActivity(AlarmActivity.class, in).setup();
        assertNotSame("the app's face, not the system one", Typeface.DEFAULT_BOLD, Fonts.ui(true));
    }
}
