package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * A page that lands on the screen replaces the one before it, and the bitmap it replaces is released: the reader kept
 * every page it had ever shown, and the page it was showing was never let go of. A page that lands after he has turned
 * again is dropped instead of drawn over the page he is on.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafPageBitmapTest {

    static Bitmap page(int ink) {
        Bitmap b = Bitmap.createBitmap(20, 30, Bitmap.Config.ARGB_8888);
        b.eraseColor(ink);
        return b;
    }

    @Test public void thePageItReplacesIsReleased() throws Exception {
        MainActivity a = MushafReaderTest.app();
        MushafReader r = MushafReaderTest.reader(a);
        MushafReaderTest.layOut(a, r.build());
        int on = r.pageNow();
        Bitmap one = page(0xFF112233), two = page(0xFF445566);
        r.apply(on, one);
        assertEquals("the first page is on screen", one, r.shownPage());
        r.apply(on, two);
        assertEquals("and the second replaces it", two, r.shownPage());
        assertTrue("the first is released, not kept for the life of the reader", one.isRecycled());
    }

    @Test public void aPageThatLandsAfterHeHasTurnedIsDropped() throws Exception {
        MainActivity a = MushafReaderTest.app();
        MushafReader r = MushafReaderTest.reader(a);
        MushafReaderTest.layOut(a, r.build());
        int on = r.pageNow();
        Bitmap one = page(0xFF112233);
        r.apply(on, one);
        Bitmap late = page(0xFF778899);
        r.apply(on + 1, late);          // the page he turned to before this one landed
        assertEquals("the page he is on is not overwritten", one, r.shownPage());
        assertTrue("and the late bitmap is released", late.isRecycled());
    }

    @Test public void aPageWithNoImageLeavesTheWordInPlace() throws Exception {
        MainActivity a = MushafReaderTest.app();
        MushafReader r = MushafReaderTest.reader(a);
        MushafReaderTest.layOut(a, r.build());
        r.apply(r.pageNow(), null);
        assertNull("no bitmap, and the reader says so in words", r.shownPage());
    }

    /**
     * A page that lands after the reader is gone touches nothing: the views are detached by then, and setting a
     * drawable on them on some devices is a crash rather than a no-op. The bitmap it brought is released instead.
     */
    @Test public void aPageThatLandsAfterTheReaderIsGoneTouchesNothing() throws Exception {
        MainActivity a = MushafReaderTest.app();
        MushafReader r = MushafReaderTest.reader(a);
        MushafReaderTest.layOut(a, r.build());
        int on = r.pageNow();
        a.finish();
        Bitmap late = page(0xFFAABBCC);
        r.apply(on, late);
        assertNull("nothing is put on screen after the reader is gone", r.shownPage());
        assertTrue("and the bitmap it carried is released", late.isRecycled());
    }

    /** Closing the reader lets go of the page it was showing: a megabyte kept for a screen that is gone. */
    @Test public void closingTheReaderReleasesThePage() throws Exception {
        MainActivity a = MushafReaderTest.app();
        MushafReader r = MushafReaderTest.reader(a);
        MushafReaderTest.layOut(a, r.build());
        Bitmap one = page(0xFF112233);
        r.apply(r.pageNow(), one);
        assertEquals("the page is on screen", one, r.shownPage());
        r.releaseShown();
        assertNull("and it is let go when the reader closes", r.shownPage());
        assertTrue("with its bitmap released", one.isRecycled());
    }

    /**
     * The race the second read found: back closes the reader while a page is still decoding, the activity is still
     * alive, so the page used to be drawn onto a dismissed reader and never released. The reader is shut, and a page
     * that lands after that is released instead of drawn.
     */
    @Test public void aPageThatLandsAfterHeClosedTheReaderIsReleasedNotDrawn() throws Exception {
        MainActivity a = MushafReaderTest.app();
        MushafReader r = MushafReaderTest.reader(a);
        MushafReaderTest.layOut(a, r.build());
        int on = r.pageNow();
        r.releaseShown();                 // the dismiss listener: the reader is shut, the activity is not
        Bitmap late = page(0xFF00FF11);
        r.apply(on, late);
        assertNull("nothing is drawn onto a reader he has closed", r.shownPage());
        assertTrue("and the bitmap it carried is released", late.isRecycled());
    }
}
