package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * A share tap on a phone with nothing to share to. The old code threw ActivityNotFoundException straight out of
 * the tap handler; every share path goes through UiKit.chooser, which catches it and says so instead.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class ShareChooserTest {

    static MainActivity open() {
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        return a;
    }

    @Test public void aShareWithNoAppDoesNotCrash() {
        MainActivity a = open();
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true);
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
        i.setType("image/png");
        a.chooser(i, R.string.s85);            // must not throw
        a.chooser(new android.content.Intent(android.content.Intent.ACTION_SEND), R.string.s91);
        // reaching here without an exception is the whole test: the old code threw ActivityNotFoundException
    }
}
