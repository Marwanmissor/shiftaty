package com.marwan.shifts;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * The Quran reader as a full screen of pages: the window takes the display, a long surah is cut into more than one
 * page, turning moves one page at a time, and the place he stopped follows the page he is on.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class QuranPagedTest {

    private MainActivity app() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        a.sp.edit().remove(Quran.POS_KEY).commit();
        return a;
    }

    @Test public void aLongSurahIsMoreThanOnePage() throws Exception {
        MainActivity a = app();
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(2, 1)).commit();
        QuranReader r = new QuranReader(a);
        assertNotNull(r.build());
        assertTrue("Al-Baqarah does not fit one screen", r.pagesForTest().size() > 1);
    }

    @Test public void turningMovesOnePageAndStopsAtTheEnds() throws Exception {
        MainActivity a = app();
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(2, 1)).commit();
        QuranReader r = new QuranReader(a);
        r.build();
        int pages = r.pagesForTest().size();
        assertEquals("it opens on the first page", 0, r.pageForTest());
        r.turnPage(1);
        assertEquals(1, r.pageForTest());
        r.turnPage(-1);
        assertEquals(0, r.pageForTest());
        r.turnPage(-1);
        assertEquals("there is nothing before the first page", 0, r.pageForTest());
        for (int i = 0; i < pages + 5; i++) r.turnPage(1);
        assertEquals("and nothing past the last", pages - 1, r.pageForTest());
    }

    @Test public void theSavedPlaceFollowsThePageHeIsOn() throws Exception {
        MainActivity a = app();
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(2, 1)).commit();
        QuranReader r = new QuranReader(a);
        r.build();
        int first = Quran.position(a.sp.getString(Quran.POS_KEY, "2|1"))[1];
        r.turnPage(1);
        int second = Quran.position(a.sp.getString(Quran.POS_KEY, "2|1"))[1];
        assertTrue("the place moved forward with the page", second > first);
    }

    @Test public void openingOnASavedAyahLandsOnThePageThatHoldsIt() throws Exception {
        MainActivity a = app();
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(2, 255)).commit();
        QuranReader r = new QuranReader(a);
        r.build();
        assertTrue("Ayat al-Kursi is not on the first page of Al-Baqarah", r.pageForTest() > 0);
        boolean holds = false;
        for (Quran.Ayah ay : r.pageForTest_ayahs()) if (ay.number == 255) holds = true;
        assertTrue("the page it opened on holds the ayah he stopped at", holds);
    }

    @Test public void theWindowTakesTheWholeDisplay() throws Exception {
        MainActivity a = app();
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(1, 1)).commit();
        QuranReader r = new QuranReader(a);
        r.open();
        android.app.AlertDialog d = r.dialogForTest();
        assertNotNull("the reader opened", d);
        android.view.Window w = d.getWindow();
        assertNotNull(w);
        assertEquals("as wide as the display", ViewGroup.LayoutParams.MATCH_PARENT,
                w.getAttributes().width);
        assertEquals("and as tall", ViewGroup.LayoutParams.MATCH_PARENT, w.getAttributes().height);
        assertEquals("with nothing dimmed behind it", 0f, w.getAttributes().dimAmount, 0.001f);
    }
}
