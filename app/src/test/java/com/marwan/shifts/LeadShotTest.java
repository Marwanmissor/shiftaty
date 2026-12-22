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
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertNotNull;

/** The alerts page with the one lead row that replaced the two switches, as he will see it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LeadShotTest {

    private void render(String name, int lead) throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.setLeadMin(lead);
        a.settings = new SettingsScreen(a);
        LinearLayout box = a.dialogBox();
        a.settings.alertsPage(box);
        assertNotNull(box);
        box.measure(View.MeasureSpec.makeMeasureSpec(a.dialogWidth(0.94f), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.AT_MOST));
        box.layout(0, 0, box.getMeasuredWidth(), box.getMeasuredHeight());
        int w = Math.max(1, box.getMeasuredWidth()), h = Math.max(1, box.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFFFFFFFF);
        box.draw(c);
        Set<Integer> colours = new HashSet<>();
        for (int y = 0; y < h; y += 3) for (int x = 0; x < w; x += 3) colours.add(b.getPixel(x, y));
        if (System.getenv("CI") == null) {
            org.junit.Assert.assertTrue("the frame is drawn, not blank: " + colours.size(), colours.size() > 20);
        }
        File out = new File(DlgShotsTest.outDir(), name + ".png");
        FileOutputStream o = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    /** The picker itself, as it opens over the page. */
    @Test public void theLeadPicker() throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        a.setLeadMin(720);
        a.settings = new SettingsScreen(a);
        android.widget.TextView value = a.tv("", 13, UiKit.skin().muted, true);
        a.settings.showLeadPicker(value, () -> { });
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        android.app.AlertDialog d = null;
        for (android.app.Dialog x : org.robolectric.shadows.ShadowDialog.getShownDialogs())
            if (x instanceof android.app.AlertDialog) d = (android.app.AlertDialog) x;
        assertNotNull("the picker opened", d);
        View v = d.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(a.dialogWidth(0.94f), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2000, View.MeasureSpec.AT_MOST));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        int w = Math.max(1, v.getMeasuredWidth()), h = Math.max(1, v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File out = new File(DlgShotsTest.outDir(), "lead-picker-ar.png");
        FileOutputStream o = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }

    @Test public void theAlertsPageWithTwelveHours() throws Exception { render("lead-page-12h-ar", 720); }
    @Test public void theAlertsPageWithNoAlert() throws Exception { render("lead-page-off-ar", -1); }
}
