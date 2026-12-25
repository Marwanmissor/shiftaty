package com.marwan.shifts;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import android.content.Context;
import android.content.res.Configuration;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * «لغة الجهاز» has to leave the language the activity was built with. The base handed to attachBaseContext can
 * already be wrapped in Arabic, and returning it unchanged made the choice do nothing (his videos of build 83).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
public class LangDeviceTest {

    @Test public void choosingTheDeviceLanguageLeavesTheArabicWrap() {
        Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear().putString("lang", "device").commit();
        // the base an activity created in Arabic hands over: its own configuration says Arabic
        Configuration ar = new Configuration(app.getResources().getConfiguration());
        ar.setLocale(new java.util.Locale("ar", "EG"));
        ar.setLayoutDirection(new java.util.Locale("ar", "EG"));
        Context arabicBase = app.createConfigurationContext(ar);
        assertEquals("the base really is Arabic", "ar", arabicBase.getResources().getConfiguration().getLocales().get(0).getLanguage());

        Context out = MainActivity.withLang(arabicBase);
        String got = out.getResources().getConfiguration().getLocales().get(0).getLanguage();
        String system = android.content.res.Resources.getSystem().getConfiguration().getLocales().get(0).getLanguage();
        assertEquals("the choice follows the phone, not the wrap it was built with", system, got);
        assertNotEquals("and it is not the Arabic wrap it started from", "ar", got);
    }
}
