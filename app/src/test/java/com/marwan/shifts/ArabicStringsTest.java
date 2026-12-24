package com.marwan.shifts;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The Arabic wording the fourth review asked for (item 8).
 *
 * A work track is a «مسار», not a «تراكل»; the export sheet's subtitle described a sheet that no longer exists; and
 * every count of hours was said the same way, so two hours read «٢ ساعة» instead of «ساعتين».
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ArabicStringsTest {

    private static MainActivity app() {
        MainActivity a = ShotTest.openQ("ar-w411dp-h891dp-xxhdpi", UiKit.THEME_LIGHT, true);
        Loc.attach(a);
        return a;
    }

    @Test public void aTrackIsAMasar() {
        MainActivity a = app();
        String s = Loc.f(R.string.s293, "تعاقد");
        assertEquals("the track line says مسار", "مسار المستشفى تعاقد", s);
    }

    @Test public void theExportSubtitleIsTheSheetHeHas() {
        MainActivity a = app();
        String s = Loc.s(R.string.s81);
        assertEquals("it names the three things the sheet offers", "PDF للطباعة، صورة للمشاركة، أو ملف تقويم تستورده", s);
    }

    @Test public void hoursAreSaidInTheirOwnForm() {
        MainActivity a = app();
        assertEquals("one hour", "ساعة", Reminder.leadWord(60));
        assertEquals("two hours", "ساعتين", Reminder.leadWord(120));
        assertEquals("five hours", "٥ ساعات", Reminder.leadWord(300));
        assertEquals("twelve hours", "١٢ ساعة", Reminder.leadWord(720));
    }
}
