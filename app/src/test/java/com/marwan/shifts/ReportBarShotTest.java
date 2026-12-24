package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The report's hospital colour bar, drawn the way the PDF draws it, so the two positions can be looked at side by side
 * (the beta4 work order, item 4: he decides where the bar sits, not the report).
 *
 * Off the device there is no PDF writer, so the pages come out as bitmaps through the same drawing calls.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ReportBarShotTest {

    private static void shot(String lang) throws Exception {
        MainActivity a = PerHospitalShotTest.seeded(lang);
        Extras.pdfShots = new java.util.ArrayList<>();
        a.ex.reportPdfBuild();
        java.util.List<android.graphics.Bitmap> pages = Extras.pdfShots;
        Extras.pdfShots = null;
        if (pages.isEmpty()) throw new AssertionError("the report drew no page");
        int left = Math.round(Extras.barLeft(595));
        String name = "report-bar-" + lang + "-left" + left;
        java.io.File d = new java.io.File(System.getProperty("shots.dir", "/tmp/shots"));
        d.mkdirs();
        java.io.FileOutputStream o = new java.io.FileOutputStream(new java.io.File(d, name + ".png"));
        pages.get(0).compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name);
    }

    @Test public void arabic() throws Exception { shot("ar"); }

    @Test public void english() throws Exception { shot("en"); }
}
