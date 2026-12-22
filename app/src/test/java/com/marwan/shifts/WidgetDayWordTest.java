package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * A day with no working shift on the home-screen widget. It said «أوف» for a blank day, a leave day and an absence
 * alike, and a blank day is a day he has not recorded: the widget was making a statement he never made.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetDayWordTest {

    /** The words come from the resources, so the app has to be up before they are read. */
    @org.junit.Before public void open() {
        Sync.OFF = true;
        org.robolectric.Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private static List<int[]> of(int[]... rows) {
        return new ArrayList<>(Arrays.asList(rows));
    }

    @Test public void aBlankDaySaysNothing() {
        assertEquals("a day he has not recorded says nothing", "", ShiftWidget.emptyDayWord(of()));
        assertEquals("", ShiftWidget.emptyDayWord(null));
    }

    @Test public void aLeaveDaySaysLeave() {
        assertEquals("إجازة", ShiftWidget.emptyDayWord(of(new int[]{0, 0, ShiftStore.ST_LEAVE, -1})));
    }

    @Test public void anAbsentDaySaysAbsence() {
        assertEquals("غياب", ShiftWidget.emptyDayWord(of(new int[]{0, 0, ShiftStore.ST_ABSENT, -1})));
    }

    @Test public void anOffDaySaysOff() {
        assertEquals("أوف", ShiftWidget.emptyDayWord(of(new int[]{3, 0, 0, -1})));
    }
}
