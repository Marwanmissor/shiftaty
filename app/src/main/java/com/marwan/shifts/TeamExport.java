package com.marwan.shifts;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Export of one team's month: Excel rows, the A4 PDF, the PNG, the per-person QR text, and the logo file.
 * Everything is written locally; nothing is sent from here.
 */
final class TeamExport {
    private TeamExport() {}

    static final int PDF_PER_PAGE = 18;
    private static final long MAX_LOGO_BYTES = 8L * 1024 * 1024;
    private static final int LOGO_PX = 512;

    static File exportDir(Context c) {
        File d = new File(c.getCacheDir(), "export");
        d.mkdirs();
        return d;
    }

    /** The logo lives under filesDir/team/ and is keyed by team id, so no database column is needed. */
    static File logoFile(Context c, long team) {
        File d = new File(c.getFilesDir(), "team");
        d.mkdirs();
        return new File(d, "logo_" + team + ".png");
    }

    static Bitmap logo(Context c, long team) {
        File f = logoFile(c, team);
        return f.exists() ? BitmapFactory.decodeFile(f.getPath()) : null;
    }

    /** Reads a picked image, scales it down to LOGO_PX and stores it as the team's logo. */
    static void saveLogo(Context c, InputStream in, long team) throws IOException {
        byte[] bytes = readAll(in);
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
        if (o.outWidth <= 0 || o.outHeight <= 0) throw new IOException("not an image");
        int s = 1;
        while (Math.max(o.outWidth, o.outHeight) / s > LOGO_PX * 2) s *= 2;
        o.inJustDecodeBounds = false;
        o.inSampleSize = s;
        Bitmap b = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
        if (b == null) throw new IOException("bad image");
        float k = LOGO_PX / (float) Math.max(b.getWidth(), b.getHeight());
        Bitmap small = k < 1f
                ? Bitmap.createScaledBitmap(b, Math.round(b.getWidth() * k), Math.round(b.getHeight() * k), true)
                : b;
        File f = logoFile(c, team);
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        try (FileOutputStream os = new FileOutputStream(tmp)) {
            if (!small.compress(Bitmap.CompressFormat.PNG, 100, os)) throw new IOException("compress");
        } finally {
            if (small != b) small.recycle();
            b.recycle();
        }
        if (!tmp.renameTo(f)) {
            tmp.delete();
            throw new IOException("rename");
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            bo.write(buf, 0, n);
            if (bo.size() > MAX_LOGO_BYTES) throw new IOException("too big");
        }
        return bo.toByteArray();
    }

    static int days(String ym) {
        return Integer.parseInt(TeamRules.monthLast(ym).substring(8));
    }

    /** "yyyyMM" and a day number to the "yyyy-MM-dd" key that TeamStore uses. */
    static String dateOf(String ym, int d) {
        return ym.substring(0, 4) + "-" + ym.substring(4, 6) + String.format(Locale.US, "-%02d", d);
    }

