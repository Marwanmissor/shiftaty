package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.content.Intent;
import android.provider.MediaStore;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowActivity;

/**
 * Picking a roster photo opens the phone's own photo grid on Android 13 and up, and the document picker everywhere
 * else, including on a phone with nothing that answers the grid intent. The order asked for the visual picker with a
 * safe fallback, so the fallback is the half that must never be missing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class RosterPickerTest {

    static MainActivity open() {
        RosterDb.reset();
        Sync.OFF = true;
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.sp.edit().clear().putString("hids", "0").putString("h0", "مستشفى أ").putInt("htu_0", 12)
                .putString("lang", "ar").putInt("theme", 1).commit();
        a.hidsC = null;
        return a;
    }

    static Intent started(MainActivity a) {
        ShadowActivity s = Shadows.shadowOf(a);
        ShadowActivity.IntentForResult r = s.getNextStartedActivityForResult();
        assertNotNull("a picker was opened", r);
        return r.intent;
    }

    @Test public void thePhotoGridIsUsedWhenThePhoneHasOne() {
        MainActivity a = open();
        // a phone with a gallery that answers the grid intent
        android.content.pm.ResolveInfo ri = new android.content.pm.ResolveInfo();
        ri.activityInfo = new android.content.pm.ActivityInfo();
        ri.activityInfo.packageName = "com.android.gallery";
        ri.activityInfo.name = "com.android.gallery.PickActivity";
        Shadows.shadowOf(a.getPackageManager())
                .addResolveInfoForIntent(new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*"), ri);
        RosterPhoto.pick(a, 0, "2026-12");
        Intent i = started(a);
        assertEquals("the phone's own photo grid", MediaStore.ACTION_PICK_IMAGES, i.getAction());
        assertEquals("showing pictures", "image/*", i.getType());
    }

    @Test public void theDocumentPickerIsTheFallbackOnAnOlderPhone() {
        MainActivity a = open();
        // a phone with nothing that answers the grid intent - an older release, or a stripped ROM: the fallback is
        // what opens, and it must never be skipped just because the platform is new enough to have the grid
        org.robolectric.shadows.ShadowPackageManager pm = Shadows.shadowOf(a.getPackageManager());
        pm.removeResolveInfosForIntent(new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*"), a.getPackageName());
        RosterPhoto.pick(a, 0, "2026-12");
        Intent i = started(a);
        assertEquals("the document picker", Intent.ACTION_OPEN_DOCUMENT, i.getAction());
    }
}
