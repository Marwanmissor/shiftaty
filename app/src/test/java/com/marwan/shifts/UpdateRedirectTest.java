package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * A download follows redirects by hand, and every hop is checked (reviewer item 9).
 *
 * setInstanceFollowRedirects(true) follows a Location wherever it points, so an update address on github.com could
 * end up downloading and installing a package from a host nobody allowed. The hops are now resolved and checked one
 * at a time against the same rule the first address passed, and the body is capped.
 */
public class UpdateRedirectTest {

    @Test public void aRelativeLocationIsResolvedAgainstItsHop() {
        assertEquals("https://github.com/o/r/releases/download/v1/app.apk",
                Net.resolve("https://github.com/o/r/releases/latest", "/o/r/releases/download/v1/app.apk"));
        assertEquals("https://objects.githubusercontent.com/x.apk",
                Net.resolve("https://github.com/o/r", "https://objects.githubusercontent.com/x.apk"));
        assertNull("a redirect with no address is refused", Net.resolve("https://github.com/o/r", null));
        assertNull("and so is an empty one", Net.resolve("https://github.com/o/r", ""));
    }

    @Test public void everyHopMustPassTheRuleTheFirstAddressPassed() {
        Net.Allowed githubOnly = Sync::updateUrlAllowed;
        assertTrue("a release asset on github is allowed",
                Net.hopAllowed(githubOnly, "https://github.com/o/r/releases/download/v1/app.apk"));
        assertTrue("and so is the asset host github redirects to",
                Net.hopAllowed(githubOnly, "https://objects.githubusercontent.com/x.apk"));
        assertFalse("a redirect somewhere else is not",
                Net.hopAllowed(githubOnly, "https://example.invalid/app.apk"));
        assertFalse("plain http is not either",
                Net.hopAllowed(githubOnly, "http://github.com/o/r/app.apk"));
        assertFalse("a host that only ends like github is not", Net.hopAllowed(githubOnly, "https://github.com.evil.tld/app.apk"));
        assertFalse("no address at all", Net.hopAllowed(githubOnly, null));
    }

    @Test public void theDownloadIsCapped() {
        assertEquals("60 MB is the ceiling", 60L * 1024 * 1024, Net.MAX_BYTES);
        assertTrue("and a redirect chain is bounded", Net.MAX_HOPS >= 1 && Net.MAX_HOPS <= 10);
    }
}
