package com.marwan.shifts;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * Hisn al-Muslim as the app ships it: every chapter of the book, every dhikr with its own takhrij, and not one
 * artefact of the Word file it came from. These tests fail on the build before the book was in the app at all, and
 * they fail again if an entry, a reference or a letter is lost on the way in.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class AzkarTest {

    static String asset() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        InputStream in = c.getAssets().open(Azkar.ASSET);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
        in.close();
        return new String(o.toByteArray(), "UTF-8");
    }

    @Test public void theWholeBookIsThere() throws Exception {
        List<Azkar.Chapter> ch = Azkar.chapters(asset());
        assertEquals("the book has 132 chapters", 132, ch.size());
        assertEquals("and 265 adhkar in this edition", 265, Azkar.count(ch));
        Set<Integer> nums = new HashSet<>();
        for (Azkar.Chapter c : ch) {
            assertTrue("chapter number " + c.n + " is in range", c.n >= 1 && c.n <= 132);
            assertTrue("chapter " + c.n + " has adhkar", !c.items.isEmpty());
            assertTrue("chapter " + c.n + " has a title", c.title != null && c.title.trim().length() > 0);
            nums.add(c.n);
        }
        assertEquals("every chapter number 1..132 is present", 132, nums.size());
    }

    @Test public void everyDhikrKeepsItsTextAndItsTakhrij() throws Exception {
        List<Azkar.Chapter> ch = Azkar.chapters(asset());
        for (Azkar.Chapter c : ch) {
            for (Azkar.Entry e : c.items) {
                assertTrue("chapter " + c.n + " dhikr " + e.n + " has text", e.text.trim().length() > 0);
                assertTrue("chapter " + c.n + " dhikr " + e.n + " keeps its reference", e.ref.trim().length() > 0);
            }
        }
    }

    @Test public void noArtefactOfTheWordFileReachesTheReader() throws Exception {
        List<Azkar.Chapter> ch = Azkar.chapters(asset());
        for (Azkar.Chapter c : ch) {
            assertFalse("chapter title carries markup: " + c.title, c.title.contains("<w:"));
            assertFalse("chapter title carries an empty marker: " + c.title, c.title.contains("()"));
            for (Azkar.Entry e : c.items) {
                assertFalse("dhikr " + e.n + " carries markup: " + e.text, e.text.contains("<w:"));
                assertFalse("dhikr " + e.n + " carries an empty marker: " + e.text, e.text.contains("()"));
                assertFalse("reference " + e.n + " carries an empty marker: " + e.ref, e.ref.contains("()"));
                assertFalse("dhikr " + e.n + " carries markup in its reference: " + e.ref, e.ref.contains("<w:"));
                assertFalse("dhikr " + e.n + " carries a lost glyph: " + e.text,
                        e.text.contains("\u00d7") || e.text.contains("^") || e.text.contains("%"));
                assertFalse("reference " + e.n + " carries a lost glyph: " + e.ref,
                        e.ref.contains("\u00d7") || e.ref.contains("^") || e.ref.contains("%"));
            }
        }
    }

    /** The three characters the Word file lost are repaired in the asset itself, not only in the reader. */
    @Test public void theAssetItselfCarriesNoLostGlyph() throws Exception {
        String raw = asset();
        assertFalse("the asset still holds a lost honorific: \u00d7", raw.contains("\u00d7"));
        assertFalse("the asset still holds a lost companion honorific: ^", raw.contains("^"));
        assertFalse("the asset still holds a lost muqatta'at: %", raw.contains("%"));
        assertTrue("and the repair is really in there", raw.contains("\u0635\u0644\u0649 \u0627\u0644\u0644\u0647 \u0639\u0644\u064a\u0647 \u0648\u0633\u0644\u0645"));
    }

    @Test public void theFirstDhikrReadsAsTheBookPrintsIt() throws Exception {
        List<Azkar.Chapter> ch = Azkar.chapters(asset());
        Azkar.Entry first = ch.get(0).items.get(0);
        assertEquals("the first chapter is the one on waking", 1, ch.get(0).n);
        assertEquals("the first dhikr is the book's first", 1, first.n);
        assertEquals("its text is the book's own, inside its own brackets",
                "\u0627\u0644\u0652\u062d\u064e\u0645\u0652\u062f\u064f \u0644\u0644\u0651\u064e\u0647\u0650 "
                + "\u0627\u0644\u0651\u064e\u0630\u0650\u064a \u0623\u064e\u062d\u0652\u064a\u064e\u0627\u0646\u064e\u0627 "
                + "\u0628\u064e\u0639\u0652\u062f\u064e \u0645\u064e\u0627 \u0623\u064e\u0645\u064e\u0627\u062a\u064e\u0646\u064e\u0627\u060c "
                + "\u0648\u064e\u0625\u0650\u0644\u064e\u064a\u0652\u0647\u0650 \u0627\u0644\u0646\u0651\u064f\u0634\u064f\u0648\u0631\u064f",
                first.text.replace("((", "").replace("))", "").trim());
        assertTrue("its takhrij names Bukhari and Muslim", first.ref.contains("\u0627\u0644\u0628\u062e\u0627\u0631\u064a")
                && first.ref.contains("\u0645\u0633\u0644\u0645"));
    }

    @Test public void theLastPlaceIsRememberedAndJunkIsRefused() {
        assertArrayEquals(new int[]{59, 3}, Azkar.position(Azkar.store(59, 3)));
        assertArrayEquals("nothing stored yet", new int[]{1, 0}, Azkar.position(null));
        assertArrayEquals("junk", new int[]{1, 0}, Azkar.position("x|y"));
        assertArrayEquals("chapter out of range", new int[]{1, 0}, Azkar.position("200|2"));
        assertArrayEquals("negative entry", new int[]{1, 0}, Azkar.position("3|-1"));
    }
}
