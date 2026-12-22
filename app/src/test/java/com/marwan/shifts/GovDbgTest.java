package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.FileWriter;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class GovDbgTest {
    @Test public void dbg() throws Exception {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0,1").putString("h0", "النور").putInt("htu_0", 12)
                .putString("h1", "الجوي").putInt("htu_1", 12).putInt("travelgap", 45).commit();
        a.hidsC = null;
        String k = a.key(a.today());
        StringBuilder sb = new StringBuilder();
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        sb.append("after first: ").append(dump(a.shiftsOn(k))).append("\n");
        l = a.shiftsOn(k);
        a.putShift(k, l, 0, 1);
        a.saveShifts(k, l);
        sb.append("after second: ").append(dump(a.shiftsOn(k))).append("\n");
        sb.append("allShiftsOn: ").append(dump(a.allShiftsOn(k))).append("\n");
        sb.append("clashes: ").append(a.clashesOn(k).size()).append("\n");
        sb.append("rosters hr0=").append(a.sp.getInt("hr0", -1)).append(" hr1=").append(a.sp.getInt("hr1", -1))
          .append(" roster=").append(a.sp.getInt("roster", -1)).append("\n");
        sb.append("START_MIN ").append(java.util.Arrays.toString(ShiftStore.START_MIN)).append(" END_MIN ")
          .append(java.util.Arrays.toString(ShiftStore.END_MIN)).append("\n");
        FileWriter w = new FileWriter("/tmp/govdbg.txt"); w.write(sb.toString()); w.close();
    }

    private static String dump(List<int[]> l) {
        StringBuilder sb = new StringBuilder();
        for (int[] x : l) sb.append(java.util.Arrays.toString(x)).append(' ');
        return sb.toString();
    }
}
