package com.marwan.shifts;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Minimal .xlsx writer and reader. Cells are always inline strings, so nothing is ever stored as a formula.
 * The reader caps sizes because its input is a user-picked file.
 */
final class Xlsx {
    private Xlsx() {}

    static final long MAX_PACKED = 2L * 1024 * 1024;
    static final long MAX_UNPACKED = 10L * 1024 * 1024;
    static final int MAX_ROWS = 400;
    static final int MAX_COLS = 60;

    private static final String NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String XML_HEAD = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n";
    private static final String CONTENT_TYPES = XML_HEAD
            + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
            + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
            + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
            + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
            + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
            + "</Types>";
    private static final String ROOT_RELS = XML_HEAD
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" Type=\"" + REL + "/officeDocument\" Target=\"xl/workbook.xml\"/>"
            + "</Relationships>";
    private static final String WB_RELS = XML_HEAD
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" Type=\"" + REL + "/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
            + "</Relationships>";

    /** Writes one sheet. Empty or null cells are left out, so the reader keeps their place from the cell ref. */
    static void write(OutputStream out, String sheet, List<List<String>> rows, boolean rtl) throws IOException {
        ZipOutputStream z = new ZipOutputStream(out);
        put(z, "[Content_Types].xml", CONTENT_TYPES);
        put(z, "_rels/.rels", ROOT_RELS);
        put(z, "xl/workbook.xml", workbookXml(sheet));
        put(z, "xl/_rels/workbook.xml.rels", WB_RELS);
        put(z, "xl/worksheets/sheet1.xml", sheetXml(rows, rtl));
        z.finish();
        out.flush();
    }

    /** Reads the first sheet. Returns rows; a missing cell inside a row is "". */
    static List<List<String>> read(InputStream in) throws IOException {
        ZipInputStream zis = new ZipInputStream(new Limited(in, MAX_PACKED));
        byte[] sheet1 = null, firstOther = null, sst = null;
        long unpacked = 0;
        byte[] buf = new byte[8192];
        ZipEntry e;
        while ((e = zis.getNextEntry()) != null) {
            String name = e.getName();
            boolean isSst = "xl/sharedStrings.xml".equals(name);
            boolean isSheet = name.startsWith("xl/worksheets/") && name.endsWith(".xml");
            ByteArrayOutputStream bos = (isSst || isSheet) ? new ByteArrayOutputStream() : null;
            int n;
            while ((n = zis.read(buf)) != -1) {
                unpacked += n;
                // zip bombs: bound the decompressed size, not just the file size
                if (unpacked > MAX_UNPACKED) throw new IOException("xlsx too large unpacked");
                if (bos != null) bos.write(buf, 0, n);
            }
            zis.closeEntry();
            if (isSst) {
                sst = bos.toByteArray();
                refuseDoctype(sst);
            } else if (isSheet) {
                byte[] b = bos.toByteArray();
                refuseDoctype(b);
                if (name.equals("xl/worksheets/sheet1.xml")) sheet1 = b;
                else if (firstOther == null) firstOther = b;
            }
        }
        byte[] sheet = sheet1 != null ? sheet1 : firstOther;
        if (sheet == null) throw new IOException("xlsx has no worksheet");
        return sheetRows(sheet, sharedStrings(sst));
    }

    // ---- writer helpers ----

