package com.marwan.shifts;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

/**
 * The export sheet as it will look with the roster switcher and the hospital ticks, drawn by the app itself at a
 * three-hospital roster. It is the shape he asked to see before the export is wired to the selection.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ExportScreenShotTest {

    @Before public void fresh() { RosterDb.reset(); }

    static File outDir() { File d = new File(System.getProperty("shots.dir", "/tmp/shots")); d.mkdirs(); return d; }

    static AlertDialog last() {
        java.util.List<android.app.Dialog> all = ShadowDialog.getShownDialogs();
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i) instanceof AlertDialog) return (AlertDialog) all.get(i);
        return null;
    }

    static void shot(AlertDialog d, String name) throws Exception {
        View v = d.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(2200, View.MeasureSpec.AT_MOST));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(Math.max(1, v.getMeasuredWidth()), Math.max(1, v.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        FileOutputStream o = new FileOutputStream(new File(outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    static void run(String lang, int theme) throws Exception {
        // one fixture for the whole set: roster 1 holds صيدناوي and الجوي, roster 2 holds صيدناوي, الرحمة and الحياة
        // the language is fixed when the screen is opened, so the fixture is opened in it: setting the pref afterwards
        // left the English shot drawing Arabic
        MainActivity a = ExportRosterSwitchTest.twoRosters(lang, theme);
        UiKit.applyTheme(a, theme);
        String tag = lang + (theme == UiKit.THEME_DARK ? "-dark" : "-light");
        a.expRoster = 1;
        a.resetPick();
        a.exportDialog();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shot(last(), "export-screen-" + tag);
    }

    /** Two rosters with different hospitals, the sheet on each: the names, the ticks and the preview follow. */
    @Test public void twoRostersArabic() throws Exception { pair("ar", "ar-light", UiKit.THEME_LIGHT); }
    @Test public void twoRostersEnglish() throws Exception { pair("en", "en-light", UiKit.THEME_LIGHT); }
    @Test public void twoRostersArabicDark() throws Exception { pair("ar", "ar-dark", UiKit.THEME_DARK); }

    static void pair(String lang, String tag, int theme) throws Exception {
        MainActivity a = ExportRosterSwitchTest.twoRosters(lang, theme);
        UiKit.applyTheme(a, theme);
        a.expRoster = 1;
        a.resetPick();
        a.exportDialog();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shot(last(), "export-roster1-" + tag);
        // the switch, from inside the sheet
        a.expRoster = 2;
        a.resetPick();
        a.expPick.remove(Integer.valueOf(3));
        a.exportDialog();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shot(last(), "export-roster2-" + tag);
    }

    /** One hospital ticked: the sheet as it looks with a single card, and the page whose rows fill the sheet. */
    @Test public void oneHospital() throws Exception {
        MainActivity a = ExportRosterSwitchTest.twoRosters();
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        a.expRoster = 1;
        a.resetPick();
        a.expPick.retainAll(java.util.Collections.singleton(Integer.valueOf(0)));
        a.exportDialog();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shot(last(), "export-one-ar-light");
        // the printed page itself, at the file's own size, for the one-hospital sheet
        android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(1754, 1240, android.graphics.Bitmap.Config.ARGB_8888);
        a.drawRoster(new android.graphics.Canvas(bm), 1754, 1240, true);
        FileOutputStream o = new FileOutputStream(new File(outDir(), "export-one-page.png"));
        bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    /**
     * Four cards on one page, drawn through the export path from a roster that really holds four hospitals: a page
     * fed a hand-made list of ids printed hospitals from two rosters at once, which is the defect this export fixed.
     */
    @Test public void fourHospitals() throws Exception {
        MainActivity a = ExportRosterSwitchTest.twoRosters();
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        android.content.SharedPreferences.Editor e = a.sp.edit();
        for (int h = 0; h < 4; h++) DataLayer.setRosters(e, h, java.util.Arrays.asList(1, 2, 3));
        e.putInt("roster", 3);
        e.commit();
        a.hidsC = null;
        a.render();
        a.expRoster = 3;
        a.resetPick();
        assertEquals("the third roster really holds four hospitals", 4, a.expPick.size());
        a.exportDialog();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shot(last(), "export-four-ar-light");
        android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(1754, 1240, android.graphics.Bitmap.Config.ARGB_8888);
        a.drawRoster(new android.graphics.Canvas(bm), 1754, 1240, true);
        FileOutputStream o = new FileOutputStream(new File(outDir(), "export-page-4.png"));
        bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    /** Nothing ticked: the three actions dim and the sheet says why under them. */
    @Test public void nothingTicked() throws Exception {
        MainActivity a = ExportRosterSwitchTest.twoRosters();
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        a.expRoster = 1;
        a.resetPick();
        a.expPick.clear();
        a.exportDialog();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shot(last(), "export-none-ar-light");
    }

    /** The file is written: it says so and offers open or share, instead of jumping into the share sheet. */
    @Test public void fileReady() throws Exception {
        MainActivity a = ExportRosterSwitchTest.twoRosters();
        UiKit.applyTheme(a, UiKit.THEME_LIGHT);
        java.io.File f = new java.io.File(a.getCacheDir(), "export/roster-r1-2026-12.pdf");
        f.getParentFile().mkdirs();
        try (FileOutputStream o = new FileOutputStream(f)) { o.write(new byte[]{'%', 'P', 'D', 'F'}); }
        a.exportDone(f, true);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        shot(last(), "export-done-ar-light");
    }

    @Test public void arabicLight() throws Exception { run("ar", UiKit.THEME_LIGHT); }
    @Test public void englishLight() throws Exception { run("en", UiKit.THEME_LIGHT); }
    @Test public void arabicDark() throws Exception { run("ar", UiKit.THEME_DARK); }
    @Test public void englishDark() throws Exception { run("en", UiKit.THEME_DARK); }
}
