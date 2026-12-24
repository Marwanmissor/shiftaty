package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * A one-roster backup can be read back by the build that wrote it (reviewer M10).
 *
 * A file that carries less than the whole app is stamped with the scope format, and the reader refused anything past
 * the old format number, so the app wrote files it then refused to restore. No button makes one today; the reader is
 * fixed first, so the button has something to land on.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class OneRosterBackupReadsTest {

    private Context c;

    @Before public void fresh() {
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        c = RuntimeEnvironment.getApplication();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0,1")
                .putString("h0", "النور").putInt("htu_0", 12).putInt("hr0", 1)
                .putString("h1", "الجوي").putInt("htu_1", 12).putInt("hr1", 2)
                .commit();
        a.hidsC = null;
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        a.putShift(k, l, 0, 0);
        a.saveShifts(k, l);
        l = a.shiftsOn(k);
        a.putShift(k, l, 0, 1);
        a.saveShifts(k, l);
    }

    private static JSONObject read(String text) throws Exception {
        return (JSONObject) RosterPhoto.readStream(RuntimeEnvironment.getApplication(),
                new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }

    @Test public void aFileForOneRosterReadsBack() throws Exception {
        String text = ExportLayer.backupJson(c, new BackupScope(false, 1, true));
        assertEquals("the writer stamps it as the scope format", BackupScope.FORMAT,
                new JSONObject(text).getInt("v"));
        JSONObject data = read(text);
        assertNotNull("the file reads", data);
        assertTrue("and it still says what it carries", data.has("_scope"));
        BackupScope back = BackupScope.fromFile(data);
        assertNotNull("read as one roster", back);
        assertEquals("roster one", 1, back.roster);
        assertFalse("and not every roster", back.allRosters);
    }

    @Test public void aShiftsOnlyFileReadsBackToo() throws Exception {
        String text = ExportLayer.backupJson(c, new BackupScope(true, 1, false));
        JSONObject data = read(text);
        assertNotNull("the file reads", data);
        assertFalse("with no settings in it", BackupScope.fromFile(data).settings);
    }

    @Test public void aFormatThisBuildDoesNotKnowIsStillRefused() throws Exception {
        JSONObject file = new JSONObject(ExportLayer.backupJson(c, BackupScope.all()));
        file.put("v", BackupScope.FORMAT + 1);
        try {
            read(file.toString());
            fail("a newer format is refused, not half read");
        } catch (IOException expected) { /* as it should be */ }
    }
}
