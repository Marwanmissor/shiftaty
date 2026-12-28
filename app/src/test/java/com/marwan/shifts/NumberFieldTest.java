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

    /**
     * The way a finger types: one character at a time, through the filter, into a field built the way the screens
     * build it. A letter at the end must not change the number.
     *
     * The filter recorded the characters being inserted rather than the value the field would hold, so the reject
     * path put the last digit back in instead of inserting nothing: "12" then "a" read "122" (Gemini on 03c92bb,
     * 26 December).
     */
    @Test public void aLetterTypedAtTheEndLeavesTheNumberAlone() {
        MainActivity a = ShotTest.open("ar", 0);
        EditText e = a.field("", true);
        e.getText().append('1');
        e.getText().append('2');
        assertEquals("the number as typed", "12", e.getText().toString());
        e.getText().insert(e.getText().length(), "a");
        idle();
        assertEquals("the letter is refused, not turned into a digit", "12", e.getText().toString());
        assertNotNull("and the field says why", e.getError());
    }

    /** And in the middle: the digits on both sides stay where they were, and nothing is inserted twice. */
    @Test public void aLetterTypedInTheMiddleLeavesTheDigitsAlone() {
        MainActivity a = ShotTest.open("ar", 0);
        EditText e = a.field("", true);
        for (char ch : new char[]{'1', '2', '3'}) e.getText().append(ch);
        e.getText().insert(1, "x");
        idle();
        assertEquals("nothing was duplicated at the insertion point", "123", e.getText().toString());
    }

    /** A number typed in one go is kept whole, so the reject above cannot be passing by emptying the field. */
    @Test public void aTypedNumberIsKeptWhole() {
        MainActivity a = ShotTest.open("ar", 0);
        EditText e = a.field("", true);
        for (char ch : new char[]{'1', '7', '0'}) e.getText().append(ch);
        e.getText().append('a');
        idle();
        assertEquals("the whole number survives the letter after it", "170", e.getText().toString());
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
