package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;

/**
 * A bar that is away is away: GONE and its alpha agree, and a pull down the page cannot leave the two disagreeing.
 *
 * The swipe set the bars' alpha on every frame, including while they were GONE, so the next tap read them as visible
 * and hid them again - bringing them back took two taps (Gemini on a6e7511, 25 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PhotoBarsStateTest {

    @Test public void aBarThatIsGoneIsNotUpWhateverItsAlphaSays() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        Bitmap bm = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888);
        PhotoFragment holder = PhotoFragment.of(a);
        holder.show(a, 0, "2026-12", new File(a.getCacheDir(), "photo.png"), bm, 1f);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
        PhotoViewer.Viewer vw = holder.live;
        assertTrue("the viewer is up", vw != null);
        assertTrue("with its bars", PhotoViewer.barsUp(vw.top));

        PhotoViewer.toggleBars(vw.top, vw.bottom);   // the tap that puts them away
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
        assertEquals("a bar that is away is GONE", View.GONE, vw.top.getVisibility());
        assertEquals("and its alpha says so", 0f, vw.top.getAlpha(), 0.01f);
        assertFalse("so it is not up", PhotoViewer.barsUp(vw.top));

        // a pull down the page while the bars are away: it must not give them an alpha they cannot show
        vw.host.onSwipe(300f);
        assertEquals("a GONE bar stays at no alpha", 0f, vw.top.getAlpha(), 0.01f);
        assertFalse("a GONE bar is not up, whatever the pull says", PhotoViewer.barsUp(vw.top));
        PhotoViewer.toggleBars(vw.top, vw.bottom);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
        assertEquals("so one tap brings them back", View.VISIBLE, vw.top.getVisibility());
        // and the pull that springs back leaves them fully up, not half transparent
        vw.host.onSwipe(500f);
        assertTrue("a bar that is up takes the pull's alpha: " + vw.top.getAlpha(), vw.top.getAlpha() < 0.5f);
        vw.host.onSwipe(0f);
        assertEquals("and springing back restores it", 1f, vw.top.getAlpha(), 0.01f);
        assertTrue("and they are up", PhotoViewer.barsUp(vw.top));
        assertEquals("with a full alpha", 1f, vw.top.getAlpha(), 0.01f);

        // and a tap in the middle of the fade: the older animation must not finish and put the bar away again
        PhotoViewer.toggleBars(vw.top, vw.bottom);                       // start putting them away
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(60));
        PhotoViewer.toggleBars(vw.top, vw.bottom);                       // and change his mind while it runs
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(600));
        assertEquals("a tap during the fade leaves the bars up", View.VISIBLE, vw.top.getVisibility());
        assertTrue("and up", PhotoViewer.barsUp(vw.top));
        assertEquals("at a full alpha", 1f, vw.top.getAlpha(), 0.01f);
    }
}
