package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The small items of the second review, each held by the line that fixes it: a gap on the reading side, an arrow that
 * is its own run, a pulse that respects the motion setting, a notification that makes a sound before channels existed,
 * and an adhkar cursor that folds instead of going negative.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SecondReviewSmallTest {

    private static String src(String name) throws Exception {
        return new String(java.nio.file.Files.readAllBytes(
                new java.io.File("src/main/java/com/marwan/shifts/" + name).toPath()), "UTF-8");
    }

    @Test public void theGapIsOnTheReadingSide() throws Exception {
        String s = src("Screen.java");
        assertTrue("the theme button's gap is a start margin", s.contains("p.setMarginStart(dp(5))"));
        assertTrue("and not a physical left margin", !s.contains("p.setMargins(dp(5), 0, 0, 0)"));
    }

    @Test public void thePageArrowsAreTheirOwnRun() throws Exception {
        String s = src("QuranReader.java");
        assertTrue("the previous arrow", s.contains("Loc.ltrRun(prevPage)"));
        assertTrue("the next arrow", s.contains("Loc.ltrRun(nextPage)"));
    }

    @Test public void thePulseRespectsTheMotionSetting() throws Exception {
        assertTrue("the today pulse stops when motion is turned down",
                src("CalendarScreen.java").contains("|| !MotionFx.on(a)"));
    }

    @Test public void aNotificationMakesASoundBeforeChannelsExisted() throws Exception {
        String s = src("Reminder.java");
        int hits = s.split("setPriority\\(Notification\\.PRIORITY_HIGH\\)\\.setDefaults\\(Notification\\.DEFAULT_ALL\\)", -1).length - 1;
        assertEquals("both the shift question and the shared path carry it", 2, hits);
    }

    @Test public void theAdhkarCursorFoldsInsteadOfGoingNegative() throws Exception {
        assertEquals("a negative cursor is folded, not indexed", 4, AzkarTimes.next(-1, 5));
        String s = src("AzkarNotif.java");
        assertTrue("the reminder reads it through that function", s.contains("AzkarTimes.next(sp.getInt(IDX, 0)"));
        assertTrue("and not with a bare modulo", !s.contains("% ch27.items.size()"));
    }
}
