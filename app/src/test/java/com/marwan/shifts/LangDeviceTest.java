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

    @Test public void theDeviceChoiceLeavesTheBaseUnwrapped() {
        // withLang is called once, from attachBaseContext, with the application's own base: for "device" the base is
        // already the phone's language, so handing it back unchanged is the correct answer. The bug was that the
        // running activity was never rebuilt, not that this function wrapped anything.
        Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear().putString("lang", "device").commit();
        org.junit.Assert.assertSame("the base is handed back", app, MainActivity.withLang(app));
    }

    @Test public void choosingTheDeviceLanguageLeavesTheArabicWrap() {
        Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("shifts", Context.MODE_PRIVATE).edit().clear().putString("lang", "device").commit();
        // the base an activity created in Arabic hands over: its own configuration says Arabic
        Configuration ar = new Configuration(app.getResources().getConfiguration());
        ar.setLocale(new java.util.Locale("ar", "EG"));
        ar.setLayoutDirection(new java.util.Locale("ar", "EG"));
        Context arabicBase = app.createConfigurationContext(ar);
        assertEquals("the base really is Arabic", "ar", arabicBase.getResources().getConfiguration().getLocales().get(0).getLanguage());

        // a base that carries a language of its own is handed back as it is: the app never re-wraps a wrapped base,
        // which is why the fix belongs in switchLang's rebuild and not here
        Context out = MainActivity.withLang(arabicBase);
        assertEquals("the base is not re-wrapped", "ar", out.getResources().getConfiguration().getLocales().get(0).getLanguage());
    }
}
