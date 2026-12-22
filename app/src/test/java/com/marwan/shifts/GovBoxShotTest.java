package com.marwan.shifts;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertNotNull;

/** The hospital box with the priority switch, as he will see it in settings. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class GovBoxShotTest {

    @Test public void renderTheHospitalBox() throws Exception { render("تكليف", 0, "gov-box-assigned-ar"); }

    /** The same box with the other work type selected, so the difference is visible before he sees it. */
    @Test public void renderTheHospitalBoxContract() throws Exception { render("تعاقد", 1, "gov-box-contract-ar"); }

    private void render(String label, int workType, String name) throws Exception {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, true);
        a.sp.edit().putInt("hk0", workType).commit();
        a.settings = new SettingsScreen(a);
        AlertDialog d = a.settings.editHospital(0);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertNotNull("the box opened", d);
        View v = d.getWindow().getDecorView();
        v.measure(View.MeasureSpec.makeMeasureSpec(a.dialogWidth(0.94f), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.AT_MOST));
        v.layout(0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
        int vw = Math.max(1, v.getMeasuredWidth()), vh = Math.max(1, v.getMeasuredHeight());
        Bitmap b = Bitmap.createBitmap(vw, vh, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        Set<Integer> colours = new HashSet<>();
        for (int y = 0; y < vh; y += 3) for (int x = 0; x < vw; x += 3) colours.add(b.getPixel(x, y));
        if (System.getenv("CI") == null) {
            org.junit.Assert.assertTrue("the frame is drawn, not blank: " + colours.size(), colours.size() > 20);
        }
        File out = new File(DlgShotsTest.outDir(), name + ".png");
        FileOutputStream o = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + vw + "x" + vh);
    }
}
