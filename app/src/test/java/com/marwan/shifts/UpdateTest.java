package com.marwan.shifts;

import static org.junit.Assert.*;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The release answer from GitHub: which asset is the update, and when there is nothing to install. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class UpdateTest {

    static final String TWO_ASSETS = "{"
        + "\"tag_name\":\"v4.4.5\","
        + "\"name\":\"Shiftaty 4.4.5\","
        + "\"body\":\"## What changed\\n1. Friends' rosters\\n2. Themes\","
        + "\"html_url\":\"https://github.com/Marwanmissor/shiftaty/releases/tag/v4.4.5\","
        + "\"published_at\":\"2026-12-10T00:00:00Z\","
        + "\"assets\":["
        + "{\"name\":\"Shiftaty.apk\",\"browser_download_url\":\"https://example.test/latest/download/Shiftaty.apk\",\"size\":111},"
        + "{\"name\":\"Shiftaty-4.4.5.apk\",\"browser_download_url\":\"https://example.test/download/v4.4.5/Shiftaty-4.4.5.apk\",\"size\":824591}"
        + "]}";

    @Test public void readsTheReleaseAndPicksTheAssetThatCarriesItsVersion() {
        Update.Info i = Update.parse(TWO_ASSETS);
        assertNotNull(i);
        assertEquals("v4.4.5", i.tag);
        assertEquals("Shiftaty 4.4.5", i.name);
        assertEquals("https://example.test/download/v4.4.5/Shiftaty-4.4.5.apk", i.apkUrl);
        assertEquals(824591, i.size);
        assertEquals("https://github.com/Marwanmissor/shiftaty/releases/tag/v4.4.5", i.pageUrl);
        assertEquals("What changed\n1. Friends' rosters", i.summary());
    }

    @Test public void anUpdateIsOnlyAnUpdateWhenItIsNewer() {
        Update.Info i = Update.parse(TWO_ASSETS);
        assertTrue(Update.isNewer(i, "4.4.4"));
        assertTrue(Update.isNewer(i, "4.4.3.1"));
        assertFalse(Update.isNewer(i, "4.4.5"));
        assertFalse(Update.isNewer(i, "4.4.6"));
        assertFalse(Update.isNewer(null, "4.4.4"));
    }

    @Test public void anAnswerWithoutAReleaseIsNullNotAnEmptyCard() {
        assertNull(Update.parse(null));
        assertNull(Update.parse(""));
        assertNull(Update.parse("not json"));
        assertNull(Update.parse("{\"name\":\"no tag\"}"));
    }

    @Test public void aReleaseWithNoApkStillHasAPageToOpen() {
        Update.Info i = Update.parse("{\"tag_name\":\"v4.4.5\",\"assets\":[]}");
        assertNotNull(i);
        assertEquals("", i.apkUrl);
        assertEquals(0, i.size);
        assertEquals("https://github.com/Marwanmissor/shiftaty/releases/tag/v4.4.5", i.pageUrl);
    }

    @Test public void theCheckAddressIsTheRepositoryTheBuildNames() {
        // the list, not /releases/latest: that endpoint leaves pre-releases out, so on 25 December build 83 was told
        // it was up to date while build 84 sat on the repo as a pre-release
        assertTrue(Update.api(), Update.api().endsWith("/repos/" + BuildConfig.UPDATE_REPO + "/releases?per_page=30"));
    }
}
