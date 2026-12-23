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

/** The look picker as he reads it: every family in its order, and one family in both its day and its night. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ThemePickerShotTest {

    @Test public void thePicker() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.settings = new SettingsScreen(a);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        a.settings.lookPage(root);
        root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2600, View.MeasureSpec.AT_MOST));
        root.layout(0, 0, root.getMeasuredWidth(), root.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(Math.max(1, root.getMeasuredWidth()), Math.max(1, root.getMeasuredHeight()),
                Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFFFFFFFF);
        root.draw(c);
        FileOutputStream o = new FileOutputStream(new File(DlgShotsTest.outDir(), "theme-picker-ar.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT picker " + root.getMeasuredWidth() + "x" + root.getMeasuredHeight()
                + " rows=" + ((LinearLayout) root.getChildAt(0)).getChildCount());
    }

    /** One family, both sides: «توقيت» by day and by night, the whole screen, so the type and the corners show. */
    @Test public void oneFamilyBothSides() throws Exception {
        for (int t : new int[]{16, 17}) {
            MainActivity a = ShotTest.open("ar", t, false);
            a.tab = 0;
            ThemeShotsTest.shot(a, "family-tawqit-" + (t == 16 ? "day" : "night") + "-ar");
        }
    }
}
