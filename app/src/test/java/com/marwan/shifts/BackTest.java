package com.marwan.shifts;

import android.os.Looper;
import android.os.SystemClock;
import org.junit.Test;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Back is one step at a time, and the app only closes from اليوم after a second press. Android 16 stopped
 * calling onBackPressed for an app that targets 36, which is how a press inside الإعدادات used to leave the
 * app: the step was never taken. This walks the same ladder the callback walks.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class BackTest {

    static MainActivity open() {
        MainActivity a = ShotTest.open("ar-rEG", 1, true);
        ShotTest.seed(a);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        return a;
    }

    @Test public void backWalksUpOneScreenAtATime() {
        MainActivity a = open();
        a.goTab(MainActivity.TAB_TOOLS);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
        a.openSettings();
        a.openPage(SettingsScreen.PAGE_ALERTS);
        assertEquals("settings:2", a.nav.top());

        assertTrue("a page uses the press", a.handleBack());
        assertEquals("a page returns to the board", SettingsScreen.PAGE_BOARD, a.settings.page);
        assertTrue("the board is still open", a.settingsOpen);

        assertTrue(a.handleBack());
        assertFalse("the board returns to the tab it was opened from", a.settingsOpen);
        assertEquals(MainActivity.TAB_TOOLS, a.tab);

        assertTrue(a.handleBack());
        assertEquals("another tab returns to اليوم", MainActivity.TAB_TODAY, a.tab);
        assertFalse("going to اليوم does not close anything", a.isFinishing());

        assertTrue(a.handleBack());
        assertFalse("اليوم is not a step up: it asks before closing", a.isFinishing());
        assertTrue("and the ask is armed", a.exitArmedAt > 0);

        assertTrue(a.handleBack());
        assertTrue("the second press closes the app", a.isFinishing());
    }

    /** «الثيمات» on الأدوات: the page opens with the board under it, and back walks out the way it came in. */
    @Test public void aPageAskedForFromTheToolsOpens() {
        MainActivity a = open();
        a.goTab(MainActivity.TAB_TOOLS);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
        a.openPage(SettingsScreen.PAGE_LOOK);
        assertTrue("the settings are on the screen", a.settingsOpen);
        assertEquals("on the page he asked for", SettingsScreen.PAGE_LOOK, a.settings.page);

        assertTrue(a.handleBack());
        assertEquals("back to the board", SettingsScreen.PAGE_BOARD, a.settings.page);
        assertTrue(a.handleBack());
        assertFalse("then to the tools", a.settingsOpen);
        assertEquals(MainActivity.TAB_TOOLS, a.tab);
        assertEquals("with no step left behind", 0, a.nav.depth());
    }

    /** The route Android 16 actually uses: the press arrives at the callback the activity registered. */
    @Test public void theSystemCallbackIsWhatStepsBack() {
        MainActivity a = open();
        a.openSettings();
        a.openPage(SettingsScreen.PAGE_ALERTS);
        assertNotNull("back has to arrive through the platform callback, not onBackPressed", a.backCb);

        ((android.window.OnBackInvokedCallback) a.backCb).onBackInvoked();
        assertEquals("the page returns to the board through the system route", SettingsScreen.PAGE_BOARD, a.settings.page);
        assertTrue(a.settingsOpen);
        assertEquals(1, a.nav.depth());
        assertFalse(a.isFinishing());
    }

    @Test public void aStalePressDoesNotCloseTheApp() {
        MainActivity a = open();
        assertTrue(a.handleBack());
        assertFalse(a.isFinishing());
        a.exitArmedAt = SystemClock.uptimeMillis() - (MainActivity.EXIT_WINDOW_MS + 500);
        assertTrue(a.handleBack());
        assertFalse("a press long after the warning warns again instead of closing", a.isFinishing());
        assertTrue("and re-arms", a.exitArmedAt > 0);
    }

    @Test public void aSelectionIsItsOwnStep() {
        MainActivity a = open();
        a.goTab(MainActivity.TAB_CAL);
        a.selMode = true;
        a.selected.add("2026-12-07");

        assertTrue(a.handleBack());
        assertFalse(a.selMode);
        assertTrue(a.selected.isEmpty());
        assertEquals("the selection ends before the tab changes", MainActivity.TAB_CAL, a.tab);
        assertFalse(a.isFinishing());
    }

    @Test public void theStackPopsOneScreenAtATime() {
        Nav n = new Nav();
        n.push("settings");
        n.push("settings:2");
        assertEquals(2, n.depth());
        assertEquals("settings:2", n.pop());
        assertEquals("settings", n.pop());
        assertNull("nothing left to step up to", n.pop());
        assertEquals(0, n.depth());
    }

    @Test public void pagesSitOnTheBoardAndNotOnEachOther() {
        Nav n = new Nav();
        n.push("settings");
        n.push("settings:1");
        n.dropPrefix("settings:");
        n.push("settings:2");
        assertEquals("one page at a time", 2, n.depth());
        assertEquals("settings:2", n.top());
        n.push("settings:2");
        assertEquals("reopening the same page is not a second step", 2, n.depth());
    }
}
