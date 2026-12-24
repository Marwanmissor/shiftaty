package com.marwan.shifts;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The roster's two new actions and the sentence that comes with the delete, in both languages, so they can be read
 * before they are built (his voice note, 24 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RosterActionsShotTest {

    private static MainActivity seeded(String lang) {
        // the language is set before the activity is built: a pref written afterwards leaves the harness reading the
        // previous language, and the first pair of frames came out identical for that reason
        RuntimeEnvironment.setQualifiers(lang + (lang.equals("ar") ? "-rEG" : "") + "-w411dp-h891dp-xxhdpi");
        RosterDb.wipeForTest(RuntimeEnvironment.getApplication());
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear()
                .putString("hids", "0,1,2")
                .putString("h0", "صيدناوي").putString("he0", "Sednaoui").putInt("htu_0", 12).putString("hrs0", "1")
                .putString("h1", "الجوي").putString("he1", "Air Force").putInt("htu_1", 12).putString("hrs1", "1,2")
                .putString("h2", "المعادي").putString("he2", "Maadi").putInt("htu_2", 12).putString("hrs2", "2")
                .putInt("roster", 2).putString("rn2", "")
                .putString("lang", lang).commit();
        a.hidsC = null;
        return a;
    }

    private static void save(View v, int w, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.AT_MOST));
        int h = Math.max(v.getMeasuredHeight(), 200);
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        b.eraseColor(UiKit.skin().bg);
        v.draw(new Canvas(b));
        File d = new File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        FileOutputStream o = new FileOutputStream(new File(d, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name);
    }

    private static View lastDialog() {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        Dialog dlg = null;
        for (Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) dlg = d;
        if (dlg == null) throw new AssertionError("the sheet did not open");
        return dlg.getWindow().getDecorView();
    }

    private static void actions(String lang, String name) throws Exception {
        MainActivity a = seeded(lang);
        UiKit.applyTheme(a, MainActivity.THEME_DARK);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        a.rosterActions();
        save(lastDialog(), 1080, name);
    }

    private static void confirm(String lang, String name) throws Exception {
        MainActivity a = seeded(lang);
        UiKit.applyTheme(a, MainActivity.THEME_DARK);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        a.confirmDeleteRoster(2);
        save(lastDialog(), 1080, name);
    }

    private static void today(String lang, String name) throws Exception {
        MainActivity a = seeded(lang);
        UiKit.applyTheme(a, MainActivity.THEME_LIGHT);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(UiKit.skin().bg));
        if (a.fl != null) a.fl.setBackgroundColor(UiKit.skin().bg);
        a.tab = MainActivity.TAB_TODAY;
        a.render();
        if (a.tabBar != null) a.tabBar.refresh();
        EmptyStateShotTest.shot(a, name);
    }

    @Test public void actionsArabic() throws Exception { actions("ar", "roster-actions-ar"); }

    @Test public void actionsEnglish() throws Exception { actions("en", "roster-actions-en"); }

    @Test public void confirmArabic() throws Exception { confirm("ar", "roster-delete-ar"); }

    @Test public void confirmEnglish() throws Exception { confirm("en", "roster-delete-en"); }

    @Test public void todayArabic() throws Exception { today("ar", "today-empty-ar"); }

    @Test public void todayEnglish() throws Exception { today("en", "today-empty-en"); }
}
