package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * The calendar's key: every state the grid can show carries a glyph, and each glyph is its own (his note on the
 * frames, 25 December - on time was the one entry with a colour and no mark, in both languages).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class CalendarLegendTest {

    private static void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    /**
     * The key's on-time entry, found by its glyph: the text that opens with the state's mark. Matching on the mark
     * rather than on the name keeps the test away from the bidi marks the Arabic string carries.
     */
    private static TextView onTimeEntry(View root) {
        List<TextView> all = new ArrayList<TextView>();
        collect(root, all);
        TextView found = null;
        for (TextView t : all) {
            if (!String.valueOf(t.getText()).trim().startsWith(UiKit.ST_ON_MARK)) continue;
            assertTrue("only one entry carries the on-time glyph", found == null);
            found = t;
        }
        return found;
    }

    @Test public void onTimeCarriesAGlyphOfItsOwnAtBothSizes() throws Exception {
        for (float scale : new float[]{1f, 1.3f}) {
            RuntimeEnvironment.getApplication().getResources().getConfiguration().fontScale = scale;
            View root = CalendarDirectionTest.build("ar");
            TextView onTime = onTimeEntry(root);
            assertNotNull("the key has an on-time entry at " + scale, onTime);
            String text = String.valueOf(onTime.getText());
            assertTrue("the entry reads its glyph first at " + scale + ": " + text, text.trim().startsWith(UiKit.ST_ON_MARK));
            assertTrue("the glyph is not a blank", UiKit.ST_ON_MARK.trim().length() > 0);
            for (String m : UiKit.ST_MARK)
                assertTrue("the on-time glyph is its own, not " + m.trim(), !m.trim().equals(UiKit.ST_ON_MARK));
            assertNotNull("the entry is laid out at " + scale, onTime.getLayout());
            assertEquals("the entry stays on one line at " + scale, 1, onTime.getLayout().getLineCount());
            System.out.println("KEY scale=" + scale + " h=" + onTime.getHeight() + " w=" + onTime.getWidth()
                    + " lineW=" + onTime.getLayout().getLineWidth(0) + " glyph=" + (int) UiKit.ST_ON_MARK.charAt(0));
        }
        RuntimeEnvironment.getApplication().getResources().getConfiguration().fontScale = 1f;
    }
}
