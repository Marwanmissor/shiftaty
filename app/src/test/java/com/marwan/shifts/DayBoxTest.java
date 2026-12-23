package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import android.widget.EditText;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * The day-of-month box: the cycle's start day, which is the only one left now that the wishes reminder is gone. A day
 * outside 1..28 is refused on the field and the saved day does not move; a good day is written once, when he is done
 * with the box, not on every keystroke.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class DayBoxTest {

    private MainActivity a;

    private MainActivity app() {
        if (a == null) {
            a = Robolectric.buildActivity(MainActivity.class).setup().get();
            a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى").apply();
            a.hidsC = null;
        }
        return a;
    }

    @Test public void aDayOutsideTheMonthIsRefused() {
        MainActivity a = app();
        a.sp.edit().putInt("startday", 5).apply();
        a.settings = null;
        a.openSettings();
        EditText e = a.field("", true);
        e.setText("40");
        a.settings.saveDay(e);
        assertEquals("the saved day did not move", 5, a.sp.getInt("startday", 0));
        assertNotNull("the box says why", e.getError());
    }

    @Test public void aWordIsRefusedToo() {
        MainActivity a = app();
        a.sp.edit().putInt("startday", 5).apply();
        a.settings = null;
        a.openSettings();
        EditText e = a.field("", true);
        e.setText("يوم");
        a.settings.saveDay(e);
        assertEquals("the saved day did not move", 5, a.sp.getInt("startday", 0));
        assertNotNull(e.getError());
    }

    @Test public void aGoodDayIsSaved() {
        MainActivity a = app();
        a.settings = null;
        a.openSettings();
        EditText e = a.field("", true);
        e.setText("٢٨");
        a.settings.saveDay(e);
        assertEquals("Arabic-Indic digits are read as the number", 28, a.sp.getInt("startday", 0));
        assertNull(e.getError());
    }
}
