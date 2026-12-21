package com.marwan.shifts;

import android.os.Looper;
import android.view.View;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * A page brings its children in twice: the screen animates the tiles it lays out itself, and MainActivity.render()
 * brings every direct child of the page root in after build. A tile that is both ends up animated twice, and the
 * second pass used to read back the zero the first one had just written and animate the tile to nothing: it kept its
 * full size, kept taking taps, and drew no pixels. Seen on the beta build under «Team // 08» and under the worship
 * row, where the roster tile and the tasbih tile were blank but still opened their screens when tapped.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
public class EnterAlphaTest {

    @Test public void aSecondEnterStillBringsTheViewIn() {
        View v = new View(RuntimeEnvironment.getApplication());
        Glass.enter(v, 0);
        assertEquals("enter starts from nothing", 0f, v.getAlpha(), 0.001f);
        Glass.enter(v, 0);                       // the page's own reveal loop, over the same child
        idle();
        assertEquals("the second enter must not leave the view at zero", 1f, v.getAlpha(), 0.001f);
    }

    @Test public void oneEnterEndsVisible() {
        View v = new View(RuntimeEnvironment.getApplication());
        Glass.enter(v, 0);
        idle();
        assertEquals(1f, v.getAlpha(), 0.001f);
    }

    private static void idle() {
        for (int i = 0; i < 200; i++) {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20));
        }
    }
}
