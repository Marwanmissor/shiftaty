package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import android.graphics.Paint;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The report's headings read in the page's own direction (reviewer item 11).
 *
 * Every heading is asked for on the right, which is right in Arabic and wrong in English: the rule that mirrors it is
 * now one named function, so no section can be the one that stayed right-aligned in an English page.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class PdfDirectionTest {

    @Test public void anArabicPageKeepsTheHeadingOnTheRight() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        assertEquals(Paint.Align.RIGHT, Extras.pageAlign(Paint.Align.RIGHT));
        assertEquals(Paint.Align.LEFT, Extras.pageAlign(Paint.Align.LEFT));
        assertEquals(Paint.Align.CENTER, Extras.pageAlign(Paint.Align.CENTER));
    }

    @Test public void anEnglishPageMirrorsTheHeading() {
        ShotTest.open("en", UiKit.THEME_LIGHT, false);
        assertEquals("a heading asked for on the right is drawn on the left in English",
                Paint.Align.LEFT, Extras.pageAlign(Paint.Align.RIGHT));
        assertEquals(Paint.Align.RIGHT, Extras.pageAlign(Paint.Align.LEFT));
        assertEquals("a centred heading stays centred", Paint.Align.CENTER, Extras.pageAlign(Paint.Align.CENTER));
    }
}
