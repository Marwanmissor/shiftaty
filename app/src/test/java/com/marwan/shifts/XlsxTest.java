package com.marwan.shifts;

import static org.junit.Assert.*;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

// Robolectric: the reader uses XmlPullParser, which is an Android framework class.
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class XlsxTest {

    /** Synthetic name written as escapes, so the source stays ASCII. */
    private static final String NAME = "موظف ١";

    private static byte[] writeBytes(List<List<String>> rows) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        Xlsx.write(bos, "Team", rows, true);
        return bos.toByteArray();
    }

    @Test
    public void roundTripKeepsEmptyCellsFormulaLikeTextAndXmlCharacters() throws IOException {
        List<List<String>> rows = new ArrayList<>();
        rows.add(new ArrayList<>(Arrays.asList(NAME, "", "=SUM(A1)")));
        rows.add(new ArrayList<>(Arrays.asList("a&b <c> \"d\"", "-5", "+7", "@x")));
        List<List<String>> back = Xlsx.read(new ByteArrayInputStream(writeBytes(rows)));
        assertEquals(rows, back);
    }

    @Test
    public void columnLimitIsEnforced() throws IOException {
        List<String> wide = new ArrayList<>();
        for (int i = 0; i < Xlsx.MAX_COLS + 1; i++) wide.add("x");
        List<List<String>> rows = new ArrayList<>();
        rows.add(wide);
        try {
            Xlsx.read(new ByteArrayInputStream(writeBytes(rows)));
            fail("61 columns must be refused");
        } catch (IOException expected) {
            // expected
        }
    }

    @Test
    public void doctypeIsRefused() throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ZipOutputStream z = new ZipOutputStream(bos);
        z.putNextEntry(new ZipEntry("xl/worksheets/sheet1.xml"));
        String xml = "<?xml version=\"1.0\"?><!DOCTYPE worksheet [<!ENTITY a \"b\">]>"
                + "<worksheet><sheetData/></worksheet>";
        z.write(xml.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
        z.finish();
        try {
            Xlsx.read(new ByteArrayInputStream(bos.toByteArray()));
            fail("DOCTYPE must be refused");
        } catch (IOException expected) {
            // expected
        }
    }
}
