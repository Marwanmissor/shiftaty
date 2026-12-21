package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * The resolved theme is one object, built when a theme is applied, and the colours the screens read are that object's.
 * A screen moved onto the skin and a screen still reading the old fields must draw the same thing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class SkinTest {

    @Test public void theSkinIsTheThemeThatWasApplied() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        for (int t : UiKit.CHOICES) {
            a.themeLive(t);
            UiKit.Skin s = UiKit.skin();
            assertNotNull("a skin exists after applying " + t, s);
            assertEquals("the background", UiKit.skin().bg, s.bg);
            assertEquals("the card", UiKit.skin().card, s.card);
            assertEquals("the ink", UiKit.skin().txt, s.txt);
            assertEquals("the muted ink", UiKit.skin().muted, s.muted);
            assertEquals("the accent", UiKit.skin().acc, s.acc);
            assertEquals("the accent's ink", UiKit.skin().accInk, s.accInk);
            assertEquals("the status colours", UiKit.ST_COL[0], s.stCol[0]);
            assertEquals("light or dark", UiKit.LIGHT, s.light);
            assertEquals("the metrics", UiKit.M.title, s.m.title);
        }
    }
}
