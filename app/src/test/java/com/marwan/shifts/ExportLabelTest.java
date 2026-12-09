package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * The two things a document has to say that the screen says by other means: whether a shift was leave or absence,
 * and whether the roster it prints is the plan or what actually happened.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ExportLabelTest {

    static void write(Bitmap b, String name) throws Exception {
        File f = new File(ShotTest.outDir(), name + ".png");
        FileOutputStream o = new FileOutputStream(f);
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
        System.out.println("SHOT " + name + " " + b.getWidth() + "x" + b.getHeight());
    }

    @Test public void leaveAndAbsenceTravelWithTheLabel() throws Exception {
        String[] ar = {"إجازة", "غياب"};
        String[] en = {"Leave", "Absence"};
        for (int i = 0; i < 2; i++) {
            String lang = i == 0 ? "ar" : "en";
            MainActivity a = ShotTest.open(lang, 1, true);
            ShotTest.seed(a);
            String leave = a.exportLabel(new int[]{1, 0, ShiftStore.ST_LEAVE});
            String absent = a.exportLabel(new int[]{1, 0, ShiftStore.ST_ABSENT});
            String plain = a.exportLabel(new int[]{1, 0, 0});
            String[] w = i == 0 ? ar : en;
            System.out.println("LABEL " + lang + " | " + leave + " | " + absent + " | " + plain);
            assertTrue(lang + " leave: " + leave, leave.contains(w[0]));
            assertTrue(lang + " absent: " + absent, absent.contains(w[1]));
            assertFalse(lang + " plain carries no status: " + plain, plain.contains(w[0]) || plain.contains(w[1]));

            Bitmap r = Bitmap.createBitmap(1080, 1500, Bitmap.Config.ARGB_8888);
            a.drawRoster(new Canvas(r), 1080, 1500);
            write(r, "export-" + lang);
            write(a.ex.storyBitmap(0, false, 1f), "story-actual-" + lang);
            write(a.ex.storyBitmap(0, true, 1f), "story-plan-" + lang);
        }
    }
}
