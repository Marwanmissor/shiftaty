package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

/**
 * The earnings sheet gives a second track no price field (reviewer H3, his decision 24 Dec).
 *
 * A track is paid like its hospital: {@code perShift} already walks to the parent, so a price typed under a track was
 * stored and never read. The field is gone, and the track's own shifts keep their line in the estimate at the
 * hospital's rate, so the lines still add up to the figure printed above them.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TrackPriceHiddenTest {

    /** A paid hospital, a second track under it, and one twelve-hour shift at each of the two records. */
    private static MainActivity withTrack() {
        MainActivity a = EarningsTypeTest.withRoster();
        a.sp.edit().putInt("hp1", 0).putString("tn1", "تاني").remove("rate_1").commit();
        a.hidsC = null;
        a.setPayType(0, DataLayer.PAY_SHIFT);
        return a;
    }

    private static TextView button(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return (TextView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView r = button(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    @Test public void aTrackGetsNoPriceFieldAndIsPaidAtItsHospitalsRate() {
        MainActivity a = withTrack();
        assertEquals("the fixture really has a track", 1, a.trackOf(0));
        List<TextView> t = EarningsTypeTest.texts(a);
        assertTrue("the hospital keeps its price field",
                EarningsTypeTest.anyText(t, Loc.f(R.string.earn_hosp_price, a.hospName(0), Loc.num(12))));
        assertFalse("and no field names the track",
                EarningsTypeTest.anyText(t, Loc.f(R.string.earn_hosp_price, a.hospName(1), Loc.num(12))));
        assertEquals("the general field and the hospital's, and none for the track",
                2, EarningsTypeTest.fields(a));
        assertEquals("the track is paid at its hospital's price", 500, Math.round(a.ex.perShift(1)));
        assertEquals("which is the same price the hospital is paid at",
                a.ex.perShift(0), a.ex.perShift(1), 0.001);
        assertTrue("the track's own shifts keep their line in the estimate",
                EarningsTypeTest.anyText(t, a.hospName(1) + " — تعاقد: "));
    }

    @Test public void savingTheSheetNeverWritesAPriceUnderATrack() {
        MainActivity a = withTrack();
        LinearLayout box = a.dialogBox();
        a.ex.buildEarn(box, new android.app.AlertDialog[1]);
        TextView save = button(box, Loc.s(R.string.s27));
        assertNotNull("the sheet has its Save", save);
        save.performClick();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertNull("nothing was written under the track", a.sp.getString("rate_1", null));
        assertEquals("and the hospital's own price is untouched", "500", a.sp.getString("rate_0", ""));
    }
}
