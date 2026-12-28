package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.LinearLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The marks legend under the month, with «في الميعاد» added: one row, same type, the five untouched. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LegendShotTest {

    @Test public void theLegendFitsInOneRow() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.settings = new SettingsScreen(a);
        View key = new CalendarScreen(a).marksKey();
        int w = a.dialogWidth(0.94f);
        key.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.AT_MOST));
        key.layout(0, 0, key.getMeasuredWidth(), key.getMeasuredHeight());
        assertTrue("six entries", ((android.view.ViewGroup) key).getChildCount() == UiKit.ST_MARK.length + 1);
        // one row means every entry sits on the same baseline band: a wrapped line would double the height
        int oneLine = ((android.view.ViewGroup) key).getChildAt(0).getMeasuredHeight();
        assertTrue("the legend stays one row: " + key.getMeasuredHeight() + " vs " + oneLine,
                key.getMeasuredHeight() <= oneLine + a.dp(12));
        Bitmap b = Bitmap.createBitmap(Math.max(1, key.getMeasuredWidth()), Math.max(1, key.getMeasuredHeight()),
                Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFFFFFFFF);
        key.draw(c);
        File out = new File(DlgShotsTest.outDir(), "marks-legend-ar.png");
        FileOutputStream o = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT legend " + key.getMeasuredWidth() + "x" + key.getMeasuredHeight());
    }
}
