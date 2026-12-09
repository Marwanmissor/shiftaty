package com.marwan.shifts;

import android.os.Bundle;
import java.util.Calendar;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

/**
 * A rotation with the day sheet open used to throw the sheet and the shift he had picked away: the app saved the
 * tab and the page but nothing about the dialog. This is the case that lost work.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class RotationDialogTest {

    @Test public void theDaySheetComesBackAfterARotation() {
        Sync.OFF = true;
        ActivityController<MainActivity> ctl = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = ctl.get();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        Calendar day = a.today();
        a.dayDialog(day);
        assertEquals("the sheet records that it is open", MainActivity.key(day), a.openDayKey);
        a.selKind = 1;
        a.selHosp = 1;
        Bundle b = new Bundle();
        a.onSaveInstanceState(b);
        assertEquals(MainActivity.key(day), b.getString("openDay"));
        assertEquals(1, b.getInt("openDayKind", -1));
        assertEquals(1, b.getInt("openDayHosp", 0));

        ctl.recreate();
        MainActivity a2 = ctl.get();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        assertEquals("the sheet is open again on the same day", MainActivity.key(day), a2.openDayKey);
        assertEquals("on the same shift", 1, a2.selKind);
        assertEquals("at the same hospital", 1, a2.selHosp);
    }
}
