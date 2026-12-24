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
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

/**
 * The ayah is drawn at the size it asks for (reviewer low list).
 *
 * It asked for 19sp and the interface's type scale took it down to its body step, 15sp, which is small for a line
 * carrying the full tashkeel. The Quran page is scripture, not interface text, so it keeps its own size.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class QuranTypeSizeTest {

    private static void texts(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) texts(g.getChildAt(i), out);
        }
    }

    @Test public void theAyahIsNineteenSpNotTheBodyStep() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        a.sp.edit().putString(Quran.POS_KEY, Quran.store(112, 1)).commit();
        QuranReader r = new QuranReader(a);
        View root = r.build();
        assertNotNull(root);
        int w = a.dp(360), h = a.dp(640);
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        List<TextView> all = new ArrayList<>();
        texts(root, all);
        float want = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 19,
                        a.getResources().getDisplayMetrics());
        float body = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, UiKit.T_BODY,
                        a.getResources().getDisplayMetrics());
        boolean found = false;
        for (TextView t : all) {
            // the ayah is the one that closes with its number in the mushaf's own brackets
            if (!t.getText().toString().contains("\uFD3F")) continue;
            found = true;
            assertEquals("the ayah is drawn at 19sp, not the interface's body step",
                    want, t.getTextSize(), 0.5f);
            assertTrue("and that is not the step it used to be cut to", t.getTextSize() > body);
        }
        assertTrue("the page drew an ayah", found);
    }
}
