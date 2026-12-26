package com.marwan.shifts;

import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

/** The roster sheet as he sees it: three rosters, a delete on each row, and the line that says a row can be held. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RosterSheetShotTest {

    @Test public void theSheet() throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        // three rosters exist when hospitals sit in them: roster 1 holds the first hospital, 2 and 3 the second
        java.util.List<Integer> hs = a.allHids();
        android.content.SharedPreferences.Editor e = a.sp.edit();
        if (!hs.isEmpty()) e.putString("hrs" + hs.get(0), "1,2");
        if (hs.size() > 1) e.putString("hrs" + hs.get(1), "1,3");
        e.commit();
        a.rosterMenu();
        DlgShotsTest.shotDialog((android.app.AlertDialog) ShadowDialog.getLatestDialog(), "roster-sheet-ar");
        // and the Today line the capsule came off
        a.tab = 0;
        a.render();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        View decor = a.getWindow().getDecorView();
        int w = decor.getWidth() > 0 ? decor.getWidth() : 1080, h = decor.getHeight() > 0 ? decor.getHeight() : 2200;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
        decor.draw(new android.graphics.Canvas(b));
        java.io.FileOutputStream o = new java.io.FileOutputStream(
                new java.io.File(DlgShotsTest.outDir(), "today-roster-line-ar.png"));
        b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("ROSTERSHOT done");
    }

    /** One roster left: the delete is disabled and the sheet says why. */
    @Test public void theSheetWithOneRoster() throws Exception {
        MainActivity a = ShotTest.open("ar-rEG", UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        a.rosterMenu();
        DlgShotsTest.shotDialog((android.app.AlertDialog) ShadowDialog.getLatestDialog(), "roster-sheet-one-ar");
    }
}
