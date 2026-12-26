package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The look page as one list of complete looks: no palette grid above a template section, one choice per card. This is
 * the layout to look at before it is built - the cards are the real preset cards, the page is not wired yet.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LookOneListFramesTest {

    static File dir() {
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        return d;
    }

    @Test public void oneList() throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(a.skin().bg);
        page.setPadding(a.dp(14), a.dp(14), a.dp(14), a.dp(14));

        TextView title = a.tv("المظهر", 20, a.skin().txt, true);
        page.addView(title, new LinearLayout.LayoutParams(-1, -2));
        TextView sub = a.tv("كل شكل بيلوّن وبيشكّل الأبليكيشن كله", 12, a.skin().muted, false);
        sub.setPadding(0, a.dp(4), 0, a.dp(10));
        page.addView(sub);
        page.addView(PresetPicker.grid(a), new LinearLayout.LayoutParams(-1, -2));

        // the side he is on stays one control under the list
        LinearLayout seg = new LinearLayout(a);
        seg.setGravity(Gravity.CENTER);
        seg.setPadding(0, a.dp(14), 0, 0);
        for (String w : new String[]{"نهار", "ليل", "حسب النظام"}) {
            TextView t = a.tv(w, 13, a.skin().muted, false);
            t.setPadding(a.dp(14), a.dp(8), a.dp(14), a.dp(8));
            seg.addView(t);
        }
        page.addView(seg, new LinearLayout.LayoutParams(-1, -2));

        int w = Math.round(411 * a.getResources().getDisplayMetrics().density);
        page.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        page.layout(0, 0, w, page.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(w, page.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
        page.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(dir(), "look-one-list-ar.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("ONELIST " + w + "x" + page.getMeasuredHeight());
    }
}
