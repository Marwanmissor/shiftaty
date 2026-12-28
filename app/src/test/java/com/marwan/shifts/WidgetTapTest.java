package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.Calendar;

/**
 * A widget row is a shortcut to its own day. The tap has to carry that day's key and land on the calendar with the
 * day's sheet open, not just on the app.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class WidgetTapTest {

    /**
     * The roster database is one file for the whole run, so a class that writes rows leaves them for the next one:
     * this test opens the app on a day with no hospitals configured, and a roster left behind by an earlier class
     * made the day's sheet throw on its way up. The test owns the file it reads.
     */
    @Before public void fresh() { RosterDb.wipeForTest(RuntimeEnvironment.getApplication()); }

    @Test public void theRowCarriesItsOwnDay() {
        Context ctx = RuntimeEnvironment.getApplication();
        Calendar d = Calendar.getInstance();
        d.add(Calendar.DAY_OF_MONTH, 2);
        PendingIntent pi = ShiftWidget.dayIntent(ctx, d, 201);
        Intent saved = Shadows.shadowOf(pi).getSavedIntent();
        assertNotNull("the tap has an intent", saved);
        assertEquals("it opens the app", MainActivity.class.getName(), saved.getComponent().getClassName());
        assertEquals("carrying that day", MainActivity.key(d), saved.getStringExtra("day"));
    }

    @Test public void everyRowAndTheWholeWidgetAreTappable() {
        Context ctx = RuntimeEnvironment.getApplication();
        int[] layouts = {R.layout.widget, R.layout.widget_m, R.layout.widget_l, R.layout.widget_xs};
        // read once, not once per layout: the day the rows carry is the day the loop compares against
        String today = MainActivity.key(Calendar.getInstance());
        for (int layout : layouts) {
            android.widget.RemoteViews rv = ShiftWidget.render(ctx, ShiftWidget.load(ctx), layout);
            PendingIntent root = click(rv, R.id.w_root);
            assertNotNull("the whole widget opens the app: layout " + layout, root);
            assertEquals("today's row opens today: layout " + layout,
                    today, Shadows.shadowOf(click(rv, R.id.w_rowbg0)).getSavedIntent().getStringExtra("day"));
        }
    }

    /** A field on the class or any class above it: the action type moved between releases. */
    static java.lang.reflect.Field field(Class<?> c, String name) throws Exception {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try { java.lang.reflect.Field f = k.getDeclaredField(name); f.setAccessible(true); return f; }
            catch (NoSuchFieldException ignored) { }
        }
        throw new NoSuchFieldException(name);
    }

    /**
     * The click a RemoteViews carries for one view, read off its action list: there is no public getter. The action
     * holds a RemoteResponse, which holds the PendingIntent.
     */
    static PendingIntent click(android.widget.RemoteViews rv, int viewId) {
        try {
            java.lang.reflect.Field f = android.widget.RemoteViews.class.getDeclaredField("mActions");
            f.setAccessible(true);
            for (Object o : (java.util.List<?>) f.get(rv)) {
                java.lang.reflect.Field id = field(o.getClass(), "viewId");
                if (((Integer) id.get(o)) != viewId) continue;
                // a text or colour action on the same view has no response: only the click action carries one
                Object response;
                try { response = field(o.getClass(), "mResponse").get(o); }
                catch (NoSuchFieldException notAClick) { continue; }
                PendingIntent pi = pending(response);
                if (pi != null) return pi;
            }
        } catch (Exception e) {
            throw new AssertionError("could not read the widget's clicks: " + e, e);
        }
        return null;
    }

    /** The PendingIntent inside a RemoteResponse, whichever field it sits in. */
    static PendingIntent pending(Object response) throws Exception {
        if (response == null) return null;
        for (Class<?> k = response.getClass(); k != null; k = k.getSuperclass()) {
            for (java.lang.reflect.Field ff : k.getDeclaredFields()) {
                if (!PendingIntent.class.isAssignableFrom(ff.getType())) continue;
                ff.setAccessible(true);
                Object v = ff.get(response);
                if (v != null) return (PendingIntent) v;
            }
        }
        return null;
    }

    @Test public void theTapLandsOnTheCalendarWithThatDayOpen() {
        MainActivity a = ShotTest.open("ar", 0);
        Calendar d = (Calendar) a.today().clone();
        d.add(Calendar.DAY_OF_MONTH, -3);
        Intent i = new Intent(a, MainActivity.class);
        i.putExtra("day", MainActivity.key(d));
        a.openDayFromIntent(i);
        // the sheet arrives in a fragment transaction, which the main looper runs on its next turn: without this the
        // assertion read the app between the intent and the sheet, and passed or failed on timing
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("the calendar tab is showing", MainActivity.TAB_CAL, a.tab);
        assertTrue("the day's sheet is open", Dlg.lastShown() != null);
    }
}
