package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * Muse's finding: the wishes comparison set a match flag but never consumed the match, so two identical wishes on one
 * date both counted as met by a single worked shift and the dialog could show 100% for a wish he never got.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WishMatchTest {

    private static List<int[]> shifts(int[]... rows) {
        List<int[]> l = new ArrayList<>();
        for (int[] r : rows) l.add(r);
        return l;
    }

    @Test public void oneWorkedShiftAnswersOneOfTwoIdenticalWishes() {
        List<int[]> wishes = shifts(new int[]{2, 0, 0, 0}, new int[]{2, 0, 0, 0});
        List<int[]> actual = shifts(new int[]{2, 0, 0, 0});
        boolean[] m = Extras.wishMatches(wishes, actual);
        assertTrue("the first wish is met", m[0]);
        assertFalse("the second is not, there was one shift and two wishes", m[1]);
    }

    @Test public void twoWorkedShiftsAnswerBoth() {
        boolean[] m = Extras.wishMatches(shifts(new int[]{2, 0, 0, 0}, new int[]{2, 0, 0, 0}),
                shifts(new int[]{2, 0, 0, 0}, new int[]{2, 0, 0, 0}));
        assertTrue("both met", m[0] && m[1]);
    }

    @Test public void aDifferentHospitalDoesNotAnswerTheWish() {
        boolean[] m = Extras.wishMatches(shifts(new int[]{2, 0, 0, 0}), shifts(new int[]{2, 1, 0, 0}));
        assertFalse("a night at another hospital is not the night he asked for", m[0]);
    }
}
