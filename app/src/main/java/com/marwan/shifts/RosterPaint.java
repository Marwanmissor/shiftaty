package com.marwan.shifts;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * The roster as a picture: the calendar grid with its shift chips, the per-hospital cards (name, roster against the
 * target, coverage, attendance), and the story card. Pure drawing over a Model; no hour figures are drawn here.
 */
final class RosterPaint {
    private RosterPaint() {}

    /** One cell of the grid. A cell outside the period has inPeriod false and draws grey. */
    static final class Day {
        int dom;
        boolean inPeriod;
        List<int[]> shifts = new ArrayList<>();
        boolean future;
    }

    /** One hospital's card. */
    static final class Card {
        String name;
        /** The work type beside the name, or null when the record has none worth showing. */
        String type;
        int color;
        Attendance at;
    }

    /**
     * Everything the picture needs, read once from the screen's state. hospName and hospColor are indexed by
     * hospital id so a chip can take its colour and mark (added beyond the first brief: chips need them).
     */
    static final class Model {
        String title, sub, date, legend;
        List<Day> days = new ArrayList<>();
        int lead;
        List<Card> cards = new ArrayList<>();
        boolean wishes;
        // sized by the records the storage can name, not by ten: the painter used to draw record 10 and up
        // grey and unmarked, quietly
        final String[] hospName = new String[DataLayer.MAX_IDS];
        final int[] hospColor = new int[DataLayer.MAX_IDS];
        /** The hospital's short name, for the tag inside a chip: the tag is two of its letters, never a symbol. */
        final String[] hospShort = new String[DataLayer.MAX_IDS];
        /** The page's own surface, so an empty cell takes it instead of a white block on a dark story. */
        int bg = 0xFFFFFFFF;
        /** The legend, one segment per entry, so each code is drawn as its own run. */
        String[] legendParts = new String[0];
        /** The legend split into lines: hour codes, then combinations. */
        String[][] legendLines = new String[0][];
    }

    static Model of(MainActivity a) { return of(a, null); }

