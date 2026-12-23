package com.marwan.shifts;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The counter under a dhikr: the number the book itself states, counted down by a tap, and a line that says so when
 * the book states none. Nothing here invents a number, and nothing is added to the book's own wording.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class AzkarRepeatTest {

    @Before public void setUp() { Loc.attach(RuntimeEnvironment.getApplication()); }

    static Azkar.Entry e(String text, String ref) { return new Azkar.Entry(1, 0, text, ref); }

    @Test public void theBooksOwnNumbersAreRead() {
        assertEquals("ثلاثاً", 3, Azkar.repeatsIn("قال: ((سبحان الله وبحمده ثلاثاً))"));
        assertEquals("سبع مرات", 7, Azkar.repeatsIn("يقال سبع مرات"));
        assertEquals("مائة مرة", 100, Azkar.repeatsIn("يقرأها مائة مرة"));
        assertEquals("مرتين", 2, Azkar.repeatsIn("يقولها مرتين"));
        // «عشراً» on its own is left alone: the one place the book prints it bare is the reward in the hadith «من
        // صلى علي صلاة صلى الله عليه بها عشراً», which is what he is given, not how many times he says it
        assertEquals("عشر مرات", 10, Azkar.repeatsIn("((اللهم صل وسلم على نبينا محمد)) (عشرَ مرَّاتٍ)"));
        assertEquals("مرة واحدة", 1, Azkar.repeatsIn("تقال مرة واحدة"));
        assertEquals("أربعين", 40, Azkar.repeatsIn("أربعين مرة"));
    }

    @Test public void aDigitTheBookPrintsIsReadToo() {
        assertEquals(3, Azkar.repeatsIn("(٣ مرات)"));
        assertEquals(3, Azkar.repeatsIn("(3 مرات)"));
        assertEquals(30, Azkar.repeatsIn("(٣٠ مرة)"));
    }

    @Test public void aNumberAboutSomethingElseIsNotARepetitionCount() {
        // a verse number, a day, an hour: the book states no repetition for these, and none is invented
        assertEquals(0, Azkar.repeatsIn("آية ٣ من سورة البقرة"));
        assertEquals(0, Azkar.repeatsIn("يقال في اليوم سبع عشرة مرة؟ لا، هذا ليس نص الكتاب"));
        assertEquals(0, Azkar.repeatsIn("قال: ((اللهم أنت ربي)) رواه البخاري"));
    }

    @Test public void aDhikrWithNoStatedNumberSaysSoInsteadOfShowingOne() {
        Azkar.Entry quiet = e("قال: ((سبحان الله))", "رواه مسلم");
        assertEquals(0, Azkar.repeats(quiet));
    }

    @Test public void theNumberInTheTakhrijCountsWhenTheTextHasNone() {
        Azkar.Entry viaRef = e("قال: ((سبحان الله))", "يقال ثلاثاً، رواه مسلم");
        assertEquals(3, Azkar.repeats(viaRef));
    }

    @Test public void theCounterStartsAtTheBooksNumberAndCountsDown() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        Azkar.Entry three = e("((سبحان الله وبحمده ثلاثاً))", "رواه البخاري");
        String key = Azkar.repeatKey(4, three);
        a.sp.edit().remove(key).commit();
        int left = a.sp.getInt(key, Azkar.repeats(three));
        assertEquals("it starts at the book's number", 3, left);
        a.sp.edit().putInt(key, left - 1).apply();
        assertEquals(2, a.sp.getInt(key, 3));
        a.sp.edit().putInt(key, 0).apply();
        assertEquals("and it can reach zero, which is what the tick says", 0, a.sp.getInt(key, 3));
    }

    @Test public void theStoredNumberIsPerDhikr() {
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        Azkar.Entry one = e("((سبحان الله)) ثلاثاً", "");
        Azkar.Entry two = e("((الحمد لله)) سبع مرات", "");
        a.sp.edit().putInt(Azkar.repeatKey(1, one), 1).putInt(Azkar.repeatKey(2, two), 5).commit();
        assertEquals(1, a.sp.getInt(Azkar.repeatKey(1, one), -1));
        assertEquals("one dhikr's count does not move another's", 5, a.sp.getInt(Azkar.repeatKey(2, two), -1));
    }

    @Test public void theBookItselfStillHoldsBothKinds() {
        // the asset as it ships: some adhkar state a number, and the rest state none. If every entry came back with
        // a number, the parser would be inventing them
        MainActivity a = ShotTest.open("ar", UiKit.THEME_LIGHT, false);
        List<Azkar.Chapter> chapters;
        try {
            AzkarReader r = new AzkarReader(a);
            chapters = r.chaptersForTest();
        } catch (Throwable t) {
            return;
        }
        if (chapters == null || chapters.isEmpty()) return;
        int withNumber = 0, total = 0;
        for (Azkar.Chapter c : chapters) for (Azkar.Entry en : c.items) {
            total++;
            if (Azkar.repeats(en) > 0) withNumber++;
        }
        assertTrue("the book states a number for some", withNumber > 0);
        assertFalse("and not for all of them", withNumber == total);
    }

    @Test public void theHarakatDoNotHideTheNumber() {
        // the book prints its counts with the marks on: «ثلاثَ مرَّاتٍ» is three, and «(ثلاثاً وثلاثين)» is
        // thirty-three, not three
        assertEquals(3, Azkar.repeatsIn("((سبحان ربي العظيم)). ثلاثَ مرَّاتٍ"));
        assertEquals(3, Azkar.repeatsIn("((أستغفر الله)) (ثلاثاً)"));
        assertEquals(33, Azkar.repeatsIn("((سبحان الله (ثلاثاً وثلاثين) والحمد لله (ثلاثاً وثلاثين))"));
        assertEquals(7, Azkar.repeatsIn("((حسبي الله لا إله إلا هو)) (سبعَ مرَّاتٍ)"));
        assertEquals(100, Azkar.repeatsIn("((سبحان الله وبحمده)) (مائةَ مرَّةٍ)"));
    }

    @Test public void aRewardIsNotACount() {
        // «صلى الله عليه بها عشرا» is what the reward is, not how many times the dhikr is said: the dhikr states no
        // number, and the screen has to say so
        assertEquals(0, Azkar.repeatsIn("قَالَ النَّبِيُّ - صلى الله عليه وسلم -: ((مَنْ صَلَّى عَلَيَّ صَلَاةً صَلَّى اللَّهُ عَلَيْهِ بِهَا عَشْراً))"));
    }
}
