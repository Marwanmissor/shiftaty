package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.util.TypedValue;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * A reader fills the phone it is on.
 *
 * On the phone the Quran came out as a card that ended about 43% of the way down the glass, with the page, the
 * credit and the arrows all in that top part and empty window under them (his screenshot, 201677-91aee868).
 * The readers are shown in a dialog window whose theme floats, and a floating window measures its card around the
 * content, so MATCH_PARENT on the content resolved to the content's own height instead of the display's. The old
 * render test could not see it: it sized its bitmap to the measured content, so a reader filling 43% of the phone
 * still drew a tidy frame.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ReaderFillTest {

    /** True when the window this dialog is shown in floats: its card is then measured around the content. */
    static boolean floats(AlertDialog d) {
        assertNotNull("the reader is shown in a window of its own", d);
        TypedValue tv = new TypedValue();
        boolean found = d.getWindow().getContext().getTheme()
                .resolveAttribute(android.R.attr.windowIsFloating, tv, true);
        return found && tv.data != 0;
    }

    static void layOut(MainActivity a, View root, int wDp, int hDp) {
        int w = a.dp(wDp), h = a.dp(hDp);
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
    }

    @Test public void theQuranFillsThePhone() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(2, 255)).commit();
        QuranReader r = new QuranReader(a);
        View root = r.build();
        assertNotNull(root);
        AlertDialog d = a.fullScreen(root);
        assertFalse("the page is shown in a window that takes the display, not a card floating over the calendar",
                floats(d));
        layOut(a, root, 411, 891);
        int h = a.dp(891);
        assertTrue("the page gets the height of the phone: " + r.pageWindowForTest().getHeight() + " of " + h,
                r.pageWindowForTest().getHeight() > h * 3 / 5);
        // the row sits inside the reader's own bottom padding: what is being checked is that it is at the bottom of
        // the phone rather than a third of the way down it, which is where the card left it
        assertTrue("and the arrows that turn it sit at its bottom: " + r.turnBarForTest().getBottom() + " of " + h,
                r.turnBarForTest().getBottom() >= h - a.dp(24));
    }

    @Test public void theAzkarReaderFillsThePhone() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        a.sp.edit().remove(Azkar.POS_KEY).commit();
        AzkarReader r = new AzkarReader(a);
        View root = r.build();
        assertNotNull(root);
        AlertDialog d = a.fullScreen(root);
        assertFalse("the book is a screen of its own, not a card floating over the calendar", floats(d));
        layOut(a, root, 411, 891);
        int h = a.dp(891);
        assertNotNull("the chapter list is on the screen", r.listForTest());
        assertTrue("the list takes the height of the phone: " + r.listForTest().getHeight() + " of " + h,
                r.listForTest().getHeight() > h * 3 / 5);
    }

    /**
     * No ayah is drawn under the credit band. The page was cut for the height of the glass to the last pixel, so the
     * last line of a full page ran into the band and was half hidden by it: the page reserves room for the marks the
     * face draws below the line box, and a line that does not fit moves to the next page.
     */
    @Test public void noAyahRunsUnderTheCreditBand() throws Exception {
        int[][] places = {{2, 255}, {1, 1}, {112, 1}, {2, 1}};
        for (int[] at : places) {
            MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
            a.sp.edit().putString(Quran.POS_KEY, Quran.store(at[0], at[1])).commit();
            QuranReader r = new QuranReader(a);
            View root = r.build();
            assertNotNull(root);
            int w = a.dp(411), h = a.dp(891);
            root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, w, h);
            r.cutForTest();
            root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, w, h);
            View window = r.pageWindowForTest();
            // the body itself is stretched to fill the glass, so what is measured is where the last ayah ends: the
            // text has to stop short of the band, not run into it
            android.view.ViewGroup body = (android.view.ViewGroup) r.pageBodyForTest();
            assertTrue("the page holds an ayah", body.getChildCount() > 0);
            int last = body.getChildAt(body.getChildCount() - 1).getBottom();
            assertTrue("the last ayah ends above the credit band, surah " + at[0] + " ayah " + at[1] + ": last "
                    + last + " window " + window.getHeight(),
                    last <= window.getHeight() - a.dp(2));
        }
    }

    /**
     * The reader drawn at the size of the phone it now fills, so the fill can be looked at: the page takes the
     * screen, and the arrows sit at the bottom of the glass. Test-only, like the other shot classes.
     */
    @Test public void drawsTheFilledReader() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_DARK, true);
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(2, 255)).commit();
        QuranReader r = new QuranReader(a);
        View root = r.build();
        int w = a.dp(411), h = a.dp(891);
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        // the page was cut before it knew the height of the glass, which is what the post in showSurah redoes on the
        // phone: without it this frame would show fewer ayahs on the page than the phone will
        r.cutForTest();
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(w, h,
                android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(bm);
        c.drawColor(android.graphics.Color.BLACK);
        root.draw(c);
        ExportShotTest.png(bm, "quran-fill-ar.png");

        // a short page: Al-Fatiha on the same glass, so the last line of a page that does not fill it can be seen
        MainActivity b = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        b.sp.edit().putString(Quran.POS_KEY, Quran.store(1, 1)).commit();
        QuranReader r2 = new QuranReader(b);
        View root2 = r2.build();
        root2.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root2.layout(0, 0, w, h);
        r2.cutForTest();
        root2.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root2.layout(0, 0, w, h);
        android.graphics.Bitmap bm2 = android.graphics.Bitmap.createBitmap(w, h,
                android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c2 = new android.graphics.Canvas(bm2);
        c2.drawColor(android.graphics.Color.BLACK);
        root2.draw(c2);
        ExportShotTest.png(bm2, "quran-short-ar.png");
    }
}