    /**
     * The same page, limited to the hospitals he ticked in the export sheet: only their shifts are painted and only
     * their cards are printed, so the file is the selection and not the whole roster. Null means the whole roster.
     */
    static Model of(MainActivity a, java.util.Set<Integer> only) {
        Calendar ps = a.periodStart(), pe = a.periodEnd(), td = a.today();
        Model m = new Model();
        m.title = a.exportTitle();
        m.sub = DataLayer.unitNum(ps.get(Calendar.DAY_OF_MONTH)) + " " + UiKit.MONTHS[ps.get(Calendar.MONTH)] + " - "
                + DataLayer.unitNum(pe.get(Calendar.DAY_OF_MONTH)) + " " + UiKit.MONTHS[pe.get(Calendar.MONTH)] + " "
                + DataLayer.unitNum(pe.get(Calendar.YEAR));
        m.date = DataLayer.unitNum(td.get(Calendar.DAY_OF_MONTH)) + " " + UiKit.MONTHS[td.get(Calendar.MONTH)] + " "
                + DataLayer.unitNum(td.get(Calendar.YEAR));
        m.legend = ExportLayer.legend();
        m.legendParts = ExportLayer.legendParts();
        m.legendLines = ExportLayer.legendLines();
        m.wishes = a.reqMode;
        m.lead = (ps.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7;
        for (int i = 0; i < m.lead; i++) m.days.add(new Day());
        String todayKey = MainActivity.key(td);
        Calendar c = DataLayer.dayCursor(ps), peDay = DataLayer.dayCursor(pe);
        while (!c.after(peDay)) {
            String k = MainActivity.key(c);
            Day d = new Day();
            d.dom = c.get(Calendar.DAY_OF_MONTH);
            d.inPeriod = true;
            // the grid follows the ticks, not the roster on screen: reading the day through the active roster
            // dropped every shift at a hospital that roster does not hold, so exporting another one painted blank
            d.shifts = new ArrayList<>(only != null ? a.allShiftsOn(k) : a.shiftsOn(k));
            if (only != null) {
                for (int i = d.shifts.size() - 1; i >= 0; i--) {
                    int[] x = d.shifts.get(i);
                    // an off day belongs to no hospital and stays: it is the day, not a hospital's shift
                    if (!UiKit.off(x[0]) && !only.contains(Integer.valueOf(x[1]))
                            && !only.contains(Integer.valueOf(a.parentOf(x[1])))) d.shifts.remove(i);
                }
            }
            d.future = k.compareTo(todayKey) > 0;
            m.days.add(d);
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        // whole weeks, at least five rows, so the grid never changes its height between months
        while (m.days.size() < 35 || m.days.size() % 7 != 0) m.days.add(new Day());
        for (int h = 0; h < DataLayer.MAX_IDS; h++) { m.hospName[h] = a.hospName(h); m.hospColor[h] = a.hospColor(h); m.hospShort[h] = a.hospNameShort(h); }
        // the cards follow the ticks like the grid does, so they are read the same way
        PeriodAgg g = PeriodAgg.of(a, ps, pe, td, only != null);
        // the cards are the ticked hospitals, in hospital order: taking them from the roster on screen printed the
        // active roster's cards even when the export was for another roster
        java.util.List<Integer> cardHospitals = new java.util.ArrayList<>();
        if (only != null) {
            // the grid keeps a second track's shifts when its parent is ticked (the filter above reads parentOf), so
            // the cards have to carry that track too: without it the track's shifts were in the calendar and in
            // neither the cards, the colour key nor the WhatsApp summary (Gemini on 03c92bb, 26 December)
            java.util.Set<Integer> want = new java.util.HashSet<>();
            for (int h : only) { want.add(h); want.addAll(a.tracksOf(h)); }
            cardHospitals.addAll(want);
            java.util.Collections.sort(cardHospitals);
        }
        else cardHospitals.addAll(a.records());
        for (int h : cardHospitals) {
            Card cd = new Card();
            cd.name = a.nameBesideTag(h);
            cd.type = a.typeTag(h);
            cd.color = a.hospColor(h);
            cd.at = Attendance.of(a, g, h);
            m.cards.add(cd);
        }
        return m;
    }

    /** A4 landscape at W by H: the calendar on one side, the cards column on the other when cards is true. */
    static void page(Canvas cv, float W, float H, Model m, boolean cards) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        cv.drawColor(Color.WHITE);
        float u = W / 842f, mg = 28 * u;
        boolean rtl = Loc.rtl;
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(true); p.setColor(0xFF101828);
        text(cv, p, m.title, W / 2, mg + 14 * u, W - 2 * mg, 24 * u);
        p.setFakeBoldText(false); p.setColor(0xFF6B7280);
        text(cv, p, m.sub, W / 2, mg + 33 * u, W - 2 * mg, 10 * u);
        float top = mg + 56 * u, bottom = H - mg - 22 * u, gap = 14 * u;
        int n = m.cards.size();
        float cardsW = cards && n > 0 ? (n <= 4 ? 220 * u : 380 * u) : 0;
        float calW = W - 2 * mg - (cardsW > 0 ? cardsW + gap : 0);
        float calX0 = rtl ? mg + cardsW + gap : mg;
        calendar(cv, p, m, calX0, top, calW, bottom - top, u, rtl, 0xFF111827, 0xFFD1D5DB, 0xFFE5E7EB);
        if (cardsW > 0) {
            float cardsX0 = rtl ? mg : W - mg - cardsW;
            int cols = n <= 4 ? 1 : 2;
            int rowsC = (n + cols - 1) / cols;
            float cardW = (cardsW - (cols - 1) * gap) / cols;
            // the rows take the column's whole height: one hospital fills the sheet instead of a short card with half
            // the page white under it, and four still land near the card's own 130-unit shape
            float cardH = (bottom - top - (rowsC - 1) * gap) / rowsC;
            for (int i = 0; i < n; i++) {
                int col = i % cols, row = i / cols;
                float x0 = rtl ? cardsX0 + (cols - 1 - col) * (cardW + gap) : cardsX0 + col * (cardW + gap);
                drawCard(cv, p, m.cards.get(i), x0, top + row * (cardH + gap), cardW, cardH, u, m.wishes);
            }
        }
        // the key first: on a page with no cards the chip colour is the only thing naming a hospital, and the
        // legend under it mixes Arabic with the shift letters, so it is laid out by bidi rather than by the canvas
        colourKey(cv, p, m, W / 2, H - mg - 15 * u, W - 2 * mg, u, 0xFF374151);
        p.setFakeBoldText(false);
        legendRow(cv, p, m.legendLines.length > 0 ? m.legendLines[0] : null, W / 2, H - mg - 3 * u, W - 2 * mg, 8 * u, 0xFF9CA3AF);
        legendRow(cv, p, m.legendLines.length > 1 ? m.legendLines[1] : null, W / 2, H - mg + 8 * u, W - 2 * mg, 8 * u, 0xFF9CA3AF);
    }

    /**
     * The legend drawn one segment at a time, so each code keeps its own run: laying the whole line down at once
     * let bidi reorder the codes against the words between them, which read as nonsense on the page.
     */
    /** Whether a bullet follows the part drawn at position {@code drawn}: never after the last one drawn. */
    static boolean separatorAfter(int drawn, int count) { return drawn < count - 1; }

    private static void legendRow(Canvas cv, Paint p, String[] parts, float cx, float y, float maxW, float size, int ink) {
        if (parts == null || parts.length == 0) return;
        float sep = 9f, total = 0;
        p.setFakeBoldText(false); p.setTextAlign(Paint.Align.LEFT);
        while (true) {
            p.setTextSize(size); total = 0;
            for (int i = 0; i < parts.length; i++) total += p.measureText(parts[i]) + (i < parts.length - 1 ? sep * 2 : 0);
            if (total <= maxW || size <= 4) break;
            size -= 0.5f;
        }
        p.setColor(ink);
        float x = cx - total / 2;
        for (int i = 0; i < parts.length; i++) {
            int idx = Loc.rtl ? parts.length - 1 - i : i;
            cv.drawText(parts[idx], x, y, p);
            x += p.measureText(parts[idx]) + sep;
            // a bullet sits between two parts and never after the last one: the condition read the part's own index
            // in the row, so in English - where the row runs in the same order it is drawn - the last part got one
            // too (the fourth review, item 2)
            if (separatorAfter(i, parts.length)) { cv.drawText("•", x, y, p); x += sep; }
        }
        p.setTextAlign(Paint.Align.CENTER);
    }

    /** One colour square and the hospital's own name, in reading order, shrunk until the row fits. */
    private static void colourKey(Canvas cv, Paint p, Model m, float cx, float y, float maxW, float u, int ink) {
        int n = m.cards.size();
        if (n == 0) return;
        float sw = 7 * u, pad = 3 * u, gap = 10 * u, size = 8 * u;
        p.setFakeBoldText(false);
        float total = 0;
        while (true) {
            p.setTextSize(size);
            total = 0;
            for (int i = 0; i < n; i++) total += sw + pad + p.measureText(nm(m.cards.get(i).name)) + (i < n - 1 ? gap : 0);
            if (total <= maxW || size <= 4.5f) break;
            size -= 0.5f;
        }
        p.setTextSize(size);
        float x = cx - total / 2;
        for (int i = 0; i < n; i++) {
            Card c = m.cards.get(Loc.rtl ? n - 1 - i : i);
            p.setStyle(Paint.Style.FILL); p.setColor(c.color);
            cv.drawRoundRect(new RectF(x, y - sw + 1.5f * u, x + sw, y + 1.5f * u), 2 * u, 2 * u, p);
            x += sw + pad;
            p.setColor(ink); p.setTextAlign(Paint.Align.LEFT);
            cv.drawText(nm(c.name), x, y, p);
            x += p.measureText(nm(c.name)) + gap;
        }
        p.setTextAlign(Paint.Align.CENTER);
    }

    private static String nm(String s) { return s == null ? "" : s; }

    /** Two letters of the hospital's short name, for the tag inside a chip: a tag is a name, never a symbol. */
    static String tag(String shortName) {
        if (shortName == null) return "";
        String t = shortName.trim();
        // «الجوي» tags as «جو»: the article is not a name, and «ال» would tag half his hospitals the same
        if (t.length() > 3 && t.startsWith("\u0627\u0644")) t = t.substring(2);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < t.length() && b.length() < 2; i++) {
            char c = t.charAt(i);
            if (c == ' ' || c == '\u00A0') continue;
            b.append(c);
        }
        return b.length() > 0 ? b.toString() : (t.isEmpty() ? "" : t.substring(0, 1));
    }

