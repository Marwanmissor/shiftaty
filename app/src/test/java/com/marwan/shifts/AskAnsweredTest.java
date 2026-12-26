package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.NotificationManager;
import android.content.Context;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A shift answered «في الميعاد» is not asked about again (reviewer M11).
 *
 * On time leaves no mark, only the answered flag, and both places that decide whether to ask checked the mark alone:
 * so the question came back for a shift he had already answered.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class AskAnsweredTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();

    private MainActivity a;

    @Before public void fresh() {
        RosterDb.reset();
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Shadows.shadowOf(a.getApplication()).grantPermissions("android.permission.POST_NOTIFICATIONS");
        a.sp.edit().clear().putString("hids", "0").putString("h0", "النور")
                .putInt("htu_0", 12).putBoolean("askShift", true).commit();
        a.hidsC = null;
        a.saveShifts(a.key(a.today()), new ArrayList<int[]>());
        a.saveShifts(a.key(a.today()), new ArrayList<>(Arrays.asList(new int[]{0, 0, 0, -1})));
    }

    private int notifications() {
        NotificationManager nm = (NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
        return Shadows.shadowOf(nm).size();
    }

    private void answerOnTime() {
        String k = a.key(a.today());
        List<int[]> l = a.shiftsOn(k);
        l.set(0, ShiftStore.withAnswer(new int[]{0, 0, 0, -1}, true));
        a.saveShifts(k, l);
        assertTrue("the fixture answered it on time", ShiftStore.answered(a.shiftsOn(k).get(0)));
    }

    @org.junit.After public void realClock() { PeriodAgg.NOW = 0; }

    @Test public void anAnsweredShiftIsNotAskedAboutAtStartup() {
        answerOnTime();
        PeriodAgg.NOW = InsightsCardTest.at(a, 9);
        Reminder.askMissed(a);
        assertEquals("nothing is asked about an answered shift", 0, notifications());
    }

    @Test public void anUnansweredShiftStillIs() {
        // the other side of the same rule: without this the case above could pass on nothing at all
        PeriodAgg.NOW = InsightsCardTest.at(a, 9);
        Reminder.askMissed(a);
        assertTrue("an unanswered begun shift is asked about", notifications() > 0);
    }
}
