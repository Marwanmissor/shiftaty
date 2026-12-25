package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;

/**
 * The lock closes the photo viewer through the path he closes it with.
 *
 * The viewer hides the tab bar when it opens and puts it back when it closes. The lock closed every dialog with a
 * bare dismiss(), which is not that path: the fragment still believed the window was up, so the tab bar stayed gone
 * behind the lock and after he unlocked (Gemini on b4f665b, 25 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PhotoLockCloseTest {

    @Test public void theLockClosesTheViewerAndTheTabBarComesBack() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        assertNotNull("the activity has a tab bar", a.tabBar);
        Bitmap bm = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888);
        PhotoFragment holder = PhotoFragment.of(a);
        holder.show(a, 0, "2026-12", new File(a.getCacheDir(), "photo.png"), bm, 1f);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertTrue("the viewer opened", ShadowDialog.getLatestDialog() != null);
        assertFalse("and it covers the tab bar", a.tabBar.getVisibility() == View.VISIBLE);

        Dlg.dismissAll();   // what the lock does before it puts its cover up
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();

        assertTrue("the tab bar is back once the viewer is closed", a.tabBar.getVisibility() == View.VISIBLE);
        assertTrue("and the photo was handed back", bm.isRecycled());
        assertFalse("nothing of the viewer comes back after the unlock", holder.open);
    }
}
