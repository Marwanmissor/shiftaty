package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.LinearLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The safe-corners guard (work order 90, section 4, fourth guard): a touch target stays a finger's 48dp even in the
 * compressed layouts, where the row's own numbers ask for less. The picture keeps its size; the room around it does
 * not shrink below 48dp, whatever the look on screen.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SafeCornersGuardTest {

    private static int dp(MainActivity a, int v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }

    @Test public void aSmallerRequestIsRaisedToAFinger() {
        MainActivity a = Beta1CountingTest.install("0");
        // two identical rows: one asks for the compressed look's 32dp, the other for a finger's 48. The guard must
        // make them the same areas - the picture keeps its size, the room around it does not shrink with the layout.
        LinearLayout small = HitAreaTest.row(a, 30, 60);
        Hit.fatFinger(a, small, 32);
        Hit tiny = (Hit) small.getTouchDelegate();
        LinearLayout full = HitAreaTest.row(a, 30, 60);
        Hit.fatFinger(a, full, 48);
        Hit finger = (Hit) full.getTouchDelegate();
        assertTrue("both rows answered", tiny.size() > 0 && tiny.size() == finger.size());
        for (int i = 0; i < tiny.size(); i++)
            assertTrue("area " + i + " is the finger's own: " + tiny.rect(i) + " against " + finger.rect(i),
                    tiny.rect(i).equals(finger.rect(i)));
        // and a finger is a finger: the taller of the two rows' areas is 48dp on a row that has the room
        assertTrue("the area is a finger tall: " + tiny.rect(0).height(), tiny.rect(0).height() >= dp(a, 48) - 1);
    }

    @Test public void aRequestAtTheFingerSizeIsUnchanged() {
        MainActivity a = Beta1CountingTest.install("0");
        LinearLayout r = HitAreaTest.row(a, 34, 40);
        Hit.fatFinger(a, r, 48);
        Hit h = (Hit) r.getTouchDelegate();
        for (int i = 0; i < h.size(); i++) {
            android.graphics.Rect rc = h.rect(i);
            assertTrue("area " + i + " is still a finger", rc.height() >= dp(a, 48) - 1);
        }
    }

    @Test public void theGuardIsTheNumberItSays() {
        assertTrue("the floor is a finger", Hit.FINGER_DP >= 48);
        MainActivity a = Beta1CountingTest.install("0");
        LinearLayout r = HitAreaTest.row(a, 20, 10);
        Hit.fatFinger(a, r, 1);
        Hit h = (Hit) r.getTouchDelegate();
        View first = r.getChildAt(0);
        int i = -1;
        for (int q = 0; q < h.size(); q++) if (h.target(q) == first) i = q;
        assertTrue("the first child has an area", i >= 0);
        assertTrue("even a 1dp request answers 48", h.rect(i).height() >= dp(a, 48) - 1);
    }
}
