package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.List;

/**
 * An ayah taller than the screen can be read to its end (reviewer C1).
 *
 * The page had a fixed height and did not scroll: an ayah taller than it got a page to itself and its end was
 * hidden, with nothing on the screen saying so. Measured on 2:282, the longest ayah, on a 360x640 phone at font
 * scale 1.0 and again at 2.0.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class QuranLongAyahTest {

    static MainActivity app() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(2, 282)).commit();
        return a;
    }

    static QuranReader open() throws Exception {
        QuranReader r = new QuranReader(app());
        assertNotNull(r.build());
        return r;
    }

    /** The reader laid out at the size of the phone it is drawn on, the way the window draws it. */
    static void layOut(MainActivity a, View root, int wDp, int hDp) {
        int w = a.dp(wDp), h = a.dp(hDp);
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
    }

    static void assertReadable(MainActivity a, QuranReader r, View root, String where) {
        View window = r.pageWindowForTest();
        assertNotNull("the page sits in a window that can scroll: " + where, window);
        assertTrue("and that window is a scroll view: " + where, window instanceof ScrollView);
        View body = r.pageBodyForTest();
        assertTrue("the body is the thing inside it: " + where, body.getParent() == window);
        // the page holding 2:282 is that one ayah, and its body is taller than the window: without the scroll
        // its end was cut off, and this is the check that it is now reachable
        boolean holds282 = false;
        for (Quran.Ayah ay : r.pageForTest_ayahs()) if (ay.number == 282) holds282 = true;
        assertTrue("the place he asked for is the page on screen: " + where, holds282);
        assertTrue("the body is taller than the window, so it has to scroll: " + where + " body "
                + body.getHeight() + " window " + window.getHeight(), body.getHeight() > window.getHeight());
        ScrollView sv = (ScrollView) window;
        assertTrue("and the scroll reaches the end of it: " + where,
                sv.getChildAt(0).getHeight() > sv.getHeight());
    }

    static boolean wholeAyahIsInThePage(View v, String tail) {
        if (v instanceof TextView) {
            String t = ((TextView) v).getText().toString();
            if (t.contains(tail)) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (wholeAyahIsInThePage(g.getChildAt(i), tail)) return true;
        }
        return false;
    }

    @Test public void theLongestAyahCanBeReadToItsEnd() throws Exception {
        MainActivity a = app();
        QuranReader r = new QuranReader(a);
        View root = r.build();
        assertNotNull(root);
        layOut(a, root, 360, 640);
        assertReadable(a, r, root, "360x640 at font 1.0");
        String text = null;
        for (Quran.Ayah ay : r.pageForTest_ayahs()) if (ay.number == 282) text = ay.text;
        assertNotNull(text);
        String tail = text.trim().substring(Math.max(0, text.trim().length() - 24));
        assertTrue("the whole ayah is in the page, not a shortened copy", wholeAyahIsInThePage(root, tail));
    }

    @Test public void theSameAyahAtTheLargestFontScale() throws Exception {
        RuntimeEnvironment.setFontScale(2.0f);
        try {
            MainActivity a = app();
            QuranReader r = new QuranReader(a);
            View root = r.build();
            assertNotNull(root);
            layOut(a, root, 360, 640);
            assertReadable(a, r, root, "360x640 at font 2.0");
        } finally {
            RuntimeEnvironment.setFontScale(1.0f);
        }
    }

    @Test public void aPageThatFitsDoesNotScroll() throws Exception {
        // a short surah on a tall phone: the page fits, and nothing moves under his finger
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(112, 1)).commit();
        QuranReader r = new QuranReader(a);
        View root = r.build();
        assertNotNull(root);
        layOut(a, root, 411, 891);
        View window = r.pageWindowForTest();
        assertNotNull(window);
        assertTrue("nothing to scroll when the page fits",
                r.pageBodyForTest().getHeight() <= window.getHeight());
    }
}
