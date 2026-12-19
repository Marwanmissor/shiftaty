package com.marwan.shifts;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * The bundled Quran text is Tanzil's file, byte for byte. These tests hold the three things that could quietly go
 * wrong: the asset drifting from the source (checksum), a reader that loses or reorders ayahs, and the last
 * position being forgotten or read as nonsense.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class QuranTest {

    /** sha256 of the file fetched from tanzil.net (Uthmani, txt-2 export) on 2026-12-19. */
    static final String SOURCE_SHA256 = "bf4f57b968d03f4131c070b1e285da9be0e0a108a21c910e872801ca273312c8";

    static String asset(String name) throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        InputStream in = c.getAssets().open(name);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
        in.close();
        return new String(o.toByteArray(), "UTF-8");
    }

    static String sha256(String s) throws Exception {
        MessageDigest d = MessageDigest.getInstance("SHA-256");
        byte[] h = d.digest(s.getBytes("UTF-8"));
        StringBuilder b = new StringBuilder();
        for (byte x : h) b.append(String.format("%02x", x));
        return b.toString();
    }

    @Test public void theBundledTextIsTanzilsFileUnchanged() throws Exception {
        assertEquals("the asset is the source file, byte for byte", SOURCE_SHA256, sha256(asset(Quran.TEXT_ASSET)));
    }

    @Test public void everySurahAndAyahIsThere() throws Exception {
        String text = asset(Quran.TEXT_ASSET);
        List<Quran.Surah> surahs = Quran.surahs(asset(Quran.META_ASSET));
        assertEquals("114 surahs", 114, surahs.size());
        assertEquals("6236 ayahs", 6236, Quran.ayahCount(text));
        int total = 0;
        for (Quran.Surah s : surahs) {
            List<Quran.Ayah> ayahs = Quran.surahAyahs(text, s.index);
            assertEquals("surah " + s.index + " (" + s.name + ") ayah count", s.ayas, ayahs.size());
            for (int i = 0; i < ayahs.size(); i++) assertEquals("ayah number in order", i + 1, ayahs.get(i).number);
            total += ayahs.size();
        }
        assertEquals("the surah counts add up to the file", 6236, total);
    }

    @Test public void theFirstAndLastAyahReadAsTanzilWroteThem() throws Exception {
        String text = asset(Quran.TEXT_ASSET);
        List<Quran.Ayah> fatiha = Quran.surahAyahs(text, 1);
        // the codepoints Tanzil writes, in Tanzil's order: the shadda comes before the fatha
        assertEquals("\u0628\u0650\u0633\u0652\u0645\u0650\u0020\u0671\u0644\u0644\u0651\u064e\u0647\u0650\u0020\u0671\u0644\u0631\u0651\u064e\u062d\u0652\u0645\u064e\u0670\u0646\u0650\u0020\u0671\u0644\u0631\u0651\u064e\u062d\u0650\u064a\u0645\u0650", fatiha.get(0).text);
        List<Quran.Ayah> nas = Quran.surahAyahs(text, 114);
        assertEquals(6, nas.size());
        assertEquals("the last ayah of the file", "\u0645\u0650\u0646\u064e\u0020\u0671\u0644\u0652\u062c\u0650\u0646\u0651\u064e\u0629\u0650\u0020\u0648\u064e\u0671\u0644\u0646\u0651\u064e\u0627\u0633\u0650", nas.get(5).text);
        assertEquals(114, nas.get(5).surah);
        assertEquals(6, nas.get(5).number);
    }

    @Test public void theWholeFileIsSplitIntoTheSameSurahsTheReaderShows() throws Exception {
        String text = asset(Quran.TEXT_ASSET);
        java.util.Map<Integer, List<Quran.Ayah>> all = Quran.split(text);
        assertEquals("every surah is in the split", 114, all.size());
        int total = 0;
        for (Quran.Surah s : Quran.surahs(asset(Quran.META_ASSET))) {
            List<Quran.Ayah> split = all.get(s.index), one = Quran.surahAyahs(text, s.index);
            assertEquals("surah " + s.index + " has the same ayahs either way", one.size(), split.size());
            for (int i = 0; i < one.size(); i++) {
                assertEquals("same ayah number", one.get(i).number, split.get(i).number);
                assertEquals("same text", one.get(i).text, split.get(i).text);
            }
            total += split.size();
        }
        assertEquals("6236 ayahs in the split", 6236, total);
    }

    @Test public void theLastPositionIsRememberedAndNeverReadAsNonsense() {
        assertArrayEquals(new int[]{2, 255}, Quran.position(Quran.store(2, 255)));
        assertArrayEquals("nothing stored yet", new int[]{1, 1}, Quran.position(null));
        assertArrayEquals("junk", new int[]{1, 1}, Quran.position("x|y"));
        assertArrayEquals("out of range", new int[]{1, 1}, Quran.position("200|3"));
        assertArrayEquals("zero ayah", new int[]{1, 1}, Quran.position("3|0"));
    }
}
