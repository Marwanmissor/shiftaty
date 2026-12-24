package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * A lead is a list now, not a value (his words, 22 Dec): twelve hours, then eight, then six, all for the same shift,
 * one to four of them, longest first. The alarm's name carries the position in that list, never the lead, so adding a
 * second alert does not rename the first one's alarm.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class LeadListTest {

    private android.content.SharedPreferences sp() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("shifts", android.content.Context.MODE_PRIVATE);
    }

    @Test public void aPhoneWithBothOldSwitchesGetsTwoAlerts() {
        sp().edit().clear().putBoolean("remindPre", true).putBoolean("remind1h", true).commit();
        assertArrayEquals("nothing disappears any more: twelve hours and the hour before",
                new int[]{720, 60}, Reminder.a_leadList(sp()));
    }

    @Test public void aPhoneWithOneLeadKeepsExactlyOne() {
        sp().edit().clear().putInt("leadMin", 720).commit();
        assertArrayEquals(new int[]{720}, Reminder.a_leadList(sp()));
    }

    @Test public void noAlertIsAnEmptyList() {
        sp().edit().clear().putInt("leadMin", -1).commit();
        assertEquals("the receiver asks this before it speaks", 0, Reminder.a_leadList(sp()).length);
    }

    @Test public void theListIsLongestFirstAndNeverMoreThanThree() {
        sp().edit().clear().commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.setLeadList(new int[]{60, 720, 480, 180});
        assertArrayEquals("three at most, and the three kept are the longest", new int[]{720, 480, 180}, a.leadList());
        a.setLeadList(new int[]{360, 360, 60});
        assertArrayEquals("a repeated lead is one alert", new int[]{360, 60}, a.leadList());
    }

    @Test public void theOldestLeadIsWhatLeadMinHolds() {
        sp().edit().clear().commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.setLeadList(new int[]{360, 720});
        assertEquals("an older reader of leadMin still agrees with the list", 720, a.leadMin());
        assertEquals(720, sp().getInt("leadMin", -1));
    }

    @Test public void thePositionIsPartOfTheAlarmsName() {
        assertEquals(Reminder.preCode(259200000L, 1, 2, 0), Reminder.preCode(259200000L, 1, 2, 0));
        assertNotEquals("the second alert of a shift is its own alarm", Reminder.preCode(259200000L, 1, 2, 0), Reminder.preCode(259200000L, 1, 2, 1));
        assertNotEquals("and it never shares a code with another shift", Reminder.preCode(259200000L, 1, 2, 1), Reminder.preCode(259200000L, 2, 1, 1));
    }

    @Test public void anExactDuplicateIsNotAnAlert() {
        sp().edit().clear().commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.setLeadList(new int[]{720});
        assertTrue("the same lead is already there", DataLayer.hasLead(a.leadList(), 720));
        assertTrue("and a lead five minutes away is close to it", DataLayer.nearLead(a.leadList(), 725));
        assertTrue("an hour is still close", DataLayer.nearLead(a.leadList(), 780));
        assertTrue("and so is an hour the other way", DataLayer.nearLead(a.leadList(), 660));
        org.junit.Assert.assertFalse("an hour and a minute is not", DataLayer.nearLead(a.leadList(), 781));
        org.junit.Assert.assertFalse("and the lead itself is not 'near', it is the same", DataLayer.nearLead(a.leadList(), 720));
        assertTrue("a close one is accepted", a.addLead(725));
        assertArrayEquals("and lands in its place, longest first", new int[]{725, 720}, a.leadList());
    }

    @Test public void aFourthIsNeverConstructed() {
        sp().edit().clear().commit();
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.setLeadList(new int[]{720, 480, 360});
        assertEquals("the add refuses at the cap, and says so", false, a.addLead(180));
        assertArrayEquals("nothing was added", new int[]{720, 480, 360}, a.leadList());
        assertEquals("and nothing reached the stored value either", "720,480,360", sp().getString("leadList", ""));
        // and a list handed in longer than the cap is cut as it is collected, never written and then trimmed
        a.setLeadList(new int[]{720, 480, 360, 180});
        assertEquals("720,480,360", sp().getString("leadList", ""));
    }

    @Test public void theListTravelsInABackup() {
        assertTrue("the key is part of a backup", BackupKeys.allowed("leadList"));
        assertArrayEquals("and reads back in the same order", new int[]{720, 480, 360},
                DataLayer.parseLeads("720,480,360"));
    }
}
