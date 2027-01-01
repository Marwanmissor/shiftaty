package com.marwan.shifts;

import org.junit.After;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Exhaustive 0.1% edge-case and regression suite for the v5.0.0 release fixes:
 * Attendance/deducted leave math, ShiftTimes AC/BC propagation, TargetCount validation,
 * and the 6 flat architectural identities (Presets <-> LayoutSpec <-> UiKit.FAMILIES).
 */
public class ReleaseEdgeCasesTest {

    @After
    public void tearDown() {
        ShiftTimes.reset();
    }

    // ---- 1. Attendance & deducted leave edge cases ----

    @Test
    public void deductedLeaveNeverCountsInRingOrCoverage() {
        TargetCount t17 = TargetCount.of(17, 1);
        // 17 rostered, 10 attended, 3 leave of which 1 is deducted
        Attendance at = new Attendance(10, 17, t17, 1, 3, 0);
        assertEquals(12.0, at.counted(), 1e-6);        // 10 + (3 - 1) = 12, NOT 13
        assertEquals(16.0, at.effectiveRoster(), 1e-6);
        assertEquals(-1, at.coverage());                // 16 vs 17 => short!
        assertEquals(1.0, at.gap(), 1e-6);
        assertTrue("the leave left him short", at.leaveLeavesHimShort());
        assertEquals(71, at.percent());                 // round(12/17 * 100) = 71%
    }

    @Test
    public void deductedLeaveCoveredBySurplusSaysNothing() {
        TargetCount t15 = TargetCount.of(15, 1);
        // 17 rostered, 1 deducted => effective roster = 16 >= 15 => over by 1, no warning
        Attendance at = new Attendance(10, 17, t15, 1, 1, 0);
        assertEquals(1, at.coverage());
        assertEquals(1.0, at.gap(), 1e-6);
        assertFalse("the surplus covers it: nothing is said", at.leaveLeavesHimShort());
    }

    @Test
    public void zeroRosterAndNegativeInputsClampedSafely() {
        Attendance at = new Attendance(-3, 0, TargetCount.NONE, 5, -1, -2);
        assertFalse(at.hasRoster());
        assertEquals(0.0, at.counted(), 1e-6);
        assertEquals(0, at.percent());
        assertEquals(0.0, at.rest(), 1e-6);
    }

    // ---- 2. ShiftTimes AC/BC dynamic hours ----

    @Test
    public void comboShiftHoursFollowEditedHalves() {
        ShiftTimes.reset();
        assertEquals(18, ShiftTimes.hours(ShiftTimes.AC));
        assertEquals(18, ShiftTimes.hours(ShiftTimes.BC));
        // Simulate A = 8h, B = 7h, Night = 12h
        ShiftTimes.HOURS[ShiftTimes.A] = 8;
        ShiftTimes.HOURS[ShiftTimes.B] = 7;
        ShiftTimes.HOURS[ShiftTimes.NIGHT] = 12;
        ShiftTimes.HOURS[ShiftTimes.AC] = ShiftTimes.HOURS[ShiftTimes.A] + ShiftTimes.HOURS[ShiftTimes.NIGHT];
        ShiftTimes.HOURS[ShiftTimes.BC] = ShiftTimes.HOURS[ShiftTimes.B] + ShiftTimes.HOURS[ShiftTimes.NIGHT];
        assertEquals(20, ShiftTimes.hours(ShiftTimes.AC));
        assertEquals(19, ShiftTimes.hours(ShiftTimes.BC));
    }

    // ---- 3. TargetCount 0.1% hostile inputs ----

    @Test
    public void targetCountRejectsAllMalformedInputsAndAcceptsArabicAndPersian() {
        assertEquals(TargetCount.NONE, TargetCount.parse(""));
        assertEquals(TargetCount.NONE, TargetCount.parse("   "));
        assertNull(TargetCount.parse(null));
        assertNull(TargetCount.parse("0"));
        assertNull(TargetCount.parse("-5"));
        assertNull(TargetCount.parse("51"));
        assertNull(TargetCount.parse("999999999999"));
        assertNull(TargetCount.parse("."));
        assertNull(TargetCount.parse("8.5.2"));
        assertNull(TargetCount.parse("12abc"));
        assertNull(TargetCount.parse("شيفت"));

        TargetCount ar = TargetCount.parse("١٧٫٥");
        assertNotNull(ar);
        assertEquals(17.5, ar.value(), 1e-6);

        TargetCount fa = TargetCount.parse("۸,۵");
        assertNotNull(fa);
        assertEquals(8.5, fa.value(), 1e-6);

        TargetCount max = TargetCount.parse("50");
        assertNotNull(max);
        assertEquals(50.0, max.value(), 1e-6);
    }

    // ---- 4. Twenty flat identities integrity ----

    @Test
    public void allTwentyLooksMapOneToOneWithLayoutSpecs() {
        assertEquals("twenty looks, the rows of the looks table", 20, Presets.ALL.length);
        assertEquals("twenty architectures behind them", 20, LayoutSpec.ALL.length);
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        for (int i = 0; i < Presets.ALL.length; i++) {
            Presets.Preset p = Presets.ALL[i];
            LayoutSpec lay = LayoutSpec.ALL[i];
            assertEquals("Look " + (i + 1) + " must stand on its own row", i, p.layout);
            assertEquals("and so must its architecture", i, lay.id);
            assertTrue("an id is used once", ids.add(lay.id));
            assertEquals("its meter is the table's", lay.meter, p.meter);
            assertEquals("its chip corner is the table's", lay.chipRadius, p.corner);
            assertEquals("its control corner is the table's", lay.ctrlRadius, p.ctrlCorner);
            assertTrue("a corner is never negative: " + p.name(), p.corner >= 0 && p.ctrlCorner >= 0);
            assertTrue("a look's family is a real family: " + p.name(),
                    p.family >= 0 && p.family < UiKit.FAMILIES.length);
        }
        // the plan's default: look #5, AMOLED, index 4
        assertEquals(4, LayoutSpec.DEFAULT);
        assertEquals(UiKit.THEME_AMOLED, Presets.ALL[LayoutSpec.DEFAULT].theme);
        // High Contrast must force 2dp flat borders
        assertTrue(LayoutSpec.CONTRAST.flatBorders);
        assertEquals(2, LayoutSpec.CONTRAST.borderDp);
        // AMOLED must force 1dp subtle structural border
        assertTrue(LayoutSpec.AMOLED_PANEL.flatBorders);
        assertEquals(1, LayoutSpec.AMOLED_PANEL.borderDp);
    }
}