    /**
     * The tag a shared image carries: the hospital's own short name («صيدناوي», «الجوي»), because a picture he
     * forwards has room for a name and two letters do not say which hospital it is. The two-letter form stays for
     * the tight places.
     */
    static String shortTag(String shortName) {
        if (shortName == null) return "";
        String t = shortName.trim();
        int sp = t.indexOf(' ');
        String first = sp > 0 ? t.substring(0, sp) : t;
        return first.isEmpty() ? t : first;
    }

    /** A line that mixes Arabic with the shift letters and clock times: the canvas does no bidi, so lay it out. */
    private static void textBidi(Canvas cv, Paint p, String t, float cx, float cy, float maxW, float size, int ink) {
        if (t == null || t.length() == 0) return;
        android.text.TextPaint tp = new android.text.TextPaint(p);
        tp.setColor(ink); tp.setTextAlign(Paint.Align.LEFT);
        tp.setTextSize(size);
        while (tp.measureText(t) > maxW && size > 4) { size -= 0.5f; tp.setTextSize(size); }
        android.text.StaticLayout sl = android.text.StaticLayout.Builder
                .obtain(t, 0, t.length(), tp, (int) Math.ceil(maxW))
                .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(Loc.rtl ? android.text.TextDirectionHeuristics.RTL : android.text.TextDirectionHeuristics.LTR)
                .setIncludePad(false).build();
        cv.save();
        cv.translate(cx - maxW / 2, cy - sl.getHeight() / 2);
        sl.draw(cv);
        cv.restore();
    }