    /** Codes of one day in the fixed order, joined with "/" so the import can split them again. */
    static String codeText(Set<String> codes) {
        StringBuilder sb = new StringBuilder();
        for (String c : TeamStore.CODES) {
            if (codes.contains(c)) {
                if (sb.length() > 0) sb.append('/');
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** The first code of a day in the fixed order; decides the colour of a cell. */
    static String primary(Set<String> codes) {
        for (String c : TeamStore.CODES) if (codes.contains(c)) return c;
        return codes.isEmpty() ? "" : codes.iterator().next();
    }

    static int colourOf(String code) {
        if ("D".equals(code)) return 0xFFFFE082;
        if ("N".equals(code)) return 0xFF90CAF9;
        if ("X".equals(code)) return 0xFFEF9A9A;
        if ("A".equals(code)) return 0xFFC5E1A5;
        if ("B".equals(code)) return 0xFFCE93D8;
        if ("OFF".equals(code)) return 0xFFE0E0E0;
        if ("LV".equals(code)) return 0xFFFFCC80;
        return Color.WHITE;
    }

    /** The plain text in one person's QR: name, month, then one line per code with its days. */
    static String qrText(String name, String ym, Map<String, Set<String>> byDate, int dayCount) {
        StringBuilder sb = new StringBuilder();
        sb.append(name).append('\n').append(ym.substring(0, 4)).append('-').append(ym.substring(4, 6));
        for (String code : TeamStore.CODES) {
            StringBuilder d = new StringBuilder();
            for (int day = 1; day <= dayCount; day++) {
                Set<String> cs = byDate == null ? null : byDate.get(dateOf(ym, day));
                if (cs != null && cs.contains(code)) {
                    if (d.length() > 0) d.append(',');
                    d.append(day);
                }
            }
            if (d.length() > 0) sb.append('\n').append(code).append(' ').append(d);
        }
        return sb.toString();
    }

    /** A square QR bitmap of about px pixels, or null when the text does not fit a QR code. */
    static Bitmap qr(String text, int px) {
        boolean[][] m = QrEncoder.encode(text.getBytes(StandardCharsets.UTF_8));
        if (m == null) return null;
        int n = m.length, quiet = 4, total = n + 2 * quiet;
        int cell = Math.max(1, px / total);
        int size = cell * total;
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(Color.WHITE);
        Paint p = new Paint();
        p.setColor(Color.BLACK);
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (m[y][x]) c.drawRect((x + quiet) * cell, (y + quiet) * cell, (x + quiet + 1) * cell, (y + quiet + 1) * cell, p);
            }
        }
        return b;
    }

    /** Rows for the Excel file: row 1 is the day numbers, column 1 the names, as the import expects. */
    static List<List<String>> rows(String ym, List<TeamStore.Staff> staff, Map<Long, Map<String, Set<String>>> month,
                                   String nameHeader) {
        int days = days(ym);
        List<List<String>> out = new ArrayList<>();
        List<String> head = new ArrayList<>();
        head.add(nameHeader);
        for (int d = 1; d <= days; d++) head.add(String.valueOf(d));
        out.add(head);
        for (TeamStore.Staff s : staff) {
            List<String> row = new ArrayList<>();
            row.add(s.name);
            Map<String, Set<String>> byDate = month.get(s.id);
            for (int d = 1; d <= days; d++) {
                Set<String> cs = byDate == null ? null : byDate.get(dateOf(ym, d));
                row.add(cs == null ? "" : codeText(cs));
            }
            out.add(row);
        }
        return out;
    }

    static void writeXlsx(OutputStream out, String sheet, List<List<String>> rows) throws IOException {
        Xlsx.write(out, sheet, rows, Loc.rtl);
    }

    static void writePdf(OutputStream out, String teamName, String ym, List<TeamStore.Staff> staff,
                         Map<Long, Map<String, Set<String>>> month, Bitmap logo) throws IOException {
        PdfDocument doc = new PdfDocument();
        try {
            int w = 842, h = 595, margin = 20, nameW = 150;
            float cellW = (w - 2 * margin - nameW) / (float) days(ym);
            float rowH = 24f;
            int pages = Math.max(1, (staff.size() + PDF_PER_PAGE - 1) / PDF_PER_PAGE);
            for (int p = 0; p < pages; p++) {
                PdfDocument.Page pg = doc.startPage(new PdfDocument.PageInfo.Builder(w, h, p + 1).create());
                Canvas c = pg.getCanvas();
                c.drawColor(Color.WHITE);
                title(c, teamName, ym, margin, logo);
                int from = p * PDF_PER_PAGE, to = Math.min(staff.size(), from + PDF_PER_PAGE);
                drawGrid(c, ym, staff.subList(from, to), month, margin, 50, nameW, cellW, rowH);
                keyLine(c, margin, h - margin + 4);
                doc.finishPage(pg);
            }
            doc.writeTo(out);
        } finally {
            doc.close();
        }
    }

    static void writePng(OutputStream out, String teamName, String ym, List<TeamStore.Staff> staff,
                         Map<Long, Map<String, Set<String>>> month, Bitmap logo) throws IOException {
        float nameW = 200f, cellW = 40f, rowH = 36f, top = 50f;
        int w = (int) (nameW + cellW * days(ym) + 20), h = (int) (top + rowH * (staff.size() + 1) + 44);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        try {
            Canvas c = new Canvas(b);
            c.drawColor(Color.WHITE);
            title(c, teamName, ym, 10, logo);
            drawGrid(c, ym, staff, month, 10, top, nameW, cellW, rowH);
            keyLine(c, 10, h - 14);
            if (!b.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("png");
        } finally {
            b.recycle();
        }
    }

    /**
     * The file's title, with the hospital's logo beside it when one is set: the logo used to be drawn on the
     * supervisor's own screen and on nothing that leaves the phone, which is the one place it is not needed.
     */
    private static void title(Canvas c, String teamName, String ym, float x, Bitmap logo) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float at = x;
        if (logo != null && logo.getHeight() > 0) {
            float h = 28f, w = h * logo.getWidth() / logo.getHeight();
            RectF dst = new RectF(at, 4f, at + w, 4f + h);
            c.drawBitmap(logo, null, dst, p);
            at += w + 8f;
        }
        p.setColor(Color.rgb(20, 20, 20));
        p.setTextSize(18f);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        c.drawText(teamName + "  " + ym.substring(0, 4) + "-" + ym.substring(4, 6), at, 32f, p);
    }

    /** The key to the codes, under the grid: a colleague who receives the picture cannot guess what A or X mean. */
    private static void keyLine(Canvas c, float x, float y) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.rgb(90, 90, 90));
        p.setTextSize(9f);
        c.drawText(Loc.s(R.string.team_key), x, y, p);
    }

    /** Draws the header and one block of staff rows; used for each PDF page and for the PNG. */
    static void drawGrid(Canvas c, String ym, List<TeamStore.Staff> rows, Map<Long, Map<String, Set<String>>> month,
                         float left, float top, float nameW, float cellW, float rowH) {
        int days = days(ym);
        Paint name = new Paint(Paint.ANTI_ALIAS_FLAG);
        name.setColor(Color.rgb(20, 20, 20));
        name.setTextSize(rowH * 0.45f);
        Paint cellText = new Paint(Paint.ANTI_ALIAS_FLAG);
        cellText.setColor(Color.rgb(20, 20, 20));
        cellText.setTextAlign(Paint.Align.CENTER);
        cellText.setTextSize(rowH * (cellW < 26 ? 0.36f : 0.45f));
        Paint fill = new Paint();
        fill.setStyle(Paint.Style.FILL);
        Paint line = new Paint();
        line.setColor(Color.rgb(180, 180, 180));
        line.setStrokeWidth(1f);

        // header: day numbers
        name.setTypeface(Typeface.DEFAULT_BOLD);
        cellText.setTypeface(Typeface.DEFAULT_BOLD);
        for (int d = 1; d <= days; d++) {
            c.drawText(String.valueOf(d), left + nameW + (d - 1) * cellW + cellW / 2, top + rowH * 0.7f, cellText);
        }
        name.setTypeface(Typeface.DEFAULT);
        cellText.setTypeface(Typeface.DEFAULT);

        for (int r = 0; r < rows.size(); r++) {
            TeamStore.Staff s = rows.get(r);
            float y = top + rowH * (r + 1);
            c.drawText(fit(s.name, nameW - 8, name), left + 4, y + rowH * 0.68f, name);
            Map<String, Set<String>> byDate = month.get(s.id);
            for (int d = 1; d <= days; d++) {
                Set<String> cs = byDate == null ? null : byDate.get(dateOf(ym, d));
                if (cs == null || cs.isEmpty()) continue;
                float x = left + nameW + (d - 1) * cellW;
                fill.setColor(colourOf(primary(cs)));
                c.drawRect(x + 1, y + 1, x + cellW - 1, y + rowH - 1, fill);
                c.drawText(codeText(cs), x + cellW / 2, y + rowH * 0.66f, cellText);
            }
        }

        float right = left + nameW + days * cellW;
        float bottom = top + rowH * (rows.size() + 1);
        for (int r = 0; r <= rows.size() + 1; r++) {
            float y = top + rowH * r;
            c.drawLine(left, y, right, y, line);
        }
        c.drawLine(left, top, left, bottom, line);
        c.drawLine(left + nameW, top, left + nameW, bottom, line);
        for (int d = 0; d <= days; d++) {
            float x = left + nameW + d * cellW;
            c.drawLine(x, top, x, bottom, line);
        }
    }

    private static String fit(String s, float maxW, Paint p) {
        String t = s == null ? "" : s;
        while (t.length() > 1 && p.measureText(t) > maxW) t = t.substring(0, t.length() - 1);
        return t;
    }
}
