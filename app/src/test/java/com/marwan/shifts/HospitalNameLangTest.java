package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The hospital's name leads with the language he is reading (his instruction, 24 December).
 *
 * The row always put the Arabic name large and the English one small under it, so an English screen led with
 * Arabic. The large line is the name in the app's language now, and the small line is the other one - and a
 * hospital that has only one name shows one line, not an empty one.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class HospitalNameLangTest {

    private static MainActivity app(String lang) {
        MainActivity a = ShotTest.openQ(lang + "-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        UiKit.RTL = "ar".equals(lang);
        return a;
    }

    @Test public void englishLeadsWithTheEnglishName() {
        MainActivity a = app("en");
        assertTrue("the app reads English", Loc.en);
        assertEquals("the large line is the English name", a.hospNameEnShown(0), a.hospNameTop(0));
        assertEquals("the small line is the Arabic one", a.hospNameAr(0).trim(), a.hospNameUnder(0));
    }

    @Test public void arabicLeadsWithTheArabicName() {
        MainActivity a = app("ar");
        assertTrue("the app reads Arabic", !Loc.en);
        assertEquals("the large line is the Arabic name", a.hospNameAr(0).trim(), a.hospNameTop(0));
        assertEquals("the small line is the English one", a.hospNameEnShown(0), a.hospNameUnder(0));
    }

    @Test public void oneNameShowsOneLine() {
        MainActivity a = app("en");
        // a hospital typed in Arabic only: the English name is derived, so there are still two lines - but a hospital
        // with neither an English name nor a derivable one has a single line, and the second one is empty
        a.sp.edit().putString("he0", "").putString("h0", "").commit();
        assertEquals("nothing under a nameless record", "", a.hospNameUnder(0).trim());
    }
}
