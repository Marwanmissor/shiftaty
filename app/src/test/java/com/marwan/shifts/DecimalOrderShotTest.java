package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** The same sentence with a decimal figure, written the old way and the new way, side by side. */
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
        String oldWay = Extras.arDigits("12.5".replace(".", Loc.s(R.string.s285)));
        TextView before = new TextView(a);
        before.setText("قبل: التارجت " + oldWay + " شيفت في الشهر");
        before.setTextSize(22);
        before.setTextColor(Color.BLACK);
        TextView after = new TextView(a);
        after.setText("بعد: التارجت " + Loc.num("12.5") + " شيفت في الشهر");
        after.setTextSize(22);
        after.setTextColor(Color.BLACK);
        col.addView(before, new LinearLayout.LayoutParams(-1, -2));
        col.addView(after, new LinearLayout.LayoutParams(-1, -2));
        TextView pctOld = new TextView(a);
        pctOld.setText("قبل: اتحسب " + oldWay + "% من الشهر");
        pctOld.setTextSize(22);
        pctOld.setTextColor(Color.BLACK);
        TextView pctNew = new TextView(a);
        pctNew.setText("بعد: اتحسب " + Loc.num("12.5") + "% من الشهر");
        pctNew.setTextSize(22);
        pctNew.setTextColor(Color.BLACK);
        col.addView(pctOld, new LinearLayout.LayoutParams(-1, -2));
        col.addView(pctNew, new LinearLayout.LayoutParams(-1, -2));
        int w = 1000, h = 400;
        col.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        col.layout(0, 0, w, Math.max(col.getMeasuredHeight(), 200));
        Bitmap b = Bitmap.createBitmap(w, Math.max(col.getMeasuredHeight(), 200), Bitmap.Config.ARGB_8888);
        b.eraseColor(0xFFFFFFFF);
        col.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, "decimal-order-ar.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT decimal-order-ar");
    }
}
