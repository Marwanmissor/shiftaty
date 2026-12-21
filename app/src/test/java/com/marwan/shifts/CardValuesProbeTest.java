package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Prints what the four-hospital fixture actually stores for each card, and what the two lines draw from it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
public class CardValuesProbeTest {

    @Test public void print() {
        MainActivity a = HospitalsMatrixTest.open(4, "ar", 0);
        a.render();
        java.util.Set<Integer> all = new java.util.LinkedHashSet<>();
        for (int h = 0; h < 4; h++) all.add(h);
        a.expPick.clear(); a.expPick.addAll(all);
        a.expRoster = a.activeRoster();
        RosterPaint.Model m = a.exportModel();
        for (int i = 0; i < m.cards.size(); i++) {
            RosterPaint.Card c = m.cards.get(i);
            int hosp = a.hids().get(i);
            Attendance at = c.at;
            System.out.println("CARD " + c.name
                    + " | unit=" + a.unitOf(hosp)
                    + " | targetSet=" + at.target.isSet() + " target=" + (at.target.isSet() ? at.target.value() : -1)
                    + " | roster=" + at.roster + " | attended=" + at.attended
                    + " | gap=" + at.gap()
                    + " | big=" + DataLayer.unitNum(at.roster) + " من " + (at.target.isSet() ? DataLayer.unitNum(at.target.value()) : "-")
                    + " | cov=" + DataLayer.coverageLineOnPage(at)
                    + " | att=" + DataLayer.attendedLineOnPage(at)
                    + " | htl=" + a.sp.getInt("htl_" + hosp, -1)
                    + " | hsl=" + a.sp.getString("hsl_" + hosp, "-"));
        }
    }
}
