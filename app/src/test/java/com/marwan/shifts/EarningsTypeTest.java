package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * Hospital type decides what the earnings sheet offers. A government hospital is on a monthly salary, so its shifts
 * carry no price: the sheet must give it no price field, keep it out of the estimate, and say in one line that it is
 * out rather than dropping it silently. A private one keeps its field, its unit as set in Settings, and its line in
 * the estimate. Synthetic hospitals only.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class EarningsTypeTest {

    static MainActivity hospital() {
        MainActivity a = Beta1CountingTest.install("0,1");
        a.sp.edit().putInt("htu_0", 12).putInt("htu_1", 12)
                .putString("rate", "400").putString("rate_0", "500").putString("rate_1", "300").commit();
        a.setPayType(0, DataLayer.PAY_SHIFT);   // the fixture's paid hospital; hospital 1 is left unanswered
        return a;
    }

    static void day(MainActivity a, String key, int[]... shifts) {
        a.db().putRaw("d_" + key, ShiftStore.encode(Arrays.asList(shifts)));
    }

    /** One 12-hour day shift at each hospital in this period, so both have a roster to price. */
    static MainActivity withRoster() {
        MainActivity a = hospital();
        // the roster database outlives a single test in this sandbox, so the month is emptied first: a leftover day
        // from another fixture would be counted here and the money would not be the fixture's
        java.util.Calendar c = (java.util.Calendar) a.periodStart().clone();
        while (!c.after(a.periodEnd())) { a.saveShifts(a.key(c), new java.util.ArrayList<int[]>()); c.add(java.util.Calendar.DAY_OF_MONTH, 1); }
        // two days inside whatever period the phone is in, not two dates in December: on 1 January the fixed dates
        // fell outside the period and both hospitals had an empty roster, so the money this test checks was zero
        java.util.Calendar first = (java.util.Calendar) a.periodStart().clone();
        day(a, a.key(first), new int[]{0, 0, 0, 0});
        first.add(java.util.Calendar.DAY_OF_MONTH, 1);
        day(a, a.key(first), new int[]{0, 1, 0, 0});
        return a;
    }

    static void collect(View v, List<TextView> out, List<EditText> fields) {
        if (v instanceof EditText) fields.add((EditText) v);
        else if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out, fields);
        }
    }

    static List<TextView> texts(MainActivity a) {
        LinearLayout box = a.dialogBox();
        a.ex.buildEarn(box, new android.app.AlertDialog[1]);
        List<TextView> t = new ArrayList<>();
        collect(box, t, new ArrayList<>());
        return t;
    }

    static int fields(MainActivity a) {
        LinearLayout box = a.dialogBox();
        a.ex.buildEarn(box, new android.app.AlertDialog[1]);
        List<EditText> f = new ArrayList<>();
        collect(box, new ArrayList<>(), f);
        return f.size();
    }

    static boolean anyText(List<TextView> t, String needle) {
        for (TextView v : t) if (String.valueOf(v.getText()).contains(needle)) return true;
        return false;
    }

    /** The private hospital keeps its field and its line in the estimate, labelled with its own unit. */
    @Test public void aPrivateHospitalIsPricedInItsOwnUnit() {
        MainActivity a = withRoster();
        a.setPayType(1, DataLayer.PAY_SHIFT);
        List<TextView> t = texts(a);
        assertTrue("the private hospital has a price field",
                anyText(t, Loc.f(R.string.earn_hosp_price, "مستشفى ب", Loc.num(12))));
        assertTrue("and a line in the estimate", anyText(t, "مستشفى ب — تعاقد: "));
        assertEquals("the general field plus one field per paid hospital", 3, fields(a));
    }

    /** A government hospital gets no price field and no line in the estimate, and one line says why. */
    @Test public void aGovernmentHospitalGetsNoPriceAndNoEstimateLine() {
        MainActivity a = withRoster();
        a.setPayType(1, DataLayer.PAY_SALARY);
        List<TextView> t = texts(a);
        assertFalse("no price field names it", anyText(t, "مستشفى ب · "));
        assertFalse("and no estimate line names it", anyText(t, "مستشفى ب — تعاقد: "));
        assertTrue("one line says it is out of the estimate",
                anyText(t, Loc.f(R.string.earn_gov_out, "مستشفى ب")));
        assertEquals("only the general field and the private hospital's", 2, fields(a));
    }

    /** Its roster still exists; it just stops contributing money. A private one next to it still does. */
    @Test public void aGovernmentHospitalsRosterAddsNoMoneyToTheEstimate() {
        MainActivity a = withRoster();
        Extras.St s = a.ex.stats();
        a.setPayType(1, DataLayer.PAY_SHIFT);
        double both = a.ex.earn(s)[0];
        a.setPayType(1, DataLayer.PAY_SALARY);
        double onlyPrivate = a.ex.earn(s)[0];
        // one 12-hour shift at 12 hours a shift is one shift: 500 at the private hospital, 300 at the other
        assertEquals(800, Math.round(both));
        assertEquals(500, Math.round(onlyPrivate));
    }

    /** With the general rate alone and every hospital government, there is no estimate at all. */
    @Test public void withNoPaidHospitalThereIsNoEstimate() {
        MainActivity a = withRoster();
        a.sp.edit().remove("rate").remove("rate_0").remove("rate_1").commit();
        a.setPayType(0, DataLayer.PAY_SALARY);
        a.setPayType(1, DataLayer.PAY_SALARY);
        assertFalse("nothing to price, so no estimate header", a.ex.hasRates());
        assertFalse("and the sheet shows no estimate", anyText(texts(a), Loc.s(R.string.s158)));
    }

    /**
     * A hospital he never answered for is on a monthly salary when no price is stored anywhere, so a brand new
     * hospital adds no field and no money. The general price counts as a price: with one stored, the hospitals he
     * never answered for are paid per shift at it, which is what keeps a man who set only that price from losing
     * his whole estimate (TrackTotalsTest holds that side).
     */
    @Test public void aHospitalWithNoAnswerIsOnASalaryAndAddsNoMoney() {
        MainActivity a = withRoster();
        // no answer and no price typed anywhere: nothing says he is paid per shift
        a.sp.edit().remove("rate_1").remove("rate").commit();
        assertEquals("an unanswered hospital is on a salary", DataLayer.PAY_SALARY, a.payType(1));
        assertFalse("so it gets no price field",
                anyText(texts(a), Loc.f(R.string.earn_hosp_price, "مستشفى ب", Loc.num(12))));
        double plan = a.ex.earn(a.ex.stats())[0];
        assertEquals("and only the per-shift hospital is counted", 500, Math.round(plan));
    }

    /** With every hospital on a salary the sheet says so in one line instead of showing a row of zeros. */
    @Test public void withNothingOnPerShiftTheSheetSaysSo() {
        MainActivity a = withRoster();
        a.setPayType(0, DataLayer.PAY_SALARY);
        a.setPayType(1, DataLayer.PAY_SALARY);
        List<TextView> t = texts(a);
        assertTrue("one line says there is nothing to estimate", anyText(t, Loc.s(R.string.earn_none_paid)));
        assertFalse("and no estimate header follows it", anyText(t, Loc.s(R.string.s158)));
    }

    /** The unit on a price field is read from Settings as it stands now, never written into the string. */
    @Test public void thePriceFieldFollowsTheHospitalsUnitInSettings() {
        MainActivity a = withRoster();
        a.setPayType(1, DataLayer.PAY_SHIFT);
        a.setUnit(1, 24);
        assertTrue("twenty-four hours a shift, as set",
                anyText(texts(a), Loc.f(R.string.earn_hosp_price, "مستشفى ب", Loc.num(24))));
    }
}
