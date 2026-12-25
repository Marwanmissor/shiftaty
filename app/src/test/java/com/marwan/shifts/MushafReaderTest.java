package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.view.MotionEvent;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;

/**
 * The reader turns: a drag across the page lands on another page, the page he is on is what is saved, and the two
 * arrows go the same way as the drags.
 *
 * The pages here are made by the test rather than taken from the set, so this holds without a page of the mushaf
 * being in the tree. What is being tested is the turning, not the printing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafReaderTest {

    /** A set of pages made on the spot: every page there, each a small bitmap of its own. */
    static Mushaf.Pages synthetic() {
        return new Mushaf.Pages() {
            @Override public boolean ready(int page) { return page >= 1 && page <= Mushaf.PAGES; }
            @Override public InputStream open(int page) {
                Bitmap bm = Bitmap.createBitmap(Mushaf.W, Mushaf.H, Bitmap.Config.ARGB_8888);
                bm.eraseColor(0xFF000000 | (page * 7919));
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                bm.compress(Bitmap.CompressFormat.PNG, 100, o);
                return new ByteArrayInputStream(o.toByteArray());
            }
            @Override public int have() { return Mushaf.PAGES; }
            @Override public boolean complete() { return true; }
        };
    }

    static MushafReader reader(MainActivity a) throws Exception {
        String xml = QuranTest.asset(Quran.META_ASSET);
        List<Quran.Surah> surahs = Quran.surahs(xml);
        return new MushafReader(a, synthetic(), surahs, Quran.pages(xml), Quran.juzs(xml));
    }

    static MainActivity app() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_DARK, true);
        a.sp.edit().remove(MushafState.KEY).remove(MushafState.MARKS).commit();
        return a;
    }

    static void layOut(MainActivity a, View root) {
        root.measure(View.MeasureSpec.makeMeasureSpec(a.dp(411), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(a.dp(891), View.MeasureSpec.EXACTLY));
        root.layout(0, 0, a.dp(411), a.dp(891));
    }

    /** A drag across the page, the way a finger does it. */
    static void drag(View box, float fromX, float toX) {
        long t = 100;
        box.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, fromX, 400, 0));
        box.dispatchTouchEvent(MotionEvent.obtain(t, t + 40, MotionEvent.ACTION_MOVE, (fromX + toX) / 2f, 400, 0));
        box.dispatchTouchEvent(MotionEvent.obtain(t, t + 80, MotionEvent.ACTION_UP, toX, 400, 0));
    }

    @Test public void aDragFromRightToLeftTurnsToTheNextPage() throws Exception {
        MainActivity a = app();
        MushafReader r = reader(a);
        View root = r.build();
        layOut(a, root);
        r.show(42);
        View box = r.boxForTest();
        assertNotNull(box);
        int w = box.getWidth();
        drag(box, w * 0.9f, w * 0.1f);
        assertEquals("the page turned forward", 43, r.pageForTest());
        String saved = a.sp.getString(MushafState.KEY, "");
        assertTrue("and the place he is reading moved with it: " + saved, saved.startsWith("43|"));
    }

    @Test public void aDragFromLeftToRightTurnsBack() throws Exception {
        MainActivity a = app();
        MushafReader r = reader(a);
        View root = r.build();
        layOut(a, root);
        r.show(42);
        View box = r.boxForTest();
        int w = box.getWidth();
        drag(box, w * 0.1f, w * 0.9f);
        assertEquals(41, r.pageForTest());
    }

    @Test public void aShortDragTurnsNothingAndATapEmptiesTheScreen() throws Exception {
        MainActivity a = app();
        MushafReader r = reader(a);
        View root = r.build();
        layOut(a, root);
        r.show(42);
        View box = r.boxForTest();
        int w = box.getWidth();
        drag(box, w * 0.5f, w * 0.45f);
        assertEquals("a nudge is not a turn", 42, r.pageForTest());
        // a tap, with no movement, hides the bars: the page is the whole of the screen
        long t = 200;
        box.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, w / 2f, 400, 0));
        box.dispatchTouchEvent(MotionEvent.obtain(t, t + 30, MotionEvent.ACTION_UP, w / 2f, 400, 0));
        assertEquals("and the page did not move", 42, r.pageForTest());
        // a tap hides the bars; it must not tear the page down. This used to assert `true`, which proved nothing.
        assertTrue("the page is still drawn after the tap",
                box.getWidth() > 0 && box.getHeight() > 0
                        && ((android.view.ViewGroup) box).getChildCount() > 0);
    }

    @Test public void theBookEndsWhereItEnds() throws Exception {
        MainActivity a = app();
        MushafReader r = reader(a);
        View root = r.build();
        layOut(a, root);
        r.show(1);
        View box = r.boxForTest();
        int w = box.getWidth();
        drag(box, w * 0.1f, w * 0.9f);
        assertEquals("there is nothing before the first page", 1, r.pageForTest());
        r.show(Mushaf.PAGES);
        drag(box, w * 0.9f, w * 0.1f);
        assertEquals("and nothing after the last", Mushaf.PAGES, r.pageForTest());
    }

    @Test public void eachControlGoesTheWayItPoints() throws Exception {
        MainActivity a = app();
        MushafReader r = reader(a);
        View root = r.build();
        layOut(a, root);
        r.show(42);
        View prev = r.prevForTest(), next = r.nextForTest();
        assertNotNull(prev);
        assertNotNull(next);
        // in an Arabic mushaf the page he is going to is the one on the left: the control at the left edge moves him
        // forward, and its arrow points that way. The right-hand control takes him back.
        assertTrue("the forward control is the left-hand one: next " + next.getLeft() + " prev " + prev.getLeft(),
                next.getLeft() < prev.getLeft());
        assertEquals("and it points left", "\u2039", ((android.widget.TextView) next).getText().toString());
        assertEquals("while the one that goes back points right", "\u203a",
                ((android.widget.TextView) prev).getText().toString());
        next.performClick();
        assertEquals("the left-hand control moves forward", 43, r.pageForTest());
        prev.performClick();
        prev.performClick();
        assertEquals("and the right-hand one moves back", 41, r.pageForTest());
    }
}
