package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The app's one switch, as frames to look at: the same row in both languages and both states, and one frame on a dark
 * preset so the on-colour can be seen there too. Two rows are drawn, one from the settings page and one from the
 * first run's alerts page, to show they are the same control now.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SwitchFramesTest {

    private static void frame(String name, String locale, int theme, boolean on) throws Exception {
        MainActivity a = ShotTest.openQ(locale + "-w411dp-h891dp-xxhdpi", theme, true);
        UiKit.applyTheme(a, theme);
        final boolean[] st = {on};
        SettingsScreen ss = new SettingsScreen(a);

        android.widget.LinearLayout page = new android.widget.LinearLayout(a);
        page.setOrientation(android.widget.LinearLayout.VERTICAL);
        page.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(12));

        android.widget.TextView k1 = a.tv("1  " + Loc.s(R.string.auto_backup), UiKit.T_SMALL, a.sk().muted, false);
        page.addView(k1);
        page.addView(a.switchRow(Loc.s(R.string.auto_backup), st));

        android.widget.TextView k2 = a.tv("2  " + Loc.s(R.string.az_set), UiKit.T_SMALL, a.sk().muted, false);
        k2.setPadding(0, a.dp(14), 0, 0);
        page.addView(k2);
        android.widget.LinearLayout row2 = new android.widget.LinearLayout(a);
        row2.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row2.setMinimumHeight(a.dp(48));
        row2.addView(a.tv(Loc.s(R.string.az_set), 14, a.sk().txt, false), new android.widget.LinearLayout.LayoutParams(0, -2, 1));
        row2.addView(ss.toggle(on, v -> {}));
        page.addView(row2);

        Loc.applyDirection(page);
        page.setBackgroundColor(a.sk().bg);

        int w = 1080;
        page.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = Math.max(page.getMeasuredHeight(), 1);
        page.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        b.eraseColor(a.sk().bg);
        page.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + w + "x" + h);
    }

    @Test public void frames() throws Exception {
        frame("sw-1-en-off", "en-rUS", UiKit.THEME_LIGHT, false);
        frame("sw-2-en-on", "en-rUS", UiKit.THEME_LIGHT, true);
        frame("sw-3-ar-off", "ar-rEG", UiKit.THEME_LIGHT, false);
        frame("sw-4-ar-on", "ar-rEG", UiKit.THEME_LIGHT, true);
        frame("sw-5-ar-on-dark", "ar-rEG", UiKit.THEME_DARK, true);
    }
}
