package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The index pill in the reader's top bar opens the index.
 *
 * It was wired to a field nothing ever set: MushafIndex.open kept the reader and the reader was never told about the
 * index, so the button he presses to jump to a surah did nothing at all (Gemini raised it, 25 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafIndexButtonTest {

    /** The pill carrying this label, or null. */
    static View pill(View v, String label) {
        if (v instanceof TextView && label.contentEquals(((TextView) v).getText())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = pill(g.getChildAt(i), label);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    @Test public void theIndexPillOpensTheIndexOnThisReader() throws Exception {
        MainActivity a = MushafReaderTest.app();
        MushafReader r = MushafReaderTest.reader(a);
        View root = r.build();
        MushafReaderTest.layOut(a, root);
        r.show(42);
        View idx = pill(root, Loc.s(R.string.mushaf_index));
        assertNotNull("the top bar carries the index pill", idx);
        assertNull("nothing is wired before he asks for it", r.indexScreen());

        idx.performClick();

        MushafIndex opened = r.indexScreen();
        assertNotNull("the pill opens an index", opened);
        idx.performClick();
        assertSame("and a second tap opens the same one, not a copy", opened, r.indexScreen());
    }
}
