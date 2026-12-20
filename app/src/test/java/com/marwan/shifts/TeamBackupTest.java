package com.marwan.shifts;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The team travels in the personal backup when the switch is on, and comes back unchanged: the same team, the same
 * people, and the same month on their grid. With the switch off nothing of the team is in the file.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class TeamBackupTest {

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور").putInt("htu_0", 12).commit();
        a.hidsC = null;
    }

    private long seedTeam() {
        TeamStore ts = new TeamStore(a);
        long team = ts.addTeam("فريق أ");
        long st = ts.addStaff(team, "مروان", "دكتور", 20);
        ts.apply(team, Collections.singletonList(new TeamStore.Change(st, "2026-12-05", "D", true)));
        return team;
    }

    @Test public void theTeamIsInTheBackupWhenTheSwitchIsOnAndComesBackUnchanged() throws Exception {
        a.sp.edit().putBoolean("teamInBackup", true).apply();
        long team = seedTeam();
        String doc = ExportLayer.backupJson(a);
        assertTrue("the team is in the document", new JSONObject(doc).has("team"));

        // the phone loses the team, then restores the file
        new TeamStore(a).restore(new JSONObject());
        assertEquals("the team is gone before the restore", 0, new TeamStore(a).teams().size());
        new TeamStore(a).restore(new JSONObject(doc).getJSONObject("team"));

        TeamStore after = new TeamStore(a);
        List<TeamStore.Team> teams = after.teams();
        assertEquals("one team comes back", 1, teams.size());
        assertEquals("with its name", "فريق أ", teams.get(0).name);
        assertEquals("and its own id", team, teams.get(0).id);
        List<TeamStore.Staff> staff = after.staff(team);
        assertEquals("its people come back", 1, staff.size());
        assertEquals("مروان", staff.get(0).name);
        Map<String, Set<String>> day = after.month(team, "202612").get(staff.get(0).id);
        assertTrue("and the month on the grid", day != null && day.get("2026-12-05").contains("D"));
    }

    @Test public void theTeamStaysOutOfTheBackupWhenTheSwitchIsOff() throws Exception {
        a.sp.edit().putBoolean("teamInBackup", false).apply();
        seedTeam();
        String doc = ExportLayer.backupJson(a);
        assertFalse("nothing of the team is in the document", new JSONObject(doc).has("team"));
    }
}
