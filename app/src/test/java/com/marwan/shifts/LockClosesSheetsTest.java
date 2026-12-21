package com.marwan.shifts;

import android.content.Context;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The lock is a view inside the activity and a dialog is a window above it, so every dialog has to be known to Dlg
 * or it sits on top of the cover and shows the roster he just locked. The bottom sheets (UiKit.styled,
 * UiKit.styledZoom) and the photo viewer build their own Dialog and never passed through Dlg.Builder, so they were
 * exactly that hole.
 *
 * This drives Dlg itself: a dialog that reports itself open must be dismissed by dismissAll. A real dialog window is
 * not attached in this harness, so isShowing() is false for one and the register prunes it; the stub below is the
 * only way to hold Dlg to its own contract here.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LockClosesSheetsTest {

    static final class Open extends android.app.Dialog {
        boolean dismissed;
        Open(Context c) { super(c); }
        @Override public boolean isShowing() { return !dismissed; }
        @Override public void dismiss() { dismissed = true; }
    }

    @Test public void everyDialogKindIsClosedByTheLock() {
        Dlg.dismissAll();
        Open sheet = Dlg.track(new Open(RuntimeEnvironment.getApplication()));
        assertEquals("the sheet is known to the lock", 1, Dlg.openCount());
        Dlg.dismissAll();
        assertTrue("and the lock closes it", sheet.dismissed);
        assertEquals(0, Dlg.openCount());
    }
}
