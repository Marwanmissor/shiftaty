package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Closing the download sheet must stop what it started. The sheet kept no reference to itself, so a dismissal left
 * the run going, left the flag set so a second start could not begin, and still fired the follow-up that opens the
 * reader — over whatever he had moved to.
 *
 * A half-written page is never a page: the writer puts each one in a `.part` file and renames it only when it is
 * whole, and a page counts only under its whole name. What a cancelled run can leave is a stray `.part`, which is
 * housekeeping and is dropped on the way out.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MushafInstallDismissTest {

    static MainActivity app() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putString("lang", "ar").putInt("theme", 1).commit();
        a.hidsC = null;
        return a;
    }

    static AlertDialog shown() {
        List<AlertDialog> all = new ArrayList<>();
        for (android.app.Dialog d : ShadowDialog.getShownDialogs()) if (d instanceof AlertDialog) all.add((AlertDialog) d);
        return all.isEmpty() ? null : all.get(all.size() - 1);
    }

    /**
     * The dismissal itself, called the way the window calls it. The sheet's own dismiss() plays a 260ms exit
     * animation before the dialog goes, which a unit test never runs, so the listener is what is exercised here.
     */
    static void dismiss(AlertDialog d) throws Exception {
        java.lang.reflect.Field f = android.app.Dialog.class.getDeclaredField("mDismissMessage");
        f.setAccessible(true);
        android.os.Message m = (android.os.Message) f.get(d);
        assertTrue("closing the sheet has to be watched by something", m != null);
        // setOnDismissListener parks the listener in the message's obj; the message is what the window posts on close
        assertTrue("and it carries the listener itself", m.obj instanceof DialogInterface.OnDismissListener);
        ((DialogInterface.OnDismissListener) m.obj).onDismiss(d);
    }

    @Test public void closingTheSheetStopsTheRunAndForgetsTheFollowUp() throws Exception {
        MainActivity a = app();
        File dir = new File(a.getCacheDir(), "mushaf");
        dir.mkdirs();
        MushafInstall in = new MushafInstall(a, dir, null);
        final boolean[] opened = {false};
        in.show(() -> opened[0] = true);
        AlertDialog d = shown();
        assertTrue("the sheet is up", d != null);
        in.running = true;
        in.stop.set(false);

        dismiss(d);

        assertTrue("the run is told to stop", in.stop.get());
        assertFalse("and the flag is clear, so a second start can begin", in.running);
        assertNull("and the follow-up is forgotten", in.onDone);
        assertFalse("so the reader never opens by itself", opened[0]);
    }

    /**
     * Cancel leaves the sheet able to try again, and the try gets its own stop flag.
     *
     * The cancel used to clear the follow-up while the sheet was still open, so a retry finished and never opened the
     * mushaf, and it reused one stop flag, so cancel-then-start handed the twelve threads of the stopped run the new
     * run's flag and let them go on writing (Gemini on a6e7511, 25 December).
     */
    @Test public void cancelKeepsTheFollowUpAndTheNextRunGetsItsOwnFlag() throws Exception {
        MainActivity a = app();
        File dir = new File(a.getCacheDir(), "mushaf3");
        dir.mkdirs();
        MushafInstall in = new MushafInstall(a, dir, null);
        final boolean[] opened = {false};
        in.show(() -> opened[0] = true);
        AlertDialog d = shown();
        assertTrue("the sheet is up", d != null);
        View cancel = MushafIndexButtonTest.pill(d.getWindow().getDecorView(), Loc.s(R.string.mushaf_cancel));
        assertTrue("with its cancel", cancel != null);

        java.util.concurrent.atomic.AtomicBoolean first = in.beginRun();
        cancel.performClick();

        assertTrue("the run in flight is told to stop", first.get());
        assertFalse("and the sheet can start again", in.running);
        assertTrue("and the retry still opens the mushaf when the book is whole", in.onDone != null);

        java.util.concurrent.atomic.AtomicBoolean second = in.beginRun();
        assertFalse("the next run is not the flag the stopped one is holding", first == second);
        assertFalse("and it starts unstopped", second.get());
    }

    @Test public void aStoppedRunLeavesNoHalfPages() throws Exception {
        MainActivity a = app();
        File dir = new File(a.getCacheDir(), "mushaf2");
        dir.mkdirs();
        File part = new File(dir, Mushaf.name(7) + ".part");
        try (FileOutputStream o = new FileOutputStream(part)) { o.write(new byte[]{1, 2, 3}); }
        File whole = new File(dir, Mushaf.name(8));
        try (FileOutputStream o = new FileOutputStream(whole)) { o.write(new byte[(int) MushafFetch.MIN_BYTES + 8]); }

        int[] miss = MushafFetch.missing(dir);
        boolean pageSeven = false;
        for (int p : miss) if (p == 7) pageSeven = true;
        assertTrue("a page that is only a part is still missing", pageSeven);
        assertEquals("and the finished page is the only one counted as held", Mushaf.PAGES - 1, miss.length);

        assertEquals("the stray part is dropped", 1, MushafFetch.dropParts(dir));
        assertFalse("so it is gone", part.exists());
        assertTrue("and the finished page is untouched", whole.exists());
    }
}
