package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Both of the hospital editor's targets are decided before anything is written (the third review, item 4).
 *
 * The track's figure used to be parsed at the end of the Save handler, after the hospital had been persisted and the
 * prefs written, so a refusal there came too late: the hospital was already half-saved. One function now answers for
 * both figures, and the handler writes only when it answers with two.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class TargetsToSaveTest {

    @Test public void twoGoodFiguresAreTwo() {
        TargetCount[] both = SettingsScreen.targetsToSave("15", "17");
        assertNotNull("both figures were read", both);
        assertEquals("the hospital's target", "15/1", both[0].toString());
        assertEquals("the track's target", "17/1", both[1].toString());
    }

    @Test public void aBadTrackFigureStopsTheWholeSave() {
        assertNull("a letter in the track's figure stops the save", SettingsScreen.targetsToSave("15", "abc"));
    }

    @Test public void aBadHospitalFigureStopsItToo() {
        assertNull("a letter in the hospital's figure stops the save", SettingsScreen.targetsToSave("abc", "17"));
    }

    @Test public void aHospitalWithNoTrackSavesOnItsOwnFigure() {
        TargetCount[] both = SettingsScreen.targetsToSave("15", null);
        assertNotNull("one figure is enough when there is no track", both);
        assertEquals("the hospital's target", "15/1", both[0].toString());
        assertNull("and there is no track target", both[1]);
    }
}
