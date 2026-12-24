package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Opening a surah measures its ayat once (reviewer M15).
 *
 * Every ayah was built and measured twice on the main thread: once with a fallback height before the body had one,
 * and again once the real height was known. On Al-Baqarah that is 286 ayat built twice, which is a visible stall on
 * a cheap phone. The second pass now finds the pages it already cut at that size and does nothing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class QuranMeasureOnceTest {

    private static MainActivity app(int surah, int ayah) {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(surah, ayah)).commit();
        return a;
    }

    @Test public void theLongestSurahIsMeasuredOnceNotTwice() throws Exception {
        MainActivity a = app(2, 1);
        QuranReader r = new QuranReader(a);
        View root = r.build();
        assertNotNull(root);
        int w = a.dp(360), h = a.dp(640);
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        int ayahs = r.surahAyahsForTest();
        int onScreen = r.pageForTest_ayahs().size();
        // one measure of every ayah, plus the page on screen being built for the second time: anything near two
        // measures of the whole surah means the double pass is back
        assertTrue("the surah was built " + r.ayahBuilds + " times for " + ayahs + " ayat",
                r.ayahBuilds <= ayahs + onScreen + 2);
    }
}
