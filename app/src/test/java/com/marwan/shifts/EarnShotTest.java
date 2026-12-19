package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import android.widget.LinearLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** Renders the earnings sheet and the hospital-type row in both languages, so each can be looked at, not assumed. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class EarnShotTest {

    static MainActivity seeded(String loc) {
        MainActivity a = ShotTest.open(loc, UiKit.THEME_LIGHT, true);
        ShotTest.seed(a);
        ShotTest.seedPrev(a);
        ShotTest.workToday(a);
        ShotTest.seedTargets(a);
        a.sp.edit().putString("rate", "400").putString("rate_0", "500").putString("rate_1", "300")
                .putInt("htu_0", 12).putInt("htu_1", 24).commit();
        a.setPayType(0, DataLayer.PAY_SHIFT);   // صيدناوي on a contract price, the other two on a salary
        a.setPayType(1, DataLayer.PAY_SALARY);
        a.hidsC = null;
        return a;
    }

    @Test public void theEarningsSheet() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            MainActivity a = seeded(loc);
            a.tab = 0;
            sheet(a, "earn-" + (loc.startsWith("ar") ? "ar" : "en"));
        }
    }

    /**
     * The pay row and the work-type tag in one frame, because that is where they can be confused: «خاص» is the work
     * type beside the hospital's name, and the pay row must not use that word at all.
     */
    @Test public void theHospitalTypeRow() throws Exception {
        for (String loc : new String[]{"ar-rEG", "en-rUS"}) {
            MainActivity a = seeded(loc);
            a.sp.edit().putInt("hk0", 1).putInt("hk1", 0).commit();
            a.openSettings();
            a.settings.page = SettingsScreen.PAGE_ROSTER;
            a.settings.sel = 1;
            a.render();
            ShotTest.shot(a, "htype-" + (loc.startsWith("ar") ? "ar" : "en"));
        }
    }

    /** The sheet is its own window, which the harness draws blank, so it is drawn where the dialog would put it. */
    static void sheet(MainActivity a, String name) throws Exception {
        a.render();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        View v = a.getWindow().getDecorView();
        int w = v.getWidth() > 0 ? v.getWidth() : 1233, h = v.getHeight() > 0 ? v.getHeight() : 2673;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        v.draw(c);
        Paint dim = new Paint();
        dim.setColor(Color.argb(150, 0, 0, 0));
        c.drawRect(0, 0, w, h, dim);
        LinearLayout box = a.dialogBox();
        a.ex.buildEarn(box, new android.app.AlertDialog[1]);
        int bw = a.dialogWidth(0.92f);
        box.measure(View.MeasureSpec.makeMeasureSpec(bw, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        box.layout(0, 0, bw, box.getMeasuredHeight());
        c.save();
        c.translate((w - bw) / 2f, (h - box.getMeasuredHeight()) / 2f);
        box.draw(c);
        c.restore();
        java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(ShotTest.outDir(), name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + w + "x" + h);
    }
}
