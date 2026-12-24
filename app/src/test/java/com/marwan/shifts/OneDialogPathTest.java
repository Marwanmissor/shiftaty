package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Every dialog the app opens goes through Dlg (the third review, item 5).
 *
 * A dialog is its own window and the lock is a view inside the activity, so a dialog built straight from
 * AlertDialog.Builder is a dialog the lock cannot close: it sits on top of the cover with the roster behind it. Five
 * places still did, and the restore notice was shown before the gate had lifted.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class OneDialogPathTest {

    private static File src() {
        File f = new File("src/main/java/com/marwan/shifts");
        if (f.isDirectory()) return f;
        return new File("app/src/main/java/com/marwan/shifts");
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    @Test public void noDialogIsBuiltOutsideDlg() throws Exception {
        File dir = src();
        assertTrue("the sources are where the test expects them: " + dir.getAbsolutePath(), dir.isDirectory());
        StringBuilder offenders = new StringBuilder();
        for (File f : dir.listFiles()) {
            if (f == null || !f.getName().endsWith(".java") || f.getName().equals("Dlg.java")) continue;
            if (read(f).contains("new android.app.AlertDialog.Builder(")) offenders.append(f.getName()).append(' ');
        }
        assertTrue("a dialog built outside Dlg cannot be closed by the lock: " + offenders, offenders.length() == 0);
    }

    @Test public void theRestoreNoticeWaitsForTheGate() throws Exception {
        File f = new File(src(), "MainActivity.java");
        String s = read(f);
        int gate = s.indexOf("lock.afterUnlock(");
        int notice = s.indexOf("R.string.restore_interrupted");
        assertTrue("the gate is in onCreate", gate > 0);
        assertTrue("the notice is after the gate, inside it", notice > gate);
    }
}
