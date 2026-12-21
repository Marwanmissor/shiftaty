package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The same sentence three ways: the shipped shift-count figure (which has carried the isolation for months), the new
 * plain figure, and a figure with no isolation at all. If the first and second show the same mark and the third does
 * not, the mark is the renderer's, not the change's.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DecimalOrderShotTest {

    @Test public void beforeAndAfter() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(Color.WHITE);
        col.setPadding(30, 30, 30, 30);
        String plain = Extras.arDigits("12.5".replace(".", Loc.s(R.string.s285)));
        col.addView(line(a, "1 بدون عزل: التارجت " + plain + " شيفت"), lp());
        col.addView(line(a, "2 العدد القديم اللي بيشتغل من زمان: التارجت " + DataLayer.unitNum(12.5) + " شيفت"), lp());
        col.addView(line(a, "3 العدد الجديد: التارجت " + DataLayer.numLoc(12.5) + " شيفت"), lp());
        col.addView(line(a, "4 النسبة بدون عزل: اتحسب " + plain + "% من الشهر"), lp());
        col.addView(line(a, "5 النسبة بالعزل: اتحسب " + Loc.num("12.5") + "% من الشهر"), lp());
        int w = 1000, h = 800;
        col.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        int vh = Math.max(col.getMeasuredHeight(), 200);
        col.layout(0, 0, w, vh);
        Bitmap b = Bitmap.createBitmap(w, vh, Bitmap.Config.ARGB_8888);
        b.eraseColor(0xFFFFFFFF);
        col.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, "decimal-order-ar.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT decimal-order-ar");
    }

    private static LinearLayout.LayoutParams lp() { return new LinearLayout.LayoutParams(-1, -2); }

    private static TextView line(MainActivity a, String t) {
        TextView v = new TextView(a);
        v.setText(t);
        v.setTextSize(20);
        v.setTextColor(Color.BLACK);
        v.setPadding(0, 8, 0, 8);
        return v;
    }
}
