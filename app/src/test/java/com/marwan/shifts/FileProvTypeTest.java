package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The provider answers the type of the file it hands out. A page photo is a JPEG, and the share sheet's receiver asks
 * the provider what it is holding: it answered image/png for every file it did not recognise, so a JPEG was offered to
 * the gallery as a PNG.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class FileProvTypeTest {

    static String type(String name) {
        FileProv p = new FileProv();
        p.attachInfo(org.robolectric.RuntimeEnvironment.getApplication(), new android.content.pm.ProviderInfo());
        return p.getType(android.net.Uri.parse("content://com.marwan.shifts.v31.files/" + name));
    }

    @Test public void aPagePhotoIsAJPEG() {
        assertEquals("image/jpeg", type("roster-photo-0-2026-12.jpg"));
    }

    @Test public void theBackupAndTheCalendarKeepTheirTypes() {
        assertEquals("application/json", type("shiftaty-backup-2026-12-29-0930.json"));
        assertEquals("application/zip", type("shiftaty-backup-2026-12-29-0930.zip"));
        assertEquals("text/calendar", type("roster.ics"));
        assertEquals("application/pdf", type("roster.pdf"));
    }
}
