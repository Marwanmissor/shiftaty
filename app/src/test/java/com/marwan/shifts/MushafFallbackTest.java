package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.IOException;

/**
 * A page the project's own host will not serve comes from the fallback host.
 *
 * MushafFetch.FALLBACK was declared and never asked: a host that stopped serving the set meant a download that failed
 * with nothing behind it (Gemini, 90).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class MushafFallbackTest {

    @Test public void theFallbackIsAskedWhenTheFirstHostRefuses() throws Exception {
        byte[] page = MushafFetch.fetch(7, address -> {
            if (address.equals(MushafFetch.url(7))) throw new IOException("HTTP 503");
            assertEquals("the second address is the fallback's", MushafFetch.fallbackUrl(7), address);
            return new byte[]{1, 2, 3};
        });
        assertEquals("the page came from the fallback", 3, page.length);
    }

    @Test public void theFirstHostAnsweringMeansTheFallbackIsNotAsked() throws Exception {
        byte[] page = MushafFetch.fetch(7, address -> {
            assertEquals(MushafFetch.url(7), address);
            return new byte[]{9};
        });
        assertEquals(1, page.length);
    }

    @Test public void theTwoAddressesAreDifferentHostsAndTheSamePageName() {
        String a = MushafFetch.url(7), b = MushafFetch.fallbackUrl(7);
        assertNotEquals(a, b);
        assertTrue("the same page name on both", a.endsWith(Mushaf.name(7)) && b.endsWith(Mushaf.name(7)));
    }

    @Test public void bothFailingIsStillAFailure() {
        try {
            MushafFetch.fetch(7, address -> { throw new IOException("HTTP 503"); });
            fail("a page nobody served is not a page");
        } catch (IOException expected) { }
    }
}
