package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * The shape is saved, not held in a static: the picker's mark and the screen have to come from the same stored answer,
 * and an install upgrading from beta13 has to keep the look it already has.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ShapeTest {

    private static SharedPreferences prefs() {
        SharedPreferences sp = Selection.prefs(RuntimeEnvironment.getApplication());
        sp.edit().clear().commit();
        return sp;
    }

    /**
     * The rule this replaces was "an install without a saved shape draws the single panel and the one ring". The
     * sealed release plan names the default look as AMOLED (#5, index 4), whose meter is the bars, so a fresh install
     * opens there; an install that does have a saved shape still keeps it, which the two tests below hold.
     */
    @Test public void aFreshInstallOpensOnThePlanDefaultLook() {
        Shape s = Shape.read(prefs());
        assertEquals("the look an install without a saved shape draws: AMOLED", LayoutSpec.DEFAULT, s.layout);
        // the six themes made Presets the table the shape reads from: LayoutSpec still carries the older arrangement
        // per layout, and where the two disagree the look the picker draws is the one that wins
        assertEquals("and the meter that look draws", Presets.ALL[LayoutSpec.DEFAULT].meter, s.meter);
    }

    @Test public void whatIsSavedIsWhatIsRead() {
        SharedPreferences sp = prefs();
        // a shape from the longer list is one he picked by hand, and it survives as itself. Its meter is the look's
        // own: the six themes made the table the source, so a saved arrangement that no shape draws any more reads as
        // the one the look carries
        new Shape(7, LayoutSpec.MeterStyle.PAIR_CENTER).save(sp);
        Shape back = Shape.read(sp);
        assertEquals(7, back.layout);
        assertEquals(Presets.ALL[7].meter, back.meter);
        // and a saved shape below the six is the theme's own shape: choosing a theme chooses its shape with it
        new Shape(2, LayoutSpec.MeterStyle.PAIR_CENTER).save(sp);
        assertEquals("the chosen family's look", Selection.read(sp).family, Shape.read(sp).layout);
    }

    @Test public void aStoredShapeTheAppDoesNotHaveIsClamped() {
        SharedPreferences sp = prefs();
        sp.edit().putInt(Shape.K_LAYOUT, 99).putInt(Shape.K_METER, 99).commit();
        Shape hi = Shape.read(sp);
        assertEquals(LayoutSpec.ALL.length - 1, hi.layout);
        assertEquals("the meter is the look's own, never a stored number no look draws",
                Presets.ALL[hi.layout].meter, hi.meter);
        sp.edit().putInt(Shape.K_LAYOUT, -3).putInt(Shape.K_METER, -1).commit();
        Shape lo = Shape.read(sp);
        assertEquals("a saved shape below the six is the chosen family's look", Selection.read(sp).family, lo.layout);
        assertEquals("the look it lands on decides the meter", Presets.ALL[lo.layout].meter, lo.meter);
    }

    @Test public void aBackupCarriesTheShapeAndClampsIt() {
        assertEquals("the layout is a setting a backup carries", 'i', BackupKeys.type(Shape.K_LAYOUT));
        assertEquals("the meter is a setting a backup carries", 'i', BackupKeys.type(Shape.K_METER));
        assertEquals(LayoutSpec.ALL.length - 1, BackupKeys.clamp(Shape.K_LAYOUT, 99));
        assertEquals(0, BackupKeys.clamp(Shape.K_LAYOUT, -1));
        assertEquals(LayoutSpec.MeterStyle.values().length - 1, BackupKeys.clamp(Shape.K_METER, 99));
        assertEquals(0, BackupKeys.clamp(Shape.K_METER, -1));
    }

    @Test public void theAppDrawsTheSavedShapeAndThePresetWritesIt() {
        SharedPreferences sp = prefs();
        new Shape(3, LayoutSpec.MeterStyle.BARS).save(sp);
        Robolectric.buildActivity(MainActivity.class).setup().get();
        assertEquals("the layout the app drew", Presets.ALL[4].layout, UiKit.LAYOUT);
        assertEquals("the meter the app drew", LayoutSpec.MeterStyle.BARS, UiKit.METER);

        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Presets.applyShape(a, Presets.ALL[4]);
        Shape back = Shape.read(a.sp);
        assertEquals("the layout the picker's card stands for", Presets.ALL[4].layout, back.layout);
        assertEquals("the meter the picker's card stands for", Presets.ALL[4].meter, back.meter);
        assertTrue("the card is the one the app is on", back.layout == UiKit.LAYOUT && back.meter == UiKit.METER);
    }
}
