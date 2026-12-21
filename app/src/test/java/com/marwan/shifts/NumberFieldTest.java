package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.os.Looper;
import android.widget.EditText;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.time.Duration;

/**
 * Every numeric field refuses letters, however they arrive, says why, and keeps what he had already typed.
 * The input type alone only shapes the keyboard, so a paste used to walk straight past it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class NumberFieldTest {

    static void idle() { Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200)); }

    @Test public void aSettingsFieldKeepsItsNumberAndRefusesLetters() {
        MainActivity a = ShotTest.open("ar", 0);
        EditText e = a.field("12", true);
        e.setText("12abc");
        idle();
        assertEquals("the number he typed is still there", "12", e.getText().toString());
        assertNotNull("and the field says why", e.getError());
    }

    @Test public void aPastedWordIsRefusedWhole() {
        MainActivity a = ShotTest.open("ar", 0);
        EditText e = a.field("", true);
        e.setText("حاجة");
        idle();
        assertEquals("nothing of a pasted word lands in a number field", "", e.getText().toString());
        assertNotNull(e.getError());
    }

    @Test public void aHalfShiftStillTypes() {
        MainActivity a = ShotTest.open("ar", 0);
        // a half shift belongs in a fraction field; a whole-number field drops the mark on purpose
        EditText e = a.fieldFrac("");
        e.setText("8.5");
        idle();
        assertEquals("a half shift is a number, not a letter", "8.5", e.getText().toString());
        e.setText("8,5");
        idle();
        assertEquals("and the Arabic decimal mark too", "8,5", e.getText().toString());
    }
}
