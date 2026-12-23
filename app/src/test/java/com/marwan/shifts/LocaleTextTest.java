package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The Arabic comma and the Arabic plural forms belong to the Arabic, not to the Java (reviewer item 14).
 *
 * A list separator of «، » was written into four call sites, so an English list came out with an Arabic comma, and
 * the days plural was spelled out in Java while every other Arabic word lives in the strings files.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class LocaleTextTest {

    private static String source(String name) throws Exception {
        for (String p : new String[]{"src/main/java/com/marwan/shifts/" + name,
                "app/src/main/java/com/marwan/shifts/" + name}) {
            File f = new File(p);
            if (f.isFile()) return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        }
        return null;
    }

    @Test public void theSeparatorFollowsTheLanguage() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        assertEquals("Arabic lists use the Arabic comma", "\u060c ", Loc.listSep());
        ShotTest.open("en", UiKit.THEME_LIGHT, false);
        assertEquals("English lists use the Latin one", ", ", Loc.listSep());
    }

    @Test public void theDaysWordComesFromTheStrings() {
        ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        assertTrue("one day", UiKit.dayWord(1).contains(Loc.s(R.string.day_1)));
        assertTrue("two days", UiKit.dayWord(2).contains(Loc.s(R.string.day_2)));
        assertTrue("five days", UiKit.dayWord(5).contains(Loc.s(R.string.day_few)));
        assertTrue("twenty days", UiKit.dayWord(20).contains(Loc.s(R.string.day_many)));
    }

    @Test public void noCallSiteWritesTheArabicCommaItself() throws Exception {
        for (String f : new String[]{"ExportLayer.java", "SettingsScreen.java"}) {
            String src = source(f);
            if (src == null) continue;
            assertFalse(f + " uses the language's separator", src.contains("\"\u060c \""));
        }
        String kit = source("UiKit.java");
        if (kit != null) assertFalse("the plural is not spelled out in Java", kit.contains("\" أيام\""));
    }
}
