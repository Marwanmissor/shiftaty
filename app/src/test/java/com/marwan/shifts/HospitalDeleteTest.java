package com.marwan.shifts;

import android.content.SharedPreferences;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * A hospital delete touches three places: the hospital list and its settings in preferences, its shifts in the
 * database, and its photos on disk. A crash between them used to leave a hospital half deleted. The id is now
 * written down before the first removal and cleared after the last, and the next launch finishes the job.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class HospitalDeleteTest {

    private MainActivity open() { return Robolectric.buildActivity(MainActivity.class).setup().get(); }

    @Test public void aFinishedDeleteLeavesNothingBehindAndNoPendingMark() {
        MainActivity a = open();
        SharedPreferences sp = a.sp;
        int hid = a.freeHid();
        // the roster setting is an int in the app (DataLayer writes putInt), so the fixture writes one too: a String
        // here only passed because nothing read it, and the delete now reads it to see whether another roster holds it
        sp.edit().putString("hids", "0,1").putInt("hr" + hid, 1)
          .putString("hfilt", "01" + ShiftStore.idChar(hid)).apply();
        a.deleteHospital(hid);
        assertFalse("the hospital is out of the list", sp.getString("hids", "").contains("" + ShiftStore.idChar(hid)));
        assertNull("its roster setting is gone", sp.getString("hr" + hid, null));
        assertFalse("its filter is gone", sp.getString("hfilt", "").contains("" + ShiftStore.idChar(hid)));
        assertEquals("no pending delete is left behind", "", sp.getString(DataLayer.K_PENDING_DEL, ""));
    }

    @Test public void aDeleteCutOffHalfWayIsFinishedOnTheNextStart() {
        MainActivity a = open();
        SharedPreferences sp = a.sp;
        sp.edit().putString("hids", "0,1").putString("hr2", "1").putString("hk2", "x")
          .putString(DataLayer.K_PENDING_DEL, ",2,").apply();
        DataLayer.deletesChecked = false;
        a.finishPendingDeletes();
        assertNull("the interrupted hospital's settings are removed", sp.getString("hr2", null));
        assertNull(sp.getString("hk2", null));
        assertEquals("the mark is cleared once the work is done", "", sp.getString(DataLayer.K_PENDING_DEL, ""));
        List<Integer> all = a.allHids();
        assertFalse("and the hospital is not in the list", all.contains(2));
    }
}
