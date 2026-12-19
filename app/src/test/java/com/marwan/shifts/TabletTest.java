package com.marwan.shifts;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The width of a dialog on a wide screen. The app keeps its content in a readable column (840 dp) and lets the rest
 * of a tablet be margin; the dialogs and sheets ignored that and stretched across the whole display, which turned
 * every line of Arabic in them into a long thin band. These fail on the build before this one.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class TabletTest {

    static final String TABLET = "ar-w1280dp-h800dp-land-xhdpi";
    static final String PHONE = "ar-w411dp-h891dp-xxhdpi";

    @Test public void aTabletDialogKeepsTheAppsOwnColumn() throws Exception {
        MainActivity a = ShotTest.openQ(TABLET, 1, true);
        int column = a.dp(840);
        assertTrue("a tablet is wider than the column, or this proves nothing",
                a.getResources().getDisplayMetrics().widthPixels > column);
        int w = a.dialogWidth(0.94f);
        assertTrue("the sheet must not stretch past the app's column: " + w + " > " + column, w <= column);
        assertTrue("and it must still be a sheet, not a stamp: " + w, w >= column * 0.95f);
    }

    @Test public void aRealDialogWindowTakesThatWidth() throws Exception {
        MainActivity a = ShotTest.openQ(TABLET, 1, true);
        AlertDialog d = a.styled(new SettingsScreen(a).aboutView());
        d.show();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400));
        int got = d.getWindow().getAttributes().width;
        assertTrue("the dialog's own window must take the capped width: " + got, got <= a.dp(840));
        d.dismiss();

        // no render here on purpose: the harness draws a dialog window blank and draws the activity blank at tablet
        // qualifiers, so a picture would prove nothing. The window width above is the evidence.
    }

    @Test public void aPhoneKeepsItsShareOfTheGlass() throws Exception {
        MainActivity a = ShotTest.openQ(PHONE, 1, true);
        int screen = a.getResources().getDisplayMetrics().widthPixels;
        assertEquals("on a phone the sheet is the same share it always was",
                (int) (screen * 0.94f), a.dialogWidth(0.94f));
    }
}
