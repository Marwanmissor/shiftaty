package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Insets;
import android.view.View;
import android.view.WindowInsets;
import android.widget.LinearLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * A sheet's field has to stay above the keyboard. From targetSdk 35 the system ignores the resize flag for a window
 * that does not consume the keyboard's own inset, so the sheet reads it and pads itself.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SheetKeyboardInsetTest {

    @Test public void theSheetPadsItselfForTheKeyboard() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        LinearLayout box = a.dialogBox();
        android.app.AlertDialog d = a.styled(box);
        View sheet = d.getWindow().getDecorView();
        View scroll = box.getParent() instanceof View ? (View) box.getParent() : null;
        assertTrue("the sheet is built", d.isShowing() || scroll != null);
        WindowInsets in = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, 720))
                .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, 0, 0, 144))
                .build();
        int before = scroll.getPaddingBottom();
        scroll.dispatchApplyWindowInsets(in);
        assertEquals("the sheet carries the keyboard's height", 720, scroll.getPaddingBottom());
        assertTrue("which is more than it carried", scroll.getPaddingBottom() > before);
        d.dismiss();
    }
}
