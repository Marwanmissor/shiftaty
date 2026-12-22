package com.marwan.shifts;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * The decode sample for a photo. The old loop halved only while the next step still cleared the bound, so a phone
 * photo of 8000 by 6000 cleared it at sample 1 and decoded whole: about 192MB of ARGB_8888, an OutOfMemoryError.
 */
public class PhotoSampleTest {

    @Test public void anEightThousandPhotoIsSampledDown() {
        assertEquals("8000 over 4096 needs one halving", 2, RosterPhoto.sampleFor(8000, 4096));
    }

    @Test public void aPhotoInsideTheBoundIsNotSampled() {
        assertEquals(1, RosterPhoto.sampleFor(4096, 4096));
        assertEquals(1, RosterPhoto.sampleFor(1080, 4096));
    }

    @Test public void aVeryLargePhotoIsSampledUntilItFits() {
        assertEquals(4, RosterPhoto.sampleFor(12000, 4096));
        assertEquals("the sample is a power of two, so it lands at or under the bound", 2, RosterPhoto.sampleFor(8192, 4096));
    }
}
