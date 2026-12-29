package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The update the app offers is this app's build, never another edition's.
 *
 * The asset was chosen by the first name that contained the version, and with both editions on one release the
 * alphabetical order put «fresh» first - a build the install guard then refuses (Gemini on 03c92bb, 26 December).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class UpdateAssetChoiceTest {

    private static JSONObject release(String... names) throws Exception {
        JSONArray assets = new JSONArray();
        for (String n : names) {
            JSONObject a = new JSONObject();
            a.put("name", n);
            a.put("browser_download_url", "https://example.invalid/" + n);
            a.put("size", 1000);
            assets.put(a);
        }
        JSONObject o = new JSONObject();
        o.put("tag_name", "v5.0.0-beta10");
        o.put("name", "5.0.0-beta10");
        o.put("assets", assets);
        return o;
    }

    @Test public void theFreshEditionIsNeverTheUpdate() throws Exception {
        Update.Info i = Update.from(release("shiftaty-5.0.0-beta10-fresh.apk", "shiftaty-5.0.0-beta10.apk"));
        assertNotNull("the release is read", i);
        assertEquals("this app's own build", "https://example.invalid/shiftaty-5.0.0-beta10.apk", i.apkUrl);
    }

    @Test public void theTrialEditionIsNeverTheUpdate() throws Exception {
        Update.Info i = Update.from(release("shiftaty-5.0.0-beta10-trial.apk", "shiftaty-5.0.0-beta10.apk"));
        assertNotNull(i);
        assertEquals("this app's own build", "https://example.invalid/shiftaty-5.0.0-beta10.apk", i.apkUrl);
    }

    /** The fallback for a release with no version in any name is a file of this edition, not the fresh one. */
    @Test public void theFallbackIsNeverTheFreshEdition() throws Exception {
        Update.Info i = Update.from(release("shiftaty-fresh.apk", "shiftaty-latest.apk"));
        assertNotNull(i);
        assertEquals("the file of this edition", "https://example.invalid/shiftaty-latest.apk", i.apkUrl);
    }

    @Test public void anOrdinaryReleaseIsStillFound() throws Exception {
        Update.Info i = Update.from(release("shiftaty-5.0.0-beta10.apk"));
        assertNotNull(i);
        assertEquals("https://example.invalid/shiftaty-5.0.0-beta10.apk", i.apkUrl);
    }

    /**
     * The fallback keeps the size that came with it. The fallback is the asset whose name does not carry the version,
     * so this release's tag names a version no asset holds: an unknown size made the sheet count megabytes where it
     * could have counted a percentage.
     */
    @Test public void theFallbackKeepsItsSize() throws Exception {
        JSONArray assets = new JSONArray();
        JSONObject a = new JSONObject();
        a.put("name", "shiftaty.apk");
        a.put("browser_download_url", "https://example.invalid/shiftaty.apk");
        a.put("size", 1000);
        assets.put(a);
        JSONObject o = new JSONObject();
        o.put("tag_name", "v9.9.9");
        o.put("name", "9.9.9");
        o.put("assets", assets);
        Update.Info i = Update.from(o);
        assertNotNull("the release is read", i);
        assertEquals("the file it falls back to", "https://example.invalid/shiftaty.apk", i.apkUrl);
        assertEquals("with its own size", 1000L, i.size);
    }
}
