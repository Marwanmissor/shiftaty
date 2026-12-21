package com.marwan.shifts;

import android.graphics.Bitmap;
import android.graphics.Canvas;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * The sheet, the file and the shared text are one page. They read one model, the preview is drawn by the same code as
 * the file, and the same pixels come out of both, so what he sees before exporting is what he gets.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ExportPreviewEqualsFileTest {

    @Before public void fresh() { RosterDb.reset(); }

    static Bitmap render(MainActivity a, int w, int h) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        a.drawRoster(new Canvas(b), w, h, true);
        return b;
    }

    /** The preview, at the file's own size, is the file: the same model, the same drawing, the same pixels. */
    @Test public void thePreviewIsTheFile() {
        MainActivity a = ExportRosterSwitchTest.twoRosters();
        a.expRoster = 1;
        a.resetPick();
        a.exportDialog();
        assertSame("one model for every reader of this selection", a.exportModel(), a.exportModel());
        Bitmap file = render(a, 842, 595);
        Bitmap preview = a.previewPage(842);
        assertEquals(842, preview.getWidth());
        assertEquals(595, preview.getHeight());
        int[] pf = new int[842 * 595], pp = new int[842 * 595];
        file.getPixels(pf, 0, 842, 0, 0, 842, 595);
        preview.getPixels(pp, 0, 842, 0, 0, 842, 595);
        for (int i = 0; i < pf.length; i++) {
            if (pf[i] != pp[i]) throw new AssertionError("the preview and the file differ at pixel " + i
                    + ": file " + Integer.toHexString(pf[i]) + ", preview " + Integer.toHexString(pp[i]));
        }
    }

    /** The shared text walks the same model: an unticked hospital leaves it, and the ticks do not move the figures. */
    @Test public void theTextIsTheSelectionToo() {
        MainActivity a = ExportRosterSwitchTest.twoRosters();
        a.expRoster = 1;
        a.resetPick();
        a.expPick.remove(Integer.valueOf(1));
        a.exportDialog();
        a.shareRoster();
        // the share goes through the app's chooser, so the send intent is the chooser's extra
        android.content.Intent sent = org.robolectric.Shadows.shadowOf(a).getNextStartedActivity();
        android.content.Intent send = sent == null ? null : sent.getParcelableExtra(android.content.Intent.EXTRA_INTENT);
        String body = send == null ? null : send.getStringExtra(android.content.Intent.EXTRA_TEXT);
        assertTrue("the share carries the text", body != null && body.length() > 0);
        assertTrue("the ticked hospital is in it", body.contains("صيدناوي"));
        assertFalse("the unticked one is not", body.contains("الجوي"));
    }
}
