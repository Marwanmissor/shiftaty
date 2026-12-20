package com.marwan.shifts;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.File;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The team table carried a logo column that nothing ever wrote: every team was added with no logo, no code stored a
 * file for one, and a team delete had nothing to remove. Dropping it means a downgrade cannot bring a logo back,
 * because there is no column to hold one. This opens a version 1 database with a value in that column and proves the
 * upgrade keeps the teams and loses the column.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class TeamLogoDropTest {

    static Context context() {
        Context c = RuntimeEnvironment.getApplication();
        c.deleteDatabase(TeamStore.DB_NAME);
        return c;
    }

    static SQLiteDatabase versionOne(Context c) {
        File f = c.getDatabasePath(TeamStore.DB_NAME);
        File dir = f.getParentFile();
        if (dir != null) dir.mkdirs();
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(f, null);
        db.execSQL("CREATE TABLE team (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, logo TEXT)");
        db.execSQL("INSERT INTO team (name, logo) VALUES ('فريق أ', 'team/logo_1.png')");
        db.execSQL("INSERT INTO team (name, logo) VALUES ('فريق ب', NULL)");
        // the rest of the version 1 schema, so the upgraded store is the one a real phone has
        db.execSQL("CREATE TABLE staff (id INTEGER PRIMARY KEY AUTOINCREMENT, team INTEGER NOT NULL, "
                + "name TEXT NOT NULL, role TEXT, maxShifts INTEGER NOT NULL DEFAULT 0, "
                + "active INTEGER NOT NULL DEFAULT 1, ord INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE cell (team INTEGER NOT NULL, staff INTEGER NOT NULL, date TEXT NOT NULL, "
                + "code TEXT NOT NULL, PRIMARY KEY(team, staff, date, code))");
        db.execSQL("CREATE INDEX cell_month ON cell(team, date)");
        db.execSQL("CREATE TABLE need (team INTEGER NOT NULL, code TEXT NOT NULL, count INTEGER NOT NULL, "
                + "PRIMARY KEY(team, code))");
        db.setVersion(1);
        return db;
    }

    @Test public void theUpgradeKeepsTheTeamsAndDropsTheColumn() {
        Context c = context();
        versionOne(c).close();

        TeamStore s = new TeamStore(c);
        List<TeamStore.Team> teams = s.teams();
        assertEquals("both teams survive the rebuild", 2, teams.size());
        assertEquals("فريق أ", teams.get(0).name);
        assertEquals("فريق ب", teams.get(1).name);
        assertEquals("and the ids are the ones they had", 1, teams.get(0).id);

        boolean logoColumn = false;
        Cursor cur = s.getReadableDatabase().rawQuery("PRAGMA table_info(team)", null);
        try {
            while (cur.moveToNext()) if ("logo".equals(cur.getString(1))) logoColumn = true;
        } finally {
            cur.close();
        }
        assertFalse("the logo column is gone", logoColumn);
    }

    @Test public void aTeamCanStillBeAddedAndDeletedAfterTheRebuild() {
        Context c = context();
        versionOne(c).close();
        TeamStore s = new TeamStore(c);
        long id = s.addTeam("فريق ج");
        assertTrue(id > 0);
        assertEquals(3, s.teams().size());
        s.deleteTeam(id);
        assertEquals(2, s.teams().size());
    }

    /**
     * The removed logo feature left filesDir/team/logo_<id>.png on the phone. Nothing reads them any more, and at
     * the head there was no deletion path at all, so anyone who picked a logo carried an orphan forever.
     */
    @Test public void theOrphanedLogoFilesAreDeletedOnce() throws Exception {
        Context c = context();
        java.io.File dir = new java.io.File(c.getFilesDir(), "team");
        dir.mkdirs();
        java.io.File logo = new java.io.File(dir, "logo_3.png");
        java.io.FileOutputStream o = new java.io.FileOutputStream(logo);
        o.write(new byte[]{1, 2, 3});
        o.close();
        java.io.File keep = new java.io.File(dir, "notes.txt");
        java.io.FileOutputStream o2 = new java.io.FileOutputStream(keep);
        o2.write(new byte[]{4});
        o2.close();

        TeamStore.cleanLegacyLogos(c);
        assertFalse("the orphaned picture is gone", logo.exists());
        assertTrue("anything else in the folder is left alone", keep.exists());

        // a second start must not walk again, and must not delete a file that appeared afterwards
        java.io.File again = new java.io.File(dir, "logo_4.png");
        java.io.FileOutputStream o3 = new java.io.FileOutputStream(again);
        o3.write(new byte[]{5});
        o3.close();
        TeamStore.cleanLegacyLogos(c);
        assertTrue("the cleanup runs once", again.exists());
    }
}
