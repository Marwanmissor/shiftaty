package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * Reviewer item 4: the weekly folder backup runs when a week has passed and a folder is chosen, and a run that
 * fails is visible instead of silent.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class WeeklyBackupTest {

    /**
     * Nothing the receiver started may outlive the test that started it: the work is on its own thread, and a write
     * that lands after this class's own wipe is a row the next class reads and did not put there.
     */
    @org.junit.After public void drainTheReceiver() { Reminder.awaitLast(); }


    private Context c;
    private SharedPreferences sp;

    @Before public void fresh() {
        RosterDb.reset();
        Sync.OFF = true;
        c = RuntimeEnvironment.getApplication();
        sp = c.getSharedPreferences("shifts", Context.MODE_PRIVATE);
        sp.edit().clear().commit();
    }

    @Test public void aWeekMustPassAndAFolderMustBeChosen() {
        assertFalse("nothing is due on a fresh install", ExportLayer.autoBackupDue(sp));
        sp.edit().putBoolean("autoBackup", true).commit();
        assertFalse("a folder has to be chosen first", ExportLayer.autoBackupDue(sp));
        sp.edit().putString("backupTree", "content://x/tree/y").commit();
        assertTrue("with a folder and no run yet, it is due", ExportLayer.autoBackupDue(sp));
        sp.edit().putLong("lastAuto", System.currentTimeMillis() - 2L * 24 * 3600 * 1000).commit();
        assertFalse("two days after a run it is not due", ExportLayer.autoBackupDue(sp));
        sp.edit().putLong("lastAuto", System.currentTimeMillis() - 7L * 24 * 3600 * 1000).commit();
        assertTrue("seven days after a run it is due again", ExportLayer.autoBackupDue(sp));
    }

    @Test public void aRunThatCannotWriteDoesNotCountAsOne() {
        sp.edit().putBoolean("autoBackup", true).putString("backupTree", "content://nothing/here").commit();
        long before = sp.getLong("lastAuto", 0L);
        assertFalse("a write that cannot happen returns false", ExportLayer.writeAutoBackup(c, sp));
        assertEquals("and it is not recorded as a successful backup", before, sp.getLong("lastAuto", 0L));
    }

    @Test public void aFailedRunIsVisibleInANotification() throws Exception {
        sp.edit().putBoolean("autoBackup", true).putString("backupTree", "content://nothing/here")
                .putLong("lastAuto", System.currentTimeMillis() - 9L * 24 * 3600 * 1000).commit();
        Shadows.shadowOf((android.app.Application) c).grantPermissions("android.permission.POST_NOTIFICATIONS");
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        int before = Shadows.shadowOf(nm).size();
        new Reminder().onReceive(c, new Intent(c, Reminder.class).setAction(Reminder.ACT_DAILY));
        // the daily pass runs on its own thread
        for (int i = 0; i < 100 && Shadows.shadowOf(nm).size() == before; i++) Thread.sleep(50);
        assertTrue("the failure posted a notification", Shadows.shadowOf(nm).size() > before);
    }
}
