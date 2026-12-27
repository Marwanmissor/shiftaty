package com.marwan.shifts;

import static org.junit.Assert.assertNotNull;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Muse's finding 2: Ctrl.LANG is SQUIRCLE, and the switch's track had no case for it, so every switch in Settings,
 * prayer alerts and setup was a white knob on nothing and only its position said on or off. Every language draws a
 * track, on and off, and a language this build does not know still gets one. The four legacy languages were removed
 * with the flat identity, so what is checked now is the flat control, the squircle and an unknown value.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class SwitchTrackTest {

    @org.junit.Before public void openApp() {
        // the skin the track is drawn with comes from the app, so the app is opened first
        RosterDb.reset();
        ShotTest.open("ar", 0);
    }

    @Test public void everyLanguageDrawsATrack() {
        int was = Ctrl.LANG;
        try {
            // The four legacy control languages are gone with the flat identity: what is left is the shipping flat
            // control, the squircle it replaced, and a value this build does not know (99), which still gets a track.
            for (int lang : new int[]{Ctrl.SHIPPING, Ctrl.SQUIRCLE, 99}) {
                Ctrl.LANG = lang;
                assertNotNull("language " + lang + " draws a track when on", Ctrl.trackBg(0xFF3B82F6, true));
                assertNotNull("language " + lang + " draws a track when off", Ctrl.trackBg(0xFF3B82F6, false));
            }
        } finally { Ctrl.LANG = was; }
    }

    @Test public void theSquircleIsTheLanguageThisBuildRuns() {
        assertNotNull("the shipped language draws a track when on", Ctrl.trackBg(0xFF3B82F6, true));
        assertNotNull("and when off", Ctrl.trackBg(0xFF3B82F6, false));
    }
}
