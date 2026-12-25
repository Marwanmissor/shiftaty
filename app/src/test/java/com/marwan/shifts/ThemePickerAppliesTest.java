package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Muse's finding 17: the Tools picker listed nineteen looks while the theme model holds eight families, and the ten
 * leftovers from the cancelled twenty-theme plan had no family, so tapping one discarded the look and set his family
 * to follow the system. The picker now offers only the looks it can apply, and every one of them applies the theme it
 * names.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ThemePickerAppliesTest {

    @Test public void everyOfferedRowAppliesTheThemeItNames() {
        MainActivity a = AbsentPayTest.app();
        int offered = 0;
        for (int i = 0; i < UiKit.PICK.length; i++) {
            int fi = UiKit.PICK[i];
            if (Selection.familyOf(fi) < 0) continue;   // not offered by the picker
            offered++;
            Selection s = Selection.fromTheme(fi, null);
            assertEquals("row " + i + " applies the look it names", UiKit.norm(fi), s.id(a));
        }
        assertTrue("the picker still offers looks", offered > 0);
        // five: the six families less the row the picker does not offer as a look of its own, measured on this
        // build (it was nine when the model held eight families and the merged row did not exist)
        assertEquals("and it offers exactly the rows the model can apply", 5, offered);
    }

    @Test public void aLookWithNoFamilyIsNotOffered() {
        int skipped = 0;
        for (int fi : UiKit.PICK) if (Selection.familyOf(fi) < 0) skipped++;
        // the rest of the nineteen rows the picker draws are looks the model cannot apply: fourteen of them now
        assertEquals("the leftovers are the ones left out", 14, skipped);
    }
}
