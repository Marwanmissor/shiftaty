package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * The fields a background thread writes are volatile, and the two loads that fill them are synchronized (the fifth
 * review, item 9).
 *
 * The reminder and the widget attach the language and resolve the theme off the main thread; a screen reads both
 * while drawing. Without volatile, the main thread can keep the old value, and the worker's write can arrive half
 * done. The declarations are the fix, so the declarations are what the test reads.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class VolatileFieldsTest {

    private static void assertVolatile(Class<?> c, String name) throws Exception {
        Field f = c.getDeclaredField(name);
        assertTrue(c.getSimpleName() + "." + name + " is volatile",
                Modifier.isVolatile(f.getModifiers()));
        assertTrue(c.getSimpleName() + "." + name + " is not final", !Modifier.isFinal(f.getModifiers()));
    }

    private static void assertSynchronized(Class<?> c, String name, Class<?>... args) throws Exception {
        assertTrue(c.getSimpleName() + "." + name + " is synchronized",
                Modifier.isSynchronized(c.getDeclaredMethod(name, args).getModifiers()));
    }

    @Test public void theLanguageFieldsAreVolatile() throws Exception {
        assertVolatile(Loc.class, "res");
        assertVolatile(Loc.class, "en");
        assertVolatile(Loc.class, "rtl");
    }

    @Test public void theThemeIsVolatile() throws Exception {
        assertVolatile(UiKit.class, "SKIN");
    }

    @Test public void theLoadsAreSynchronized() throws Exception {
        assertSynchronized(Loc.class, "attach", android.content.Context.class);
        assertSynchronized(Loc.class, "loadArrays");
        assertSynchronized(UiKit.class, "applyTheme", android.content.Context.class, int.class);
    }

    /** And a write from another thread is the value the main thread reads next. */
    @Test public void aWorkerWriteIsSeen() throws Exception {
        final android.content.Context app = RuntimeEnvironment.getApplication();
        final CountDownLatch done = new CountDownLatch(1);
        final boolean[] wasEn = new boolean[1];
        new Thread(() -> {
            UiKit.applyTheme(app, UiKit.THEME_DARK);
            wasEn[0] = Loc.en;
            done.countDown();
        }, "theme-worker").start();
        assertTrue("the worker finished", done.await(20, TimeUnit.SECONDS));
        assertEquals("the theme it applied is the one the screen reads", UiKit.THEME_DARK, UiKit.skin().theme);
        assertEquals("and the language it read is the one it attached", wasEn[0], Loc.en);
    }
}
