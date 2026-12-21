package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The export matrix: the file is the hospitals he ticked, at one, two, three and four of them. The page's own model
 * is checked for what it will print, and one page is drawn so the sheet can be looked at.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ExportMatrixTest {

    @Before public void fresh() { RosterDb.reset(); }

    static File outDir() { File d = new File(System.getProperty("shots.dir", "/tmp/shots")); d.mkdirs(); return d; }

    /** The page's model for a selection: what the PDF and the image will carry. */
    static RosterPaint.Model model(MainActivity a, Set<Integer> pick) {
        return RosterPaint.of(a, pick);
    }

    @Test public void oneToFourHospitalsInTheFile() throws Exception {
        for (int n = 1; n <= 4; n++) {
            MainActivity a = HospitalsMatrixTest.open(n, "ar", 0);
            String today = a.key(a.today());
            List<int[]> l = new java.util.ArrayList<int[]>();
            for (int h = 0; h < n; h++) l.add(new int[]{0, h, 0, 0});
            a.db().putRaw("d_" + today, ShiftStore.encode(l));
            a.hidsC = null;
            a.render();
            // every hospital ticked: the whole roster prints, which is what the sheet opens on
            Set<Integer> all = new LinkedHashSet<Integer>();
            for (int h = 0; h < n; h++) all.add(h);
            RosterPaint.Model m = model(a, all);
            assertEquals(n + " hospitals, so " + n + " cards", n, m.cards.size());
            for (int i = 0; i < 35; i++) {
                RosterPaint.Day d = m.days.get(i);
                for (int[] x : d.shifts) if (!UiKit.off(x[0])) assertTrue("only a ticked hospital prints", all.contains(x[1]));
            }
            // and the selection really narrows it: one hospital ticked leaves one card
            Set<Integer> one = new LinkedHashSet<Integer>();
            one.add(0);
            assertEquals(n + " hospitals, one ticked, one card", 1, model(a, one).cards.size());
        }
    }

    @Test public void twoHospitalsDrawnOnThePage() throws Exception {
        MainActivity a = HospitalsMatrixTest.open(2, "ar", 0);
        a.render();
        Set<Integer> two = new LinkedHashSet<Integer>();
        two.add(0); two.add(1);
        Bitmap b = Bitmap.createBitmap(1684, 1190, Bitmap.Config.ARGB_8888);
        RosterPaint.page(new Canvas(b), 1684, 1190, model(a, two), true);
        FileOutputStream o = new FileOutputStream(new File(outDir(), "export-page-2.png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }
}
