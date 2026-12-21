package com.marwan.shifts;

import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/** The widget with four hospitals on one day, both languages, two sizes: what a full roster looks like. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetFourShotTest {

    static void shoot(String lang, int layout, int wDp, int hDp, String name) throws Exception {
        MainActivity a = HospitalsMatrixTest.open(4, lang, 0);
        String today = a.key(a.today());
        List<int[]> l = new ArrayList<int[]>();
        for (int h = 0; h < 4; h++) l.add(new int[]{0, h, 0, 0});
        a.db().putRaw("d_" + today, ShiftStore.encode(l));
        a.hidsC = null;
        a.render();
        View decor = WidgetMatrixTest.draw(a, layout, wDp, hDp);
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(a.dp(wDp), a.dp(hDp), android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(b);
        c.drawColor(0xFFE8EBF2);
        decor.draw(c);
        File out = new File(ThemeShotsTest.outDir(), name + ".png");
        FileOutputStream o = new FileOutputStream(out);
        b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    @Test public void fourHospitalsAr() throws Exception {
        shoot("ar", R.layout.widget, 320, 130, "four-widget-ar");
        shoot("ar", R.layout.widget_l, 320, 250, "four-widget-l-ar");
    }

    @Test public void fourHospitalsEn() throws Exception {
        shoot("en", R.layout.widget, 320, 130, "four-widget-en");
    }
}
