package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The new roster's hospital page, drawn in both languages and both lights so it can be looked at without a phone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class EmptyRosterShotTest {

    private static void draw(String lang, int theme, String name) throws Exception {
        // the theme is applied before the activity is made, the way ThemeShotsTest does it: applying it afterwards
        // leaves the window on the previous background, and a dark frame came out light with its title invisible
        MainActivity a = ThemeShotsTest.open(theme, lang, 0);
        // the theme is applied here and not only through the prefs: the harness follows the phone's own light mode,
        // so a dark frame came out light. The window takes the skin's background with it, or the page sits on the
        // previous one and its ink disappears into it
        UiKit.applyTheme(a, theme);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        a.startEmptyRoster();
        a.render();
        EmptyStateShotTest.shot(a, name);
    }

    @Test public void arabicLight() throws Exception { draw("ar", MainActivity.THEME_LIGHT, "empty-roster-ar-light"); }

    @Test public void arabicDark() throws Exception { draw("ar", MainActivity.THEME_DARK, "empty-roster-ar-dark"); }

    @Test public void englishLight() throws Exception { draw("en", MainActivity.THEME_LIGHT, "empty-roster-en-light"); }

    @Test public void englishDark() throws Exception { draw("en", MainActivity.THEME_DARK, "empty-roster-en-dark"); }

    /**
     * The whole hospital step in one frame: «ضيف مستشفى تاني» under the last hospital and «يلا بينا نحط الشفتات» at the
     * foot. The phone-sized capture stops at the fold, and both of those sit below it.
     */
    private static void drawWhole(String lang, String name) throws Exception {
        MainActivity a = ThemeShotsTest.open(MainActivity.THEME_LIGHT, lang, 0);
        UiKit.applyTheme(a, MainActivity.THEME_LIGHT);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        a.startEmptyRoster();
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        android.view.View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1080;
        v.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(3000, android.view.View.MeasureSpec.AT_MOST));
        int h = Math.max(v.getMeasuredHeight(), 800);
        v.layout(0, 0, w, h);
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
        v.draw(new android.graphics.Canvas(b));
        java.io.File d = new java.io.File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(d, name + ".png"));
        b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name);
    }

    @Test public void arabicWhole() throws Exception { draw("ar", MainActivity.THEME_LIGHT, "empty-flow-ar"); }

    @Test public void englishWhole() throws Exception { draw("en", MainActivity.THEME_LIGHT, "empty-flow-en"); }
}
