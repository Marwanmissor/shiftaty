package com.marwan.shifts;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

/**
 * The staff cap is a count of shifts or nothing at all. A typo is not "no shifts": it is refused, so a person cannot
 * silently end up with a cap of zero because of a stray letter.
 */
public class TeamCapTest {
    @Test public void aBlankBoxMeansNoCap() { assertEquals(0, TeamScreen.capOf("")); assertEquals(0, TeamScreen.capOf("  ")); }
    @Test public void aCountIsACount() { assertEquals(4, TeamScreen.capOf("4")); assertEquals(4, TeamScreen.capOf("٤")); }
    @Test public void aWordIsRefused() { assertEquals(-1, TeamScreen.capOf("أربعة")); assertEquals(-1, TeamScreen.capOf("4x")); }
}
