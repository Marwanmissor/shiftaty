package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * One rule for an unanswered shift: a shift that has not begun is not unanswered. The month review used to count
 * today's shift from midnight while Today waited for the shift to start, so the two screens disagreed about the same
 * shift on the same day.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MonthReviewBegunTest {
    @org.junit.Rule public final org.junit.rules.TestRule noLeak = TestClock.noLeak();

    private MainActivity a;

    @Before public void fresh() {
        TestClock.pin(TestClock.MID_MONTH_EARLY);      // 06:00, before the 08:00 start
        RosterDb.wipeForTest(org.robolectric.RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "صيدناوي").putInt("htu_0", 12).commit();
        a.hidsC = null;
        Calendar today = a.today();
        List<int[]> l = a.shiftsOn(a.key(today));
        a.putShift(a.key(today), l, 0, 0);            // today's day shift, nobody answered it
        a.saveShifts(a.key(today), l);
    }

    @After public void real() { TestClock.real(); }

    private List<String> review() {
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        for (Dialog d : ShadowDialog.getShownDialogs()) d.dismiss();
        a.monthReview();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        AlertDialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = (AlertDialog) d;
        assertNotNull("the review opened", dlg);
        List<String> out = new ArrayList<>();
        texts(dlg.getWindow().getDecorView(), out);
        return out;
    }

    private static void texts(View v, List<String> out) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null) out.add(t.toString());
        }
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) texts(((ViewGroup) v).getChildAt(i), out);
    }

    @Test public void aShiftThatHasNotBegunIsNotUnansweredInEitherPlace() {
        String all = String.join(" | ", review());
        assertFalse("the review does not call today's shift unanswered before it begins: " + all,
                all.contains("من غير رد"));
        TodayScreen t = (TodayScreen) a.screens[0];
        assertFalse("and Today agrees", t.unanswered(a.shiftsOn(a.key(a.today())).get(0), a.today()));
    }

    @Test public void onceItBeginsBothSayUnanswered() {
        TestClock.pin(TestClock.on(2026, 5, 15, 9));    // 09:00, the shift has begun
        String all = String.join(" | ", review());
        assertTrue("the review names it once it begins: " + all, all.contains("من غير رد"));
        TodayScreen t = (TodayScreen) a.screens[0];
        assertTrue("and Today agrees", t.unanswered(a.shiftsOn(a.key(a.today())).get(0), a.today()));
    }
}
