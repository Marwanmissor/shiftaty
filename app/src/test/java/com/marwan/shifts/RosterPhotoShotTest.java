package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The roster photo beside each hospital: the Settings row and the calendar card both carry the camera, filled in the
 * accent when this month's photo is there. Rendered in both languages so the pictures can be looked at.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class RosterPhotoShotTest {

    /** A stand-in for the roster a hospital posts: a grid of shift cells, drawn so the viewer has something real. */
    static void writePhoto(MainActivity a, int hid) throws Exception {
        File f = RosterPhoto.file(a, hid, Sync.monthKey(a.periodStart()));
        File dir = f.getParentFile();
        if (dir != null && !dir.exists()) dir.mkdirs();
        Bitmap bm = Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bm);
        c.drawColor(Color.WHITE);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF223344);
        p.setTextSize(34);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        c.drawText("ROSTER 12/2026", 40, 70, p);
        p.setStrokeWidth(2);
        for (int row = 0; row < 12; row++) {
            for (int col = 0; col < 7; col++) {
                float x = 40 + col * 92, y = 110 + row * 66;
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0xFF99A2B0);
                c.drawRect(x, y, x + 88, y + 62, p);
                p.setStyle(Paint.Style.FILL);
                p.setTextSize(24);
                p.setColor(0xFF334455);
                c.drawText("" + (row + 1), x + 8, y + 40, p);
            }
        }
        try (FileOutputStream out = new FileOutputStream(f)) { bm.compress(Bitmap.CompressFormat.JPEG, 85, out); }
    }

    private MainActivity seeded(String lang, boolean withPhoto) throws Exception {
        MainActivity a = ShotTest.open(lang, MainActivity.THEME_LIGHT, false);
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى النور")
                .putInt("htu_0", 12).putString("lang", lang).putInt("theme", MainActivity.THEME_LIGHT).commit();
        a.hidsC = null;
        a.tab = 0;
        UiKit.RTL = !"en".equals(lang);
        // the photo folder outlives one test method, so a render without a photo has to say so
        File f = RosterPhoto.file(a, 0, Sync.monthKey(a.periodStart()));
        if (f.exists()) f.delete();
        if (withPhoto) writePhoto(a, 0);
        return a;
    }

    @Test public void theSettingsRowCarriesTheCamera() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = seeded(lang, true);
            a.openSettings();
            EmptyStateShotTest.shot(a, "photo-settings-" + lang);
        }
    }

    @Test public void theCalendarCardCarriesTheCamera() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            MainActivity a = seeded(lang, true);
            a.tab = 1;
            EmptyStateShotTest.shot(a, "photo-cal-" + lang);
        }
    }

    /** The hospitals card on its own, which is where the row's camera sits, with and without a photo. */
    @Test public void theHospitalsCardShowsBothStates() throws Exception {
        for (String lang : new String[]{"ar", "en"}) for (boolean photo : new boolean[]{true, false}) {
            MainActivity a = seeded(lang, photo);
            if (a.settings == null) a.openSettings();
            android.widget.LinearLayout root = new android.widget.LinearLayout(a);
            root.setOrientation(android.widget.LinearLayout.VERTICAL);
            root.setPadding(a.dp(14), a.dp(14), a.dp(14), a.dp(14));
            root.setBackgroundColor(UiKit.skin().bg);
            root.addView(a.settings.hospCard());
            a.setContentView(root);
            capture(a, root, "photo-card-" + lang + (photo ? "-with" : "-without"));
        }
    }

    /** The same measure, draw and write the other render tests use, on a view the test owns. */
    static void capture(MainActivity a, android.view.View v, String name) throws Exception {
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
        int w = 1080, h = Math.max(a.dp(400), v.getMeasuredHeight());
        v.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.AT_MOST));
        int hh = Math.max(a.dp(200), v.getMeasuredHeight());
        v.layout(0, 0, w, hh);
        Bitmap b = Bitmap.createBitmap(w, hh, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        java.io.File dir = new java.io.File("/tmp/shots");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new java.io.File(dir, name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    @Test public void theViewerOpensOnThePhoto() throws Exception {
        MainActivity a = seeded("ar", true);
        File f = RosterPhoto.file(a, 0, Sync.monthKey(a.periodStart()));
        PhotoViewer.show(a, 0, Sync.monthKey(a.periodStart()), f);
        // the photo is decoded on its own thread now, so the window opens when the bitmap is ready
        for (int i = 0; i < 60 && org.robolectric.shadows.ShadowDialog.getLatestDialog() == null; i++) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            if (org.robolectric.shadows.ShadowDialog.getLatestDialog() == null) Thread.sleep(50);
        }
        android.app.Dialog d = org.robolectric.shadows.ShadowDialog.getLatestDialog();
        org.junit.Assert.assertNotNull("the photo opens in a window of its own", d);
        org.junit.Assert.assertTrue("and it is showing", d.isShowing());
    }
}