    private static void put(ZipOutputStream z, String name, String body) throws IOException {
        z.putNextEntry(new ZipEntry(name));
        z.write(body.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }

    private static String workbookXml(String sheet) {
        return XML_HEAD
                + "<workbook xmlns=\"" + NS + "\" xmlns:r=\"" + REL + "\"><sheets>"
                + "<sheet name=\"" + escape(sheetName(sheet)) + "\" sheetId=\"1\" r:id=\"rId1\"/>"
                + "</sheets></workbook>";
    }

    /** Excel forbids []:*?/\ and names over 31 characters. */
    static String sheetName(String s) {
        String n = s == null ? "" : s.replaceAll("[\\[\\]:*?/\\\\]", " ").trim();
        if (n.length() > 31) n = n.substring(0, 31).trim();
        return n.isEmpty() ? "Sheet1" : n;
    }

    private static String sheetXml(List<List<String>> rows, boolean rtl) {
        StringBuilder sb = new StringBuilder(XML_HEAD);
        sb.append("<worksheet xmlns=\"").append(NS).append("\"><sheetViews><sheetView workbookViewId=\"0\"")
                .append(rtl ? " rightToLeft=\"1\"" : "").append("/></sheetViews><sheetData>");
        if (rows != null) {
            for (int r = 0; r < rows.size(); r++) {
                sb.append("<row r=\"").append(r + 1).append("\">");
                List<String> row = rows.get(r);
                for (int c = 0; row != null && c < row.size(); c++) {
                    String v = row.get(c);
                    if (v == null || v.isEmpty()) continue;
                    sb.append("<c r=\"").append(colName(c)).append(r + 1)
                            .append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                            .append(escape(v)).append("</t></is></c>");
                }
                sb.append("</row>");
            }
        }
        sb.append("</sheetData></worksheet>");
        return sb.toString();
    }

    /** Escapes XML and replaces characters XML 1.0 does not allow with a space. */
    static String escape(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&apos;"); break;
                default:
                    boolean bad = (ch < 0x20 && ch != '\t' && ch != '\n' && ch != '\r') || ch == 0xFFFE || ch == 0xFFFF;
                    sb.append(bad ? ' ' : ch);
            }
        }
        return sb.toString();
    }

    /** 0 -> A, 25 -> Z, 26 -> AA. */
    static String colName(int c) {
        StringBuilder sb = new StringBuilder();
        for (int n = c + 1; n > 0; n = (n - 1) / 26) {
            sb.insert(0, (char) ('A' + (n - 1) % 26));
        }
        return sb.toString();
    }

    // ---- reader helpers ----

    /** Stops reading once the packed input passes the cap. */
    private static final class Limited extends FilterInputStream {
        private long left;

        Limited(InputStream in, long max) {
            super(in);
            left = max;
        }

        @Override public int read() throws IOException {
            int b = super.read();
            if (b >= 0) take(1);
            return b;
        }

        @Override public int read(byte[] b, int off, int len) throws IOException {
            int n = super.read(b, off, len);
            if (n > 0) take(n);
            return n;
        }

        @Override public long skip(long k) throws IOException {
            long n = super.skip(k);
            if (n > 0) take(n);
            return n;
        }

        private void take(long n) throws IOException {
            left -= n;
            if (left < 0) throw new IOException("xlsx too large packed");
        }
    }

    /** XML entities could expand past our caps, so DOCTYPE and ENTITY declarations are refused outright. */
    private static void refuseDoctype(byte[] xml) throws IOException {
        String s = new String(xml, StandardCharsets.UTF_8).toUpperCase(Locale.ROOT);
        if (s.contains("<!DOCTYPE") || s.contains("<!ENTITY")) throw new IOException("xlsx DOCTYPE refused");
    }

    private static XmlPullParser newParser(byte[] bytes) throws IOException {
        try {
            XmlPullParserFactory f = XmlPullParserFactory.newInstance();
            f.setNamespaceAware(true);
            XmlPullParser p = f.newPullParser();
            p.setInput(new ByteArrayInputStream(bytes), "UTF-8");
            return p;
        } catch (XmlPullParserException e) {
            throw new IOException("bad xml", e);
        }
    }

    private static List<String> sharedStrings(byte[] bytes) throws IOException {
        List<String> out = new ArrayList<>();
        if (bytes == null) return out;
        try {
            XmlPullParser p = newParser(bytes);
            StringBuilder cur = null;
            boolean capture = false, phonetic = false;
            for (int ev = p.getEventType(); ev != XmlPullParser.END_DOCUMENT; ev = p.next()) {
                if (ev == XmlPullParser.START_TAG) {
                    String n = p.getName();
                    if ("si".equals(n)) cur = new StringBuilder();
                    else if ("rPh".equals(n)) phonetic = true;   // phonetic hints are not cell text
                    else if ("t".equals(n) && cur != null && !phonetic) capture = true;
                } else if (ev == XmlPullParser.END_TAG) {
                    String n = p.getName();
                    if ("t".equals(n)) capture = false;
                    else if ("rPh".equals(n)) phonetic = false;
                    else if ("si".equals(n) && cur != null) {
                        out.add(cur.toString());
                        cur = null;
                    }
                } else if (ev == XmlPullParser.TEXT && capture && cur != null) {
                    cur.append(p.getText());
                }
            }
        } catch (XmlPullParserException e) {
            throw new IOException("bad sharedStrings", e);
        }
        return out;
    }

    private static List<List<String>> sheetRows(byte[] bytes, List<String> sst) throws IOException {
        List<List<String>> rows = new ArrayList<>();
        try {
            XmlPullParser p = newParser(bytes);
            String ref = null, type = null;
            StringBuilder val = null;
            boolean capture = false;
            for (int ev = p.getEventType(); ev != XmlPullParser.END_DOCUMENT; ev = p.next()) {
                if (ev == XmlPullParser.START_TAG) {
                    String n = p.getName();
                    if ("c".equals(n)) {
                        ref = p.getAttributeValue(null, "r");
                        type = p.getAttributeValue(null, "t");
                        val = new StringBuilder();
                    } else if (val != null && ("v".equals(n) || "t".equals(n))) {
                        capture = true;
                    }
                } else if (ev == XmlPullParser.TEXT && capture && val != null) {
                    val.append(p.getText());
                } else if (ev == XmlPullParser.END_TAG) {
                    String n = p.getName();
                    if ("v".equals(n) || "t".equals(n)) {
                        capture = false;
                    } else if ("c".equals(n) && val != null) {
                        // an empty styled cell is still a cell, and a sheet is written with them far past the last
                        // real value: it says nothing, so it must not trip the row or column limits
                        String cell = resolve(type, val.toString(), sst);
                        if (cell != null && !cell.isEmpty()) place(rows, ref, cell);
                        val = null;
                    }
                }
            }
        } catch (XmlPullParserException e) {
            throw new IOException("bad sheet xml", e);
        }
        // drop trailing empty rows and trailing blanks so the result matches what was written
        for (List<String> row : rows) {
            while (!row.isEmpty() && row.get(row.size() - 1).isEmpty()) row.remove(row.size() - 1);
        }
        while (!rows.isEmpty() && rows.get(rows.size() - 1).isEmpty()) rows.remove(rows.size() - 1);
        return rows;
    }

    private static String resolve(String type, String text, List<String> sst) throws IOException {
        if (!"s".equals(type)) return text;   // inlineStr, str, n, b and plain values
        int idx;
        try {
            idx = Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new IOException("bad shared string index", e);
        }
        if (idx < 0 || idx >= sst.size()) throw new IOException("shared string index out of range");
        return sst.get(idx);
    }

    private static void place(List<List<String>> rows, String ref, String value) throws IOException {
        if (ref == null) throw new IOException("cell without ref");
        int col = 0, i = 0;
        while (i < ref.length() && isAsciiLetter(ref.charAt(i))) {
            char ch = Character.toUpperCase(ref.charAt(i));
            col = col * 26 + (ch - 'A' + 1);
            if (col > MAX_COLS) throw new IOException("xlsx over 60 columns");
            i++;
        }
        int row;
        try {
            row = Integer.parseInt(ref.substring(i));
        } catch (RuntimeException e) {
            throw new IOException("bad cell ref " + ref, e);
        }
        if (col == 0 || row < 1) throw new IOException("bad cell ref " + ref);
        if (row > MAX_ROWS) throw new IOException("xlsx over 400 rows");
        col -= 1;
        row -= 1;
        while (rows.size() <= row) rows.add(new ArrayList<String>());
        List<String> r = rows.get(row);
        while (r.size() <= col) r.add("");
        r.set(col, value);
    }

    private static boolean isAsciiLetter(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
    }
}
