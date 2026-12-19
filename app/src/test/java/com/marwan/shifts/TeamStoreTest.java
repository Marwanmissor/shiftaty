package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class TeamStoreTest {

    private TeamStore db;
    private long team;
    private long a;
    private long b;

    @Before
    public void setUp() {
        Context ctx = RuntimeEnvironment.getApplication();
        db = new TeamStore(ctx);
        team = db.addTeam("فريق ١", "");
        a = db.addStaff(team, "موظف ١", "", 5);
        b = db.addStaff(team, "موظف ٢", "", 5);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test public void applyThenItsInverseReturnsTheSameMonth() {
        db.apply(team, Arrays.asList(new TeamStore.Change(a, "2026-03-02", "D", true)));
        Map<Long, Map<String, java.util.Set<String>>> before = db.month(team, "202603");

        List<TeamStore.Change> changes = Arrays.asList(
                new TeamStore.Change(a, "2026-03-03", "N", true),
                new TeamStore.Change(b, "2026-03-02", "D", true),
                new TeamStore.Change(a, "2026-03-02", "D", false),
                new TeamStore.Change(a, "2026-03-02", "D", true));

        List<TeamStore.Change> inverse = db.apply(team, changes);
        assertFalse(db.month(team, "202603").equals(before));

        db.apply(team, inverse);
        assertEquals(before, db.month(team, "202603"));
    }

    @Test public void addingAnExistingCellIsNoOpAndNotInverted() {
        db.apply(team, Arrays.asList(new TeamStore.Change(a, "2026-03-02", "D", true)));
        List<TeamStore.Change> inverse = db.apply(team,
                Arrays.asList(new TeamStore.Change(a, "2026-03-02", "D", true)));
        assertTrue(inverse.isEmpty());
    }

    @Test public void monthIncludesThePreviousMonthsLastDayForTheRestRule() {
        db.apply(team, Arrays.asList(new TeamStore.Change(a, "2026-02-28", "N", true)));
        Map<Long, Map<String, java.util.Set<String>>> m = db.month(team, "202603");
        assertTrue(m.get(a).get("2026-02-28").contains("N"));
    }

    @Test public void deactivatedStaffStayListedButInactive() {
        db.setActive(b, false);
        List<TeamStore.Staff> staff = db.staff(team);
        assertEquals(2, staff.size());
        assertFalse(staff.get(1).active);
    }

    @Test public void needsSetAndRemove() {
        db.setNeed(team, "N", 2);
        assertEquals(2, (int) db.needs(team).get("N"));
        db.setNeed(team, "N", 0);
        assertFalse(db.needs(team).containsKey("N"));
    }

    @Test public void deletingATeamRemovesItsStaffAndCells() {
        db.apply(team, Arrays.asList(new TeamStore.Change(a, "2026-03-02", "D", true)));
        db.deleteTeam(team);
        assertEquals(0, db.staff(team).size());
        assertTrue(db.month(team, "202603").isEmpty());
    }
}