    /** A 1080 by 1920 story. Nothing is drawn in the top or the bottom 250 px. */
    static void story(Canvas cv, Model m, int[] pal) {
        final float W = 1080, H = 1920;
        int bg = pick(pal, 0, 0xFFFFFFFF), ink = pick(pal, 1, 0xFF101828);
        m.bg = bg;
        cv.drawColor(bg);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(true); p.setColor(ink);
        text(cv, p, m.title, W / 2, 330, 960, 60);
        p.setFakeBoldText(false); p.setColor(mix(ink, 0.4f));
        text(cv, p, m.sub, W / 2, 400, 960, 34);
        // the band between the two 250 px margins
        // out-of-period cells take a shade of the page's own surface, not a near-white fill on a dark story
        calendar(cv, p, m, 40, 460, W - 80, 1140, 2f, Loc.rtl, ink, mix(ink, 0.7f), mix(bg, 0.06f));
        p.setFakeBoldText(false);
        colourKey(cv, p, m, W / 2, 1650, W - 160, 2f, mix(ink, 0.35f));
    }

    private static void calendar(Canvas cv, Paint p, Model m, float x0, float y0, float w, float h, float u,
                                 boolean rtl, int ink, int line, int offFill) {
        int rows = Math.max(5, (m.days.size() + 6) / 7);
        float hdrH = 16 * u, cellW = w / 7, cellH = (h - hdrH) / rows;
        p.setStyle(Paint.Style.FILL);
        for (int col = 0; col < 7; col++) {
            float cx0 = rtl ? x0 + w - (col + 1) * cellW : x0 + col * cellW;
            p.setFakeBoldText(true); p.setColor(ink);
            p.setTextAlign(Paint.Align.CENTER);
            text(cv, p, UiKit.DAYS[col], cx0 + cellW / 2, y0 + hdrH / 2, cellW * 0.9f, 9 * u);
        }
        for (int i = 0; i < m.days.size(); i++) {
            Day d = m.days.get(i);
            int row = i / 7, col = i % 7;
            float cx0 = rtl ? x0 + w - (col + 1) * cellW : x0 + col * cellW;
            float cy0 = y0 + hdrH + row * cellH;
            float cx1 = cx0 + cellW, cy1 = cy0 + cellH;
            if (!d.inPeriod) {
                p.setStyle(Paint.Style.FILL); p.setColor(offFill);
                cv.drawRect(cx0, cy0, cx1, cy1, p);
                continue;
            }
            p.setStyle(Paint.Style.FILL); p.setFakeBoldText(false); p.setColor(ink);
            p.setTextAlign(rtl ? Paint.Align.RIGHT : Paint.Align.LEFT);
            float nx = rtl ? cx1 - 4 * u : cx0 + 4 * u;
            text(cv, p, DataLayer.unitNum(d.dom), nx, cy0 + 9 * u, cellW * 0.4f, 9 * u);
            p.setTextAlign(Paint.Align.CENTER);
            int n = d.shifts.size();
            if (n == 0) continue;
            float top = cy0 + 14 * u, area = cy1 - 3 * u - top;
            float chipH = (area - (n - 1) * 2 * u) / n;
            for (int j = 0; j < n; j++) {
                float ty = top + j * (chipH + 2 * u);
                chip(cv, p, cx0 + 3 * u, ty, cx1 - 3 * u, ty + chipH, d.shifts.get(j), m, u, d.future, ink);
            }
        }
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.6f * u); p.setColor(line);
        for (int r = 0; r <= rows; r++) cv.drawLine(x0, y0 + hdrH + r * cellH, x0 + w, y0 + hdrH + r * cellH, p);
        for (int c = 0; c <= 7; c++) cv.drawLine(x0 + c * cellW, y0, x0 + c * cellW, y0 + h, p);
        p.setStyle(Paint.Style.FILL);
    }

    /** One shift. Leave and absence are white and dashed; a future shift is a pale fill with a border. */
    private static void chip(Canvas cv, Paint p, float x0, float y0, float x1, float y1, int[] s, Model m, float u,
                             boolean future, int ink) {
        int k = s[0], h = s.length > 1 ? s[1] : -1, st = s.length > 2 ? s[2] : 0;
        boolean leave = ShiftStore.isLeave(st), absent = ShiftStore.isAbsent(st);
        RectF rf = new RectF(x0, y0, x1, y1);
        float r = 3 * u;
        p.setTextAlign(Paint.Align.CENTER);
        if (ShiftStore.off(k) || leave || absent) {
            // the status word leads and the shift letter follows it, so «إجازة D» never reads as a shift called
            // «إجازة»; a plain day off says its word and nothing else, in the app's language («راحة», not «Off»)
            String word = absent ? Loc.s(R.string.out_absent) : leave ? Loc.s(R.string.out_leave) : Loc.s(R.string.word_off);
            String label = ShiftStore.off(k) && !leave && !absent ? word
                    : ShiftStore.off(k) ? word : word + " " + UiKit.KIND_NAME[k];
            p.setStyle(Paint.Style.FILL); p.setColor(m.bg);
            cv.drawRoundRect(rf, r, r, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.9f * u); p.setColor(mix(ink, 0.55f));
            p.setPathEffect(new DashPathEffect(new float[]{3 * u, 2 * u}, 0));
            cv.drawRoundRect(rf, r, r, p);
            p.setPathEffect(null);
            p.setStyle(Paint.Style.FILL); p.setFakeBoldText(false); p.setColor(mix(ink, 0.25f));
            text(cv, p, label, (x0 + x1) / 2, (y0 + y1) / 2, x1 - x0 - 4 * u, Math.min(11 * u, (y1 - y0) * 0.6f));
            return;
        }
        int hc = h >= 0 && h < m.hospColor.length ? m.hospColor[h] : 0xFF9CA3AF;
        String mark = h >= 0 && h < m.hospShort.length ? shortTag(m.hospShort[h]) : "";
        String label = UiKit.KIND_NAME[k] + (mark.isEmpty() ? "" : " " + mark);
        p.setStyle(Paint.Style.FILL);
        // one palette for the whole month: a day still ahead keeps its hospital's full colour on a page he shares.
        // The screen dims what has not happened yet; a month graphic with two strengths of the same colour reads as
        // two different months.
        p.setColor(hc);
        cv.drawRoundRect(rf, r, r, p);
        int ink2 = UiKit.inkOnSolid(hc);
        p.setStyle(Paint.Style.FILL); p.setFakeBoldText(true); p.setColor(ink2);
        text(cv, p, label, (x0 + x1) / 2, (y0 + y1) / 2, x1 - x0 - 4 * u, Math.min(13 * u, (y1 - y0) * 0.6f));
    }

    /**
     * The card's name with its work type as a small tag beside it. The name gives up width to the tag rather than
     * running under it, and the pair stays centred as one line, so a long name and a tag always fit the card.
     */
    private static void nameWithTag(Canvas cv, Paint p, Card c, float cx, float cy, float cw, float u) {
        String name = c.name == null ? "" : c.name, tag = c.type == null ? "" : c.type;
        float tagSize = 7f * u, nameSize = 12 * u;
        p.setTextSize(tagSize);
        float tagW = p.measureText(tag) + 10 * u, tagH = tagSize + 5 * u;
        float avail = Math.max(cw * 0.5f, cw - tagW - 5 * u);
        p.setTextSize(nameSize);
        while (p.measureText(name) > avail && nameSize > 4) { nameSize -= 0.5f; p.setTextSize(nameSize); }
        float nameW = p.measureText(name), gap = 4 * u, total = nameW + gap + tagW;
        // the name first and the tag after it in the reading direction, the pair centred on the card
        float nx = Loc.rtl ? cx + total / 2 - nameW : cx - total / 2;
        float tx = Loc.rtl ? nx - gap - tagW : nx + nameW + gap;
        p.setTextAlign(Paint.Align.LEFT); p.setTextSize(nameSize);
        p.setFakeBoldText(true); p.setColor(0xFF374151);
        cv.drawText(name, nx, cy + nameSize * 0.35f, p);
        RectF tr = new RectF(tx, cy - tagH / 2, tx + tagW, cy + tagH / 2);
        p.setStyle(Paint.Style.FILL); p.setColor(mix(c.color, 0.78f));
        cv.drawRoundRect(tr, 3 * u, 3 * u, p);
        p.setTextAlign(Paint.Align.CENTER); p.setTextSize(tagSize); p.setColor(deep(c.color));
        cv.drawText(tag, tr.centerX(), cy + tagSize * 0.35f, p);
        p.setTextAlign(Paint.Align.CENTER);
    }

    private static void drawCard(Canvas cv, Paint p, Card c, float x0, float y0, float w, float h, float u, boolean wishes) {
        float x1 = x0 + w;
        RectF rf = new RectF(x0, y0, x1, y0 + h);
        p.setStyle(Paint.Style.FILL); p.setColor(mix(c.color, 0.88f));
        cv.drawRoundRect(rf, 8 * u, 8 * u, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1 * u); p.setColor(deep(c.color));
        cv.drawRoundRect(rf, 8 * u, 8 * u, p);
        p.setStyle(Paint.Style.FILL);
        Attendance at = c.at;
        float cx = (x0 + x1) / 2, cw = w - 10 * u;
        // a taller row spreads its lines over its own height instead of stacking them at the top and leaving the
        // rest empty; a 130-unit row keeps the shape it always had
        // every anchor is worked out in units and multiplied by u once, so a tall row spreads its lines over its own
        // height instead of stacking them at the top and leaving the rest empty
        float hu = h / u;
        float k = Math.max(0.6f, hu / 130f);
        float ks = Math.min(k, 1.5f);
        float t = Math.min(1f, Math.max(0f, (k - 1f) / 1.5f));
        // a full-height row is not the short card with its lines spread thin: the number becomes the card's hero, the
        // name is sized with it, and the divider and the attended line stay at the bottom with real padding under them
        float yName = y0 + lerp(16 * k, hu * 0.10f, t) * u;
        float yBig = y0 + lerp(44 * k, hu * 0.46f, t) * u;
        float yCov = y0 + lerp(62 * k, hu * 0.72f, t) * u;
        float yRule = y0 + lerp(74 * k, hu * 0.80f, t) * u;
        float yAtt = y0 + lerp(92 * k, hu * 0.91f, t) * u;
        float nameSize = lerp(12 * u * ks, hu * 0.055f * u, t);
        // the number is the hero of a tall row, and the card's own width is its only ceiling: the drawing shrinks it
        // to fit, so a long pair like «١٠ من ١٧» still lands inside the card
        float bigSize = lerp(24 * u * ks, Math.min(cw * 0.52f, hu * 0.20f * u), t);
        float covSize = lerp(9.5f * u * ks, hu * 0.035f * u, t);
        float attSize = lerp(10.5f * u * ks, hu * 0.040f * u, t);
        p.setTextAlign(Paint.Align.CENTER);
        p.setFakeBoldText(true); p.setColor(0xFF374151);
        if (c.type == null) text(cv, p, c.name, cx, yName, cw, nameSize);
        else nameWithTag(cv, p, c, cx, yName, cw, u * ks);
        // roster against the target as one big figure, in the app's own «من»: a bare slash between Arabic-Indic
        // digits is laid out either way round, so the card could read target-over-roster. With no target there is
        // no «من», only the roster, and nothing at all when there is no roster either: the words below say why
        String big = at.target.isSet() ? Loc.f(R.string.stat_of, DataLayer.unitNum(at.roster), DataLayer.unitNum(at.target.value()))
                : at.roster > 0 ? DataLayer.unitNum(at.roster) : "—";
        p.setColor(0xFF111827);
        text(cv, p, big, cx, yBig, cw, bigSize);
        p.setFakeBoldText(false);
        // the coverage line carries its own sign and words, so it never relies on colour alone
        p.setColor(!at.target.isSet() ? 0xFF6B7280 : at.coverage() >= 0 ? 0xFF2F6B47 : 0xFFA3262A);
        // one line for a hospital with nothing in the roster: the attended-of-total line below the divider says it
        String cov = DataLayer.coverageLineOnPage(at);
        if (cov != null) text(cv, p, cov, cx, yCov, cw, covSize);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(0.8f * u); p.setColor(0xFF9CA3AF);
        p.setPathEffect(new DashPathEffect(new float[]{4 * u, 3 * u}, 0));
        cv.drawLine(x0 + 10 * u, yRule, x1 - 10 * u, yRule, p);
        p.setPathEffect(null);
        p.setStyle(Paint.Style.FILL);
        if (!wishes) {
            p.setFakeBoldText(true); p.setColor(0xFF111827);
            text(cv, p, DataLayer.attendedLineOnPage(at), cx, yAtt, cw, attSize);
        }
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private static String mark(String name) {
        if (name == null) return "";
        String t = name.trim();
        if (t.isEmpty()) return "";
        String[] parts = t.split("\\s+");
        String last = parts[parts.length - 1];
        return last.substring(0, Character.charCount(last.codePointAt(0)));
    }

    private static int pick(int[] pal, int i, int def) { return pal != null && pal.length > i ? pal[i] : def; }

    /** Draws text centred on cx, shrinking until it fits maxW, with Latin digits as the page prints them. */
    private static void text(Canvas cv, Paint p, String t, float cx, float cy, float maxW, float size) {
        String s = t == null ? "" : t;
        p.setTextSize(size);
        while (p.measureText(s) > maxW && size > 4) { size -= 0.5f; p.setTextSize(size); }
        cv.drawText(s, cx, cy + size * 0.35f, p);
    }

    private static int mix(int c, float t) {
        return Color.rgb((int) (Color.red(c) * (1 - t) + 255 * t), (int) (Color.green(c) * (1 - t) + 255 * t),
                (int) (Color.blue(c) * (1 - t) + 255 * t));
    }

    private static int deep(int c) {
        return Color.rgb((int) (Color.red(c) * 0.72), (int) (Color.green(c) * 0.72), (int) (Color.blue(c) * 0.72));
    }
}
