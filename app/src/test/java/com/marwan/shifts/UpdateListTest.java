package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The check reads the list of releases, not `/releases/latest`, because that endpoint leaves pre-releases out. On
 * 25 December build 83 was told it was on the latest version while build 84 sat on the repo as a pre-release: the
 * check could never have found a beta, which is every build he tests. A pre-release newer than the running build is
 * now offered, a draft is not, and an older pre-release is still not an update.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class UpdateListTest {

    static String asset(String name, long size) {
        return "{\"name\":\"" + name + "\",\"size\":" + size
                + ",\"browser_download_url\":\"https://github.com/MarwanMissor/shiftaty/releases/download/x/" + name + "\"}";
    }

    static String release(String tag, boolean pre, boolean draft, String apk) {
        return "{\"tag_name\":\"" + tag + "\",\"name\":\"" + tag + "\",\"draft\":" + draft
                + ",\"prerelease\":" + pre + ",\"html_url\":\"https://github.com/MarwanMissor/shiftaty/releases/tag/" + tag
                + "\",\"assets\":[" + asset(apk, 2310285) + "]}";
    }

    /** The repo as it stood tonight: 84 published as a pre-release, 4.4.4 as the latest normal release. */
    static final String LIST = "["
            + release("v5.0.0-beta6", true, false, "shiftaty-5.0.0-beta6-full-release.apk") + ","
            + release("v4.4.4", false, false, "shiftaty-4.4.4-full-release.apk")
            + "]";

    @Test public void aPreReleaseNewerThanTheRunningBuildIsOffered() {
        Update.Info i = Update.parse(LIST);
        assertNotNull("the list is read", i);
        assertEquals("the beta is picked over the older normal release", "v5.0.0-beta6", i.tag);
        assertTrue("and build 83 is offered it", Update.isNewer(i, "5.0.0-beta5"));
        assertTrue("with the beta's own file, not the other release's",
                i.apkUrl.endsWith("shiftaty-5.0.0-beta6-full-release.apk"));
        assertEquals("and its size", 2310285, i.size);
    }

    @Test public void theCaseThatFailedTonightOnTheRealAnswer() {
        // exactly what GitHub returns for the release that was live: one pre-release, nothing else
        String one = "[" + release("v5.0.0-beta6", true, false, "shiftaty-5.0.0-beta6-full-release.apk") + "]";
        Update.Info i = Update.parse(one);
        assertNotNull(i);
        assertTrue("a list holding only a pre-release still offers it", Update.isNewer(i, "5.0.0-beta5"));
    }

    @Test public void aDraftIsNeverOffered() {
        String withDraft = "["
                + release("v5.0.0-beta6", true, false, "shiftaty-5.0.0-beta6-full-release.apk") + ","
                + release("v5.0.0-beta9", true, true, "shiftaty-5.0.0-beta9-full-release.apk")
                + "]";
        Update.Info i = Update.parse(withDraft);
        assertNotNull(i);
        assertEquals("an unpublished draft is skipped", "v5.0.0-beta6", i.tag);
    }

    @Test public void anOlderPreReleaseIsNotAnUpdate() {
        Update.Info i = Update.parse(LIST);
        assertFalse("83 is offered 84, and 85 is not offered 84", Update.isNewer(i, "5.0.0-beta7"));
        assertFalse("nor is a build on the same version", Update.isNewer(i, "5.0.0-beta6"));
    }

    @Test public void theCheckAsksForTheListAndNotForTheLatestOnlyEndpoint() {
        String api = Update.api();
        assertFalse("the endpoint that hides pre-releases is gone", api.contains("/releases/latest"));
        assertTrue("the list is what is asked for", api.contains("/releases?"));
    }
}
