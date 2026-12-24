package com.marwan.shifts;

import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * A field looks like a field (his voice note, 24 December).
 *
 * In «مخصص» the hour and minute fields read as two plain words in the middle of the line: the outline the shape pass
 * took away was the only thing that made them boxes. With the outline off a field carries a fill of its own, deeper
 * than the card behind it, so the box is still a box without a line.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FieldLookTest {

    private static int lum(int p) {
        int r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
        return (r * 2126 + g * 7152 + b * 722) / 10000;
    }

    @Test public void theFieldIsDarkerThanTheCardItSitsOn() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(a.dp(10), a.dp(10), a.dp(10), a.dp(10));
        row.setBackgroundColor(UiKit.skin().card);
        EditText f = a.field("", true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(a.dp(120), a.dp(48));
        row.addView(f, lp);
        row.measure(View.MeasureSpec.makeMeasureSpec(a.dp(240), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(a.dp(80), View.MeasureSpec.EXACTLY));
        row.layout(0, 0, row.getMeasuredWidth(), row.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(row.getMeasuredWidth(), row.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
        row.draw(new Canvas(b));
        // the middle of the field against the card just outside it
        int inside = lum(b.getPixel(a.dp(60), a.dp(34)));
        int card = lum(b.getPixel(a.dp(4), a.dp(34)));
        assertTrue("the field's own fill is darker than the card: " + inside + " against " + card,
                inside < card - 4);
    }
}
