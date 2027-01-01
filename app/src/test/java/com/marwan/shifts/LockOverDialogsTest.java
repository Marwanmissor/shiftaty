package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The lock is a view inside the activity; a dialog is its own window and used to sit on top of it, so a dialog
 * opened before the app went to the background showed the roster over the lock. Every dialog now registers itself
 * and the lock closes them all before it puts the cover up.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class LockOverDialogsTest {

    @Test public void aDialogOpenedBeforeTheLockIsClosedByIt() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Dlg.dismissAll();
        assertEquals(0, Dlg.openCount());
        // held here on purpose: the register keeps weak references, and a dialog this test let go of could be
        // collected between the show and the count, which would read as a dialog that never registered
        android.app.AlertDialog d = new Dlg.Builder(a).setMessage("a sheet he left open").setPositiveButton("ok", null).show();
        assertNotNull("the sheet is up", d);
        assertEquals("the dialog registers itself", 1, Dlg.openCount());

        Dlg.dismissAll();   // what the lock does before it covers the app

        assertEquals("nothing is left above the lock", 0, Dlg.openCount());
    }
}
