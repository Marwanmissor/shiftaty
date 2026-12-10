package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * The update is downloaded and then handed to the installer, so the address it comes from is the one address in
 * the app that must not be a free choice: https on GitHub's release hosts, and nothing else.
 */
public class UpdateUrlTest {

    @Test public void aReleaseAssetOnGitHubIsAllowed() {
        assertTrue(Sync.updateUrlAllowed("https://github.com/Marwanmissor/shiftaty/releases/download/v4.4.8/Shiftaty-4.4.8.apk"));
        assertTrue(Sync.updateUrlAllowed("https://api.github.com/repos/Marwanmissor/shiftaty/releases/latest"));
        assertTrue(Sync.updateUrlAllowed("https://objects.githubusercontent.com/github-production-release-asset/x.apk"));
        assertTrue(Sync.updateUrlAllowed("https://release-assets.githubusercontent.com/x.apk"));
    }

    @Test public void anythingElseIsRefused() {
        assertFalse("plain http", Sync.updateUrlAllowed("http://github.com/a/b/releases/download/v1/x.apk"));
        assertFalse("another host", Sync.updateUrlAllowed("https://example.com/x.apk"));
        assertFalse("a lookalike host", Sync.updateUrlAllowed("https://github.com.evil.example/x.apk"));
        assertFalse("a host that only ends the same way", Sync.updateUrlAllowed("https://notgithubusercontent.com/x.apk"));
        assertFalse("no address at all", Sync.updateUrlAllowed(""));
        assertFalse("a file path", Sync.updateUrlAllowed("/sdcard/x.apk"));
    }
}
