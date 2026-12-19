package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Renders the three exports off-device so they can be looked at: the month report PDF, the roster image and the
 * month story. Test-only, like ShotTest; writes into -Dshots.dir.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ExportShotTest {

    static void png(Bitmap bm, String name) throws Exception {
        File f = new File(ShotTest.outDir(), name);
        FileOutputStream o = new FileOutputStream(f);
        bm.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("wrote " + f.getAbsolutePath() + " " + f.length());
    }

    @Test public void rendersTheThreeExports() throws Exception {
        MainActivity a = ShotTest.open("ar", 0, true);
        // his own two targets in hours at a 12-hour unit: 17 and 21 shifts
        a.sp.edit().putInt("htl_0", 180).putInt("htl_1", 204).commit();
        // the wishes roster first, then the actual one, so both exports have their own month
        a.reqMode = true;
        ShotTest.seed(a);
        a.reqMode = false;
        ShotTest.seed(a);
        for (int h : a.hids()) System.out.println("CARD " + h + " " + a.hospName(h) + " target=" + a.target(h).value() + " unit=" + a.unitOf(h));
        // the month report PDF: off-device the framework has no PDF writer, so the same Doc drawing calls go
        // onto one bitmap per page, which is what the PDF would print
        Extras.pdfShots = new java.util.ArrayList<>();
        a.ex.reportPdfBuild();
        int n = Extras.pdfShots.size();
        for (int i = 0; i < n; i++) png(Extras.pdfShots.get(i), "export-report-" + (i + 1) + ".png");
        Extras.pdfShots = null;
        System.out.println("report pages " + n);
        // the roster image, as doExport draws it
        Bitmap bm = Bitmap.createBitmap(1754, 1240, Bitmap.Config.ARGB_8888);
        a.drawRoster(new Canvas(bm), 1754, 1240, false);
        png(bm, "export-roster.png");
        // the wishes export carries the target and the hospital name
        a.reqMode = true;
        Bitmap wish = Bitmap.createBitmap(1754, 1240, Bitmap.Config.ARGB_8888);
        a.drawRoster(new Canvas(wish), 1754, 1240, true);
        png(wish, "export-wishes.png");
        a.reqMode = false;
        // the month story, 1080 by 1920
        png(a.ex.storyMonthBitmap(1f), "export-story.png");
    }
}
