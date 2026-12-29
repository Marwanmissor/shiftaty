package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The export preview lets go of the page it drew before.
 *
 * Each redraw made a full-page bitmap, scaled it, and kept the scaled one while the one before it waited for the
 * collector - so a sheet resized a few times held several whole pages at once.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PreviewRecycleTest {

    @Test public void thePageBeforeIsLetGo() {
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12).commit();
        a.hidsC = null;

        Bitmap first = a.previewPage(400);
        Bitmap second = a.previewPage(400);
        assertNotSame("a new page is drawn", first, second);
        assertTrue("and the one before it is let go", first.isRecycled());
        assertFalse("while the new one is alive", second.isRecycled());
    }
}
