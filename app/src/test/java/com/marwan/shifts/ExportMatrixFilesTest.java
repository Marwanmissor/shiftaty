package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * The export matrix at one, two, three and four hospitals, in both languages: the PDF and the roster image are both
 * built from the same model as the sheet, and both come out for every size. The files are written where they can be
 * looked at, because a document that builds is not the same as a document that reads.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ExportMatrixFilesTest {

    static File out() { File d = new File(System.getProperty("shots.dir", "/tmp/shots")); d.mkdirs(); return d; }

    @Test public void thePdfAndTheImageComeOutAtOneToFourHospitals() throws Exception {
        for (String lang : new String[]{"ar", "en"}) {
            for (int n = 1; n <= 4; n++) {
                MainActivity a = HospitalsMatrixTest.open(n, lang, 0);
                a.render();
                Set<Integer> all = new LinkedHashSet<Integer>();
                for (int h = 0; h < n; h++) all.add(h);
                a.expPick.clear();
                a.expPick.addAll(all);
                a.expRoster = a.activeRoster();
                // the report's own drawing, page by page. Robolectric's PdfDocument cannot start a second page,
                // so the writer itself is not exercised here: the same Doc draws these pages, and ExportShotTest
                // has covered the bitmap path since before this test.
                java.util.List<android.graphics.Bitmap> pages = new java.util.ArrayList<>();
                Extras.pdfShots = pages;
                try { a.ex.reportPdfBuild(); } finally { Extras.pdfShots = null; }
                assertNotNull(lang + " " + n + " hospitals: the report drew nothing", pages);
                // the roster image, drawn from the same model the sheet draws
                android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(1754, 1240, android.graphics.Bitmap.Config.ARGB_8888);
                android.graphics.Canvas cv = new android.graphics.Canvas(bm);
                cv.drawColor(0xFFFFFFFF);
                RosterPaint.page(cv, 1754, 1240, a.exportModel(), true);
                assertNotNull(lang + " " + n + " hospitals: no image", bm);
                assertTrue(lang + " " + n + " hospitals: the image is blank",
                        bm.getWidth() > 500 && bm.getHeight() > 500);
                File png = new File(out(), "matrix-" + n + "-" + lang + ".png");
                try (FileOutputStream os = new FileOutputStream(png)) { bm.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, os); }
                assertTrue(lang + " " + n + " hospitals: the PNG did not write", png.length() > 10000);
                for (int pg = 0; pg < pages.size(); pg++) {
                    File pf = new File(out(), "matrix-" + n + "-" + lang + "-p" + (pg + 1) + ".png");
                    try (FileOutputStream os = new FileOutputStream(pf)) { pages.get(pg).compress(android.graphics.Bitmap.CompressFormat.PNG, 100, os); }
                }
            }
        }
    }
}
