package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The widget drawn the way a launcher draws it: inflated into a real window, so the row's width and its direction
 * resolve the way they do on the phone instead of against a placeholder.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetFaithfulShotTest {

    static void shoot(String lang, int layout, int wDp, int hDp, String name) throws Exception {
        MainActivity a = WidgetShotTest.seeded(lang);
        android.widget.RemoteViews rv = ShiftWidget.render(a, ShiftWidget.load(a), layout);
        FrameLayout host = new FrameLayout(a);
        View v = rv.apply(a, host);
        host.addView(v, new FrameLayout.LayoutParams(a.dp(wDp), a.dp(hDp)));
        a.setContentView(host);
        View decor = a.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(a.dp(wDp), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(a.dp(hDp), View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, a.dp(wDp), a.dp(hDp));
        Bitmap b = Bitmap.createBitmap(a.dp(wDp), a.dp(hDp), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFFE8EBF2);
        decor.draw(c);
        File out = new File(ThemeShotsTest.outDir(), name + ".png");
        FileOutputStream o = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    @Test public void miniAr() throws Exception { shoot("ar", R.layout.widget_xs, 150, 70, "faithful-xs-ar"); }

    @Test public void miniEn() throws Exception { shoot("en", R.layout.widget_xs, 150, 70, "faithful-xs-en"); }
}
