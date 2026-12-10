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
 * A rotation with a sheet open used to throw the sheet and the shift he had picked away: the activity saved a few
 * keys and rebuilt the sheet by hand, and everything else in it (the target's numbers, every other dialog) died
 * with the activity. The sheets are fragments now, so the framework itself rebuilds them.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class RotationDialogTest {

    static void idle() { Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2)); }

    static SheetFragment sheet(MainActivity a) {
        return (SheetFragment) a.getFragmentManager().findFragmentByTag(SheetFragment.TAG);
    }

    @Test public void theDaySheetComesBackAfterARotation() {
        Sync.OFF = true;
        ActivityController<MainActivity> ctl = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = ctl.get();
        idle();
        Calendar day = a.today();
        a.dayDialog(day);
        idle();
        SheetFragment f = sheet(a);
        assertNotNull("the day sheet is hosted by a fragment", f);
        assertTrue("and it is the day sheet", f.isDay());
        assertNotNull("with a dialog on screen", f.getDialog());
        assertTrue("which is showing", f.getDialog().isShowing());
        assertEquals("the sheet records that it is open", MainActivity.key(day), a.openDayKey);

        a.selKind = 1;
        a.selHosp = 1;
        ctl.recreate();
        MainActivity a2 = ctl.get();
        idle();
        SheetFragment f2 = sheet(a2);
        assertNotNull("the sheet came back with the activity", f2);
        assertTrue("still on screen", f2.getDialog() != null && f2.getDialog().isShowing());
        assertTrue("still the day sheet", f2.isDay());
        assertEquals("on the same day", MainActivity.key(day), a2.openDayKey);
        assertEquals("on the same shift", 1, a2.selKind);
        assertEquals("at the same hospital", 1, a2.selHosp);
    }

    @Test public void closingTheDaySheetLeavesNothingOpen() {
        Sync.OFF = true;
        ActivityController<MainActivity> ctl = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = ctl.get();
        idle();
        a.dayDialog(a.today());
        idle();
        SheetFragment f = sheet(a);
        assertNotNull(f);
        f.getDialog().dismiss();
        idle();
        assertNull("the sheet is gone", sheet(a));
        assertNull("and the app knows nothing is open", a.openDayKey);
    }

    /** The save can be asked for when the activity is already detached: the sheet keeps its own copy for that. */
    @Test public void aSaveAfterTheActivityIsGoneStillCarriesTheSheet() {
        Sync.OFF = true;
        ActivityController<MainActivity> ctl = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = ctl.get();
        idle();
        a.dayDialog(a.today());
        idle();
        SheetFragment f = sheet(a);
        assertNotNull(f);
        int kind = a.selKind, hosp = a.selHosp;
        ctl.pause().stop().destroy();
        Bundle b = new Bundle();
        f.onSaveInstanceState(b);
        assertEquals("the shift is still saved", kind, b.getInt(SheetFragment.A_SELKIND, -99));
        assertEquals("and the hospital", hosp, b.getInt(SheetFragment.A_SELHOSP, -99));
    }

    /** The same for the numbers he typed: the fields are kept, so the save does not need the activity. */
    @Test public void aTypedTargetIsSavedAfterTheActivityIsGone() {
        Sync.OFF = true;
        ActivityController<MainActivity> ctl = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = ctl.get();
        idle();
        a.targetDialog(0);
        idle();
        SheetFragment f = sheet(a);
        assertNotNull(f);
        a.targetShiftsField.setText("7");
        idle();
        String typed = a.targetShiftsField.getText().toString();
        ctl.pause().stop().destroy();
        Bundle b = new Bundle();
        f.onSaveInstanceState(b);
        assertEquals("the number he typed is still saved", typed, b.getString(SheetFragment.A_TYPED_SHIFTS));
    }

    /** A save that lands before the fields are built carries the text the state before it held, not a blank. */
    @Test public void aSaveBeforeTheFieldsExistKeepsTheTextTheStateHeld() {
        Sync.OFF = true;
        ActivityController<MainActivity> ctl = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = ctl.get();
        idle();
        a.targetDialog(0);
        idle();
        SheetFragment f = sheet(a);
        assertNotNull(f);
        a.targetShiftsField.setText("7");
        idle();
        Bundle first = new Bundle();
        f.onSaveInstanceState(first);
        String typed = first.getString(SheetFragment.A_TYPED_SHIFTS);
        assertNotNull("the first save carries the number", typed);
        // the next save lands before anything is built on this path: neither the fields nor the activity's
        f.shiftsField = null; f.hoursField = null;
        a.targetShiftsField = null; a.targetHoursField = null;
        Bundle second = new Bundle();
        f.onSaveInstanceState(second);
        assertEquals("the number survives it", typed, second.getString(SheetFragment.A_TYPED_SHIFTS));
    }

    @Test public void theTargetSheetComesBackWithWhatHeTyped() {
        Sync.OFF = true;
        ActivityController<MainActivity> ctl = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a = ctl.get();
        idle();
        a.targetDialog(0);
        idle();
        SheetFragment f = sheet(a);
        assertNotNull("the target is hosted by a fragment", f);
        assertFalse("and it is not the day sheet", f.isDay());
        assertTrue(f.getDialog().isShowing());
        assertNotNull("its shift field exists", a.targetShiftsField);
        a.targetShiftsField.setText("7");
        idle();
        String typedShifts = a.targetShiftsField.getText().toString();
        String typedHours = a.targetHoursField.getText().toString();
        assertEquals("the typed count fills the hours field", 84, Extras.parseNum(typedHours), 0.001);

        ctl.recreate();
        MainActivity a2 = ctl.get();
        idle();
        SheetFragment f2 = sheet(a2);
        assertNotNull("the target came back with the activity", f2);
        assertTrue("still on screen", f2.getDialog() != null && f2.getDialog().isShowing());
        assertFalse("still the target", f2.isDay());
        assertEquals("with the number he had typed", typedShifts, a2.targetShiftsField.getText().toString());
        assertEquals("and the hours worked out from it", typedHours, a2.targetHoursField.getText().toString());
    }
}
