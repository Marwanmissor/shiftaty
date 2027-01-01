package com.marwan.shifts;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.ImageView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

abstract class DataLayer extends UiKit {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    static UiKit.Skin sk() { return UiKit.skin(); }
    SharedPreferences sp;
    LinearLayout root;
    AuroraView aurora;
    Extras ex;
    Quick qk;
    int periodOffset = 0;
    // ---------- data ----------
    static final int[] PALETTE = {0xFF6FA8DC, 0xFFC27BA0, 0xFF6AA84F, 0xFFE0A13A, 0xFF8E7CC3, 0xFFD9625E, 0xFFE69138, 0xFFA2B84A, 0xFF5B8DEF, 0xFF45A89A};
    List<Integer> hidsC = null;
    /**
     * The hospitals of the roster in front of him: every screen, count and editor reads this list, so switching
     * rosters can never mix one roster's shifts or numbers into another's (item 8). A hospital belongs to exactly
     * one roster; a shift belongs to the roster of its hospital.
     */
    List<Integer> hids() {
        if (hidsC != null) return hidsC;
        List<Integer> r = new ArrayList<>();
        int ro = activeRoster();
        for (int h : allHids()) if (inRoster(h, ro)) r.add(h);
        hidsC = r;
        return r;
    }
    /** Every hospital on the phone, in every roster: for storage, migrations, reminders and backups. */
    List<Integer> allHids() { return allHids(sp); }
    /**
     * The hospitals of the roster on screen, as a mask, for a caller that has the preferences but no screen: the
     * home-screen widget draws one roster, never every hospital on the phone.
     */
    static boolean[] onScreenMask(SharedPreferences sp) {
        boolean[] m = new boolean[ShiftStore.MAX_IDS];
        boolean any = false;
        // a roster whose last hospital was deleted is gone, and the app falls back to the first: so does the widget
        for (int ro : new int[]{sp.getInt("roster", 1), 1}) {
            for (int h : allHids(sp)) if (inRoster(sp, h, ro)) { m[h] = true; any = true; }
            if (any) break;
        }
        return m;
    }
    static List<Integer> allHids(SharedPreferences sp) {
        List<Integer> r = new ArrayList<>();
        for (String x : sp.getString("hids", "").split(","))
            if (x.length() == 1 && ShiftStore.idOf(x.charAt(0)) >= 0 && !r.contains(ShiftStore.idOf(x.charAt(0)))) r.add(ShiftStore.idOf(x.charAt(0)));
        // no fallback record: an install with no hospital is a real state now, and inventing record 0 here is what
        // put "Hospital 1" in front of a man who had never entered one. Every caller answers the empty list itself.
        return r;
    }
    /** Hospitals a roster may hold (the owner's decision, item 6). It is about hospitals, never about the target. */
    static final int MAX_PER_ROSTER = 4;
    /** Hospital records the storage can name, across every roster: one id character per shift entry. */
    static final int MAX_IDS = ShiftStore.MAX_IDS;
    /**
     * How many rosters he may keep (his voice note, 24 December: pick three and keep it in one place). The cap is a
     * constant here so the bar, the list and the add row can never disagree about where the end is.
     */
    static final int MAX_ROSTERS = 3;
    /**
     * The rosters a hospital is in, in order. A hospital is defined once and a roster selects it, so the same hospital
     * can be in more than one roster: the record, its name, its colour, its unit and its days stay one thing.
     * Installs from before this carry a single number in hr{h}; that is read as a membership of one.
     */
    List<Integer> rostersOf(int h) { return rostersOf(sp, h); }
    static List<Integer> rostersOf(SharedPreferences sp, int h) {
        List<Integer> out = new ArrayList<>();
        for (String x : sp.getString("hrs" + h, "").split(",")) {
            if (x.length() == 0) continue;
            int r;
            try { r = Integer.parseInt(x.trim()); } catch (Exception e) { continue; }
            if (r >= 1 && !out.contains(r)) out.add(r);
        }
        if (out.isEmpty()) out.add(Math.max(1, sp.getInt("hr" + h, 1)));
        return out;
    }
    /** Whether two hospitals are in at least one roster together: that is what makes their names clash. */
    boolean sharesRoster(int x, int y) {
        for (int r : rostersOf(y)) if (inRoster(x, r)) return true;
        return false;
    }
    /** Whether this hospital is in that roster. */
    boolean inRoster(int h, int r) { return inRoster(sp, h, r); }
    static boolean inRoster(SharedPreferences sp, int h, int r) { return rostersOf(sp, h).contains(r); }
    /** Writes the rosters a hospital belongs to, and keeps hr{h} at the first of them for anything older reading it. */
    static void setRosters(SharedPreferences.Editor e, int h, List<Integer> rs) {
        StringBuilder b = new StringBuilder();
        for (int r : rs) { if (b.length() > 0) b.append(','); b.append(r); }
        e.putString("hrs" + h, b.toString());
        e.putInt("hr" + h, rs.isEmpty() ? 1 : rs.get(0));
    }
    /** The first roster a hospital is in; every hospital of an install older than Beta 1 is in «روستر ١». */
    int rosterOf(int h) { List<Integer> r = rostersOf(h); return r.isEmpty() ? 1 : r.get(0); }
    int activeRoster() {
        int r = sp.getInt("roster", 1);
        return rosters().contains(r) ? r : 1;
    }
    /** The rosters that exist, in order: every roster that has a hospital, and always the first. */
    List<Integer> rosters() {
        java.util.TreeSet<Integer> s = new java.util.TreeSet<>();
        s.add(1);
        for (int h : allHids()) s.addAll(rostersOf(h));
        return new ArrayList<>(s);
    }
    /**
     * The highest roster number this install has ever used, not only the ones still holding a hospital: emptying a
     * roster dropped it from rosters(), so the next new roster took its number and inherited its name.
     */
    int maxRosterUsed() {
        int max = 1;
        for (int r : rosters()) max = Math.max(max, r);
        for (java.util.Map.Entry<String, ?> en : sp.getAll().entrySet()) {
            String k = en.getKey();
            try {
                if (k.matches("rn\\d{1,2}")) max = Math.max(max, Integer.parseInt(k.substring(2)));
                if (k.matches("hr\\d{1,2}") && en.getValue() instanceof Integer) max = Math.max(max, (Integer) en.getValue());
                // a hospital that sits in more than one roster is named by hrs, not by hr: the roster it was added
                // to could take the number of one that was already used (the fourth review, item 3)
                if (k.matches("hrs\\d{1,2}") && en.getValue() instanceof String)
                    for (String t : ((String) en.getValue()).split(","))
                        try { max = Math.max(max, Integer.parseInt(t.trim())); } catch (Exception ignored) { }
            } catch (Throwable ignored) { }
        }
        return max;
    }

    String rosterName(int r) {
        String n = sp.getString("rn" + r, "").trim();
        return n.length() > 0 ? n : Loc.f(R.string.roster_n, ar(r));
    }
    /** Shows another roster. Nothing is written but the choice: every number is read again from its hospitals. */
    void switchRoster(int r) {
        sp.edit().putInt("roster", r).apply();
        hidsC = null;
        bumpVersion();
    }
    /** The lowest free hospital record, or -1 when all 36 are in use. */
    int freeHid() {
        List<Integer> all = allHids();
        for (int i = 0; i < MAX_IDS; i++) if (!all.contains(i)) return i;
        return -1;
    }
    /** Writes the full list of hospital records, every roster's, in the order given. */
    void putHids(SharedPreferences.Editor e, List<Integer> all) {
        StringBuilder sb = new StringBuilder();
        for (int h : all) { if (sb.length() > 0) sb.append(','); sb.append(ShiftStore.idChar(h)); }
        e.putString("hids", sb.toString());
    }
    /**
     * The name for the phone's language. In English: what he typed in the English field, else the ordinary
     * words translated and the rest spelled phonetically, else the Arabic name itself rather than blank.
     */
    String hospName(int i) { return recordName(getResources(), sp, i); }
    String hospNameBase(int i) { return baseName(getResources(), sp, i); }

    /**
     * The name of one record wherever it is read: a screen, a reminder, the widget or an export. A work track is its
     * hospital's name, then the separator, then its own name, and the hospital's name is never repeated: the second
     * track used to read «مستشفى النور · تكليف · تعاقد», and the widget and the reminders had no track rule at all,
     * so a track there was «مستشفى ٦». One rule, in one place, so no two surfaces can disagree about a name.
     */
    static String recordName(Resources res, SharedPreferences sp, int i) {
        int p = parentOf(sp, i);
        if (p != i) return baseName(res, sp, p) + " \u00B7 " + trackName(sp, i);
        if (trackOf(sp, i) >= 0) return baseName(res, sp, i) + " \u00B7 " + trackName(sp, i);
        return baseName(res, sp, i);
    }

    /** The name he typed for a hospital, with no track after it. */
    static String baseName(Resources res, SharedPreferences sp, int i) {
        String a = sp.getString("h" + i, "").trim(), e = sp.getString("he" + i, "").trim();
        if (Loc.en) {
            if (e.length() > 0) return e;
            String auto = HospName.en(res, a);
            if (auto.length() > 0) return auto;
            return a.length() > 0 ? a : Loc.s(R.string.s18) + MainActivity.ar(i + 1);
        }
        return a.length() > 0 ? a : (e.length() > 0 ? e : Loc.s(R.string.s18) + MainActivity.ar(i + 1));
    }
    /**
     * The name cut to what tells one hospital from another: the words every hospital shares (hospital,
     * specialized, general) are dropped and at most two words are kept, so the split line stays one line.
     * Falls back to the whole name when nothing would be left.
     */
    String hospNameShort(int i) {
        int p = parentOf(i);
        // a record of a two-track hospital is shortened to the hospital, then named by its own track, so the two
        // tracks of one hospital never read the same: both used to come out «النور ·»
        boolean track = p != i || trackOf(i) >= 0;
        String base = shortOf(hospNameBase(track ? p : i));
        return track ? base + " \u00B7 " + trackName(i) : base;
    }

    /** A name cut to the words that tell one hospital from another: the kind words dropped, two words kept. */
    private static String shortOf(String full) {
        String f = full.trim();
        StringBuilder sb = new StringBuilder();
        int keep = 0;
        boolean letter = false;
        for (String w : full.split("\\s+")) {
            if (w.length() == 0 || SHARED_NAME_WORDS.contains(w.toLowerCase(java.util.Locale.ROOT))) continue;
            if (keep == 2) break;
            if (sb.length() > 0) sb.append(' ');
            sb.append(w);
            keep++;
            for (int j = 0; j < w.length(); j++) if (Character.isLetter(w.charAt(j))) letter = true;
        }
        // a default name («مستشفى ١») keeps only its number: a bare digit names nothing, so the full name stays
        return sb.length() == 0 || !letter ? full : sb.toString();
    }

    /** The words that name a kind of place rather than a place: dropped before a name is shortened. */
    private static final java.util.List<String> SHARED_NAME_WORDS = java.util.Arrays.asList(
            "hospital", "hospitals", "specialized", "specialised", "general", "center", "centre", "clinic",
            "medical", "مستشفى", "المستشفى", "التخصصي", "العام");

    String hospNameAr(int i) { return sp.getString("h" + i, ""); }
    String hospNameEn(int i) { return sp.getString("he" + i, ""); }
    /** v4.2.2 shipped two prefilled English names; he does not want any fixed names, so clear exactly those. */
    void cleanSeededEnglishNames() {
        if (sp.getBoolean("clean_en", false)) return;
        SharedPreferences.Editor e = sp.edit();
        for (int i = 0; i < MAX_IDS; i++) {
            String v = sp.getString("he" + i, "");
            if (v.equals("Sednaoui Hospital") || v.equals("Air Force Specialized Hospital")) e.remove("he" + i);
        }
        e.putBoolean("clean_en", true).apply();
    }
    /** The key of a day that is delta days away from this one. */
    String dayShift(String k, int delta) {
        String[] p = k.split("-");
        Calendar c = Calendar.getInstance();
        c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 12, 0, 0);
        c.add(Calendar.DAY_OF_MONTH, delta);
        return key(c);
    }

    /** True when two shifts on this day (or one running in from the night before) overlap in real time. */
    /**
     * One warning on a day: two shifts that overlap, or two at different hospitals with less than the travel gap
     * between them. It carries who and how long, because "there is a clash on the 14th" tells him nothing he can act
     * on: the two hospitals' names and the minutes are what he needs.
     */
    static final class Clash {
        final int hidA, hidB, kindA, kindB;
        final int overlap;   // minutes the two shifts share; 0 when they do not
        final int gap;       // minutes between one ending and the other starting; 0 when they overlap
        /** The day each of the two shifts belongs to: a night that started yesterday is yesterday's, not today's. */
        final String dayA, dayB;
        Clash(int hidA, int hidB, int kindA, int kindB, int overlap, int gap) {
            this(hidA, hidB, kindA, kindB, overlap, gap, null, null);
        }
        Clash(int hidA, int hidB, int kindA, int kindB, int overlap, int gap, String dayA, String dayB) {
            this.hidA = hidA; this.hidB = hidB; this.kindA = kindA; this.kindB = kindB;
            this.overlap = overlap; this.gap = gap;
            this.dayA = dayA; this.dayB = dayB;
        }
        boolean overlaps() { return overlap > 0; }
    }

    /** The least time he can have between two hospitals, in minutes: under it the two shifts are a warning. */
    int travelGap() {
        int v = sp.getInt("travelgap", 45);
        return v < 0 ? 0 : Math.min(v, 240);
    }

    /**
     * How long before a shift his alert fires, in minutes, or -1 when he has no alert. The two switches of the first
     * builds are gone: an upgrade reads them once, through leadFromSwitches, and from then on this is the setting.
     */
    int leadMin() {
        if (!sp.contains("leadMin")) {
            int m = leadFromSwitches(sp.getBoolean("remindPre", false), sp.getBoolean("remind1h", true));
            sp.edit().putInt("leadMin", m).apply();
            return m;
        }
        return sp.getInt("leadMin", -1);
    }

    /** The most alerts one shift can carry. Three is what he settled on («تلاتة بس كويس»), and the screen says so. */
    static final int MAX_LEADS = 3;

    /**
     * The alerts before a shift, in minutes, longest first. It is a list now, not one value (his words, 22 Dec): he
     * wants twelve hours, then eight, then six, all for the same shift. An install that has never written a list
     * keeps exactly what it had - the one lead if the picker had set one, or the two old switches read once, which is
     * where a phone with both of them on gets its two alerts instead of a line telling him one was removed.
     */
    int[] leadList() { return leadsOf(sp); }

    /**
     * The leads from the prefs alone, for the activity and for a receiver that has no Activity: one reader, so the two
     * can never answer differently. An install that has never written a list keeps what it had - the one lead the
     * picker set, or the two old switches read once - and a fresh install starts at twelve hours (his number, 23 Dec):
     * a phone carrying neither old switch has not answered the question, and the hour it used to get was the app's
     * guess rather than his.
     */
    static int[] leadsOf(SharedPreferences sp) {
        String s = sp.getString("leadList", null);
        if (s != null) return parseLeads(s);
        if (sp.contains("leadMin")) {
            int m = sp.getInt("leadMin", -1);
            return m > 0 ? new int[]{Math.min(m, 24 * 60)} : new int[0];
        }
        int[] m = leadsFromSwitches(sp.getBoolean("remindPre", false), sp.getBoolean("remind1h", true));
        sp.edit().putString("leadList", joinLeads(m)).putInt("leadMin", m.length == 0 ? -1 : m[0]).apply();
        return m;
    }

    /** A list as it is stored: minutes, longest first, at most three, no duplicates, anything unreadable skipped. */
    static int[] parseLeads(String s) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        if (s != null) for (String p : s.split(",")) {
            try {
                int v = Integer.parseInt(p.trim());
                if (v > 0 && v <= 24 * 60 && !out.contains(v)) out.add(v);
            } catch (Exception ignored) { }
        }
        // the three longest are the three kept: capping before the sort kept whichever three happened to be written
        // first, so a fourth short alert pushed out a long one
        java.util.Collections.sort(out, java.util.Collections.reverseOrder());
        while (out.size() > MAX_LEADS) out.remove(out.size() - 1);
        int[] r = new int[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }

    static String joinLeads(int[] list) {
        StringBuilder sb = new StringBuilder();
        if (list != null) for (int m : list) { if (sb.length() > 0) sb.append(','); sb.append(m); }
        return sb.toString();
    }

    /** True when the list is already at its cap: the caller that adds must ask this before it builds anything. */
    static boolean atCap(int[] leads) { return leads != null && leads.length >= MAX_LEADS; }

    /**
     * An alert tapped: one he has is taken away, one he does not have is added while there is room. His voice note of
     * 24 December: a chosen chip that did nothing when he tapped it read as broken. The same rule serves the chip and
     * the × beside the alert, so the two can never disagree.
     */
    static int[] leadsToggled(int[] have, int minutes) {
        if (have == null) have = new int[0];
        if (hasLead(have, minutes)) {
            int n = 0;
            for (int m : have) if (m != minutes) n++;
            int[] out = new int[n];
            int i = 0;
            for (int m : have) if (m != minutes) out[i++] = m;
            return out;
        }
        if (atCap(have) || minutes <= 0) return have;
        int[] out = new int[have.length + 1];
        System.arraycopy(have, 0, out, 0, have.length);
        out[have.length] = Math.min(minutes, 24 * 60);
        return out;
    }

    /**
     * The one way an alert enters the list. The guard is here, on the operation, and not in the screen and not on the
     * way to the data: a fourth that is built in memory and then filtered on save is a fourth that one day reaches the
     * data through some other path. At the cap nothing is built and nothing is written.
     */
    boolean addLead(int minutes) {
        int[] now = leadList();
        if (atCap(now) || minutes <= 0) return false;
        int[] next = new int[now.length + 1];
        System.arraycopy(now, 0, next, 0, now.length);
        next[now.length] = Math.min(minutes, 24 * 60);
        writeLeads(next);
        return true;
    }

    /** Writes the list, longest first, and keeps leadMin equal to the longest so every older reader still agrees. */
    void setLeadList(int[] minutes) { writeLeads(minutes); }

    /**
     * How close two alerts may be before the picker says so: an hour, in his words «فرق لحد ساعة... من ساعة وأقل».
     * One number, in one place, so his next answer changes it once.
     */
    static final int LEAD_NEAR_MIN = 60;

    /** True when this exact alert is already in the list. */
    static boolean hasLead(int[] leads, int minutes) {
        if (leads != null) for (int m : leads) if (m == minutes) return true;
        return false;
    }

    /** True when an alert in the list is within LEAD_NEAR_MIN of this one, without being it. */
    static boolean nearLead(int[] leads, int minutes) {
        if (leads != null) for (int m : leads) {
            int gap = Math.abs(m - minutes);
            if (gap > 0 && gap <= LEAD_NEAR_MIN) return true;
        }
        return false;
    }

    private void writeLeads(int[] minutes) {
        // nothing past the cap is ever written: the input is sorted first so the three kept are the three longest,
        // then cut at the cap, so the string that reaches the prefs can never carry a fourth value
        java.util.List<Integer> in = new java.util.ArrayList<>();
        if (minutes != null) for (int m : minutes) {
            int v = Math.max(1, Math.min(m, 24 * 60));
            if (!in.contains(v)) in.add(v);
        }
        java.util.Collections.sort(in, java.util.Collections.reverseOrder());
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < in.size() && i < MAX_LEADS; i++) {
            if (sb.length() > 0) sb.append(',');
            sb.append(in.get(i));
        }
        int[] list = parseLeads(sb.toString());
        sp.edit().putString("leadList", joinLeads(list)).putInt("leadMin", list.length == 0 ? -1 : list[0]).apply();
    }

    void setLeadMin(int minutes) {
        setLeadList(minutes <= 0 ? new int[0] : new int[]{minutes});
    }

    /** The two old switches as a list: both on is two alerts now, which is the case where nothing disappears. */
    static int[] leadsFromSwitches(boolean twelve, boolean one) {
        if (twelve && one) return new int[]{12 * 60, 60};
        if (twelve) return new int[]{12 * 60};
        if (one) return new int[]{60};
        return new int[0];
    }

    /**
     * What the old pair of switches becomes. The default install had the hour-before on and the twelve-hour off, so
     * an upgrade must not move his alert eleven hours earlier: 12h stays 12h, 1h stays 1h, both on keeps the earlier
     * one he deliberately turned on, and both off means he had no alert and gets none.
     */
    static int leadFromSwitches(boolean twelve, boolean one) {
        if (twelve) return 12 * 60;
        if (one) return 60;
        return -1;
    }

    void setTravelGap(int minutes) {
        sp.edit().putInt("travelgap", Math.max(0, Math.min(minutes, 240))).apply();
    }

    /**
     * Every warning on this day: a pair of shifts that overlap in real time, and a pair at two hospitals with less
     * than the travel gap between them. Only yesterday against today, and only shifts he actually worked: two shifts
     * that overlap each other yesterday are yesterday's business, and a night marked leave or absent occupies no
     * time at all.
     */
    List<Clash> clashesOn(String k) { return clashesFor(k, shiftsOn(dayShift(k, -1)), shiftsOn(k)); }

    /**
     * The same check over a day that is not written yet, with yesterday handed in as well: the preview of a fill has to
     * ask the app's own rule before it writes, or it would either refuse what the app allows or write what the app then
     * warns about.
     *
     * Yesterday is a parameter and not a read, because the read went through {@code pre()}: opened from the wishes tab
     * the check compared a day against yesterday's wishes and missed an actual night already in "d_", and opened from
     * the actual tab it missed two wishes clashing with each other - a night wished on the 2nd and a day wished on the
     * 3rd were both written. The caller knows which layer it is filling; this function does not guess.
     */
    List<Clash> clashesFor(String k, List<int[]> prevDayShifts, List<int[]> dayShifts) {
        List<Clash> out = new ArrayList<>();
        List<int[]> recs = new ArrayList<>();   // {kind, hospital, day offset}
        for (int[] s : prevDayShifts)
            if (!ShiftStore.noWork(s.length > 2 ? s[2] : 0)) recs.add(new int[]{s[0], s[1], -1});
        for (int[] s : dayShifts)
            if (!ShiftStore.noWork(s.length > 2 ? s[2] : 0)) recs.add(new int[]{s[0], s[1], 0});
        int gapLimit = travelGap();
        for (int i = 0; i < recs.size(); i++)
            for (int j = i + 1; j < recs.size(); j++) {
                int[] x = recs.get(i), y = recs.get(j);
                // yesterday's own business: two shifts that overlapped yesterday are not today's warning
                if (x[2] == -1 && y[2] == -1) continue;
                int shared = 0, nearest = Integer.MAX_VALUE;
                for (long[] p : ShiftTimes.spans(x[0], x[2]))
                    for (long[] q : ShiftTimes.spans(y[0], y[2])) {
                        long o = Math.min(p[1], q[1]) - Math.max(p[0], q[0]);
                        if (o > 0) shared += (int) o;
                        else {
                            // zero counts: one shift ending at 20:00 and another starting at 20:00 in a second
                            // hospital is not a gap he can travel in
                            long g = q[0] >= p[1] ? q[0] - p[1] : p[0] - q[1];
                            if (g >= 0 && g < nearest) nearest = (int) g;
                        }
                    }
                String dayX = x[2] == -1 ? dayShift(k, -1) : k, dayY = y[2] == -1 ? dayShift(k, -1) : k;
                if (shared > 0) out.add(new Clash(x[1], y[1], x[0], y[0], shared, 0, dayX, dayY));
                // a second track is the same building: two tracks of one hospital are not a journey between
                // hospitals, and the track's own record id read as a different place (the sealed plan item on
                // clashesOn)
                else if (parentOf(x[1]) != parentOf(y[1]) && nearest != Integer.MAX_VALUE && nearest < gapLimit)
                    out.add(new Clash(x[1], y[1], x[0], y[0], 0, nearest, dayX, dayY));
            }
        return out;
    }

    boolean clashOn(String k) { return !clashesOn(k).isEmpty(); }

    /**
     * The two switches on the alerts page were wired to each other's key: "12 hours before a shift" wrote the key
     * the 8 PM reminder reads, and "tomorrow's shift reminder at 8 PM" wrote the twelve-hour one. The keys keep
     * their meanings and the switches now point at the right ones, so a stored value moves to the switch whose
     * label he read. Both default to off, so an install that never touched them comes out unchanged.
     */
    void swapRemindKeys() {
        if (sp.getBoolean("remindKeysFixed", false)) return;
        boolean eight = sp.getBoolean("remind", false), twelve = sp.getBoolean("remindPre", false);
        sp.edit().putBoolean("remind", twelve).putBoolean("remindPre", eight).putBoolean("remindKeysFixed", true).apply();
    }

    void migrate() {
        if (sp.contains("hids")) return;
        SharedPreferences.Editor e = sp.edit();
        // A fresh install starts with no hospital at all: he may work at one government hospital only, and a
        // hospital he did not enter is a hospital the app invented. An install that already holds saved days,
        // notes or hospital names is an upgrade from a version that kept two by default, and those are his data,
        // so they stay exactly as they were.
        boolean hadData = false;
        for (String k : sp.getAll().keySet())
            if (k.startsWith("d_") || k.startsWith("n_") || k.equals("h0") || k.equals("h1")) { hadData = true; break; }
        if (hadData) {
            e.putString("hids", "0,1");
            e.putInt("hc0", PALETTE[0]).putInt("hc1", PALETTE[1]);
        } else {
            e.putString("hids", "");
            // a fresh install starts with the shift alerts ON: this app exists to tell him about a shift, and an
            // install that arrives with them off is the failure he reads as «التنبيهات مش شغالة». A phone that
            // already carries his choice is not touched - only the branch with no hids at all comes through here.
            if (!sp.contains("remind")) e.putBoolean("remind", true);
            // the switches were never crossed on a new install: without this the one-time swap that follows moved the
            // «on» written one line above to the other key, and the 8 PM reminder arrived switched off
            e.putBoolean("remindKeysFixed", true);
            // and with twelve hours before the shift (his number, 23 Dec): the lead is written here, on the one path
            // that knows this is a new install, so an upgrade keeps whatever it had and the default lives in one place
            if (!sp.contains("leadList") && !sp.contains("leadMin")) {
                e.putString("leadList", "720").putInt("leadMin", 720);
            }
        }
        e.apply();
    }
    /**
     * Per-hospital targets used to be saved as a number of shifts (16, 17...); they are hours now (192, 204...).
     * A small old value cannot be a real number of hours, so it is converted once. Runs again after a restore.
     * 4.4.2 dropped the one combined target: a hospital that has never had a target of its own starts from the
     * old combined number instead of losing it. The old key is left alone, so an older backup still restores.
     */
    /** The hospital a per-hospital target key belongs to, or -1 when the key carries none. */
    static int hidOfTargetKey(String k) {
        int i = k.startsWith("htl_") ? 4 : k.startsWith("ht_") ? 3 : -1;
        if (i < 0 || i >= k.length()) return -1;
        int n = 0, digits = 0;
        while (i < k.length() && Character.isDigit(k.charAt(i))) { n = n * 10 + (k.charAt(i) - '0'); i++; digits++; }
        return digits == 0 || n >= MAX_IDS ? -1 : n;
    }

    void migrateTargets(boolean force) {
        if (!force && sp.getBoolean("ht_hours", false)) return;
        SharedPreferences.Editor e = sp.edit();
        for (java.util.Map.Entry<String, ?> en : sp.getAll().entrySet()) {
            String k = en.getKey();
            if ((k.startsWith("ht_") || k.startsWith("htl_")) && en.getValue() instanceof Integer) {
                int v = (Integer) en.getValue();
                // at the unit of the hospital the key belongs to: an old target of five shifts is 60 hours at a
                // twelve-hour hospital and 120 at a twenty-four-hour one, and a flat twelve halved the second
                int unit = unitOf(hidOfTargetKey(k));
                if (ShiftStore.targetHours(v, unit) != v) e.putInt(k, ShiftStore.targetHours(v, unit));
            }
        }
        if (sp.contains("target")) {
            int old = sp.getInt("target", 0);
            // the one combined target is handed to each hospital at that hospital's own unit
            if (old > 0) for (int h : allHids()) if (!sp.contains("htl_" + h)) e.putInt("htl_" + h, ShiftStore.targetHours(old, unitOf(h)));
        }
        e.putBoolean("ht_hours", true).apply();
    }
    /**
     * Earnings rates are per shift only (decision 9). An older install, or an older backup, may hold rates per hour
     * (rateMode 0, the default it never wrote): each becomes the rate for one shift at that hospital, the hourly
     * rate times its unit, so every amount on screen is the same as before. The general rate becomes a twelve hour
     * shift's, and every hospital that leaned on it gets its own, so none of them moves.
     */
    void migrateRates() {
        if (sp.getInt("rateMode", 0) == 1) return;
        SharedPreferences.Editor e = sp.edit();
        double general = rateOf(sp.getString("rate", ""));
        for (int h : allHids()) {
            double r = rateOf(sp.getString("rate_" + h, ""));
            if (r <= 0) r = general;
            if (r > 0) e.putString("rate_" + h, Extras.trim(r * unitOf(h)));
        }
        if (general > 0) e.putString("rate", Extras.trim(general * UNIT_H));
        e.putInt("rateMode", 1).apply();
    }
    static double rateOf(String v) { try { return Double.parseDouble(v.trim()); } catch (Exception x) { return 0; } }
    /**
     * The hours one shift unit is worth when a hospital has never chosen: the value the target editor stores.
     * A hospital's unit is what one shift means there, so it is read wherever a count is formed, never assumed.
     */
    static final int UNIT_H = 12;
    /** The three shift lengths a unit can be, in the order the chips show them. */
    static final int[] UNITS = {12, 18, 24};
    /**
     * The shift length one hospital counts its shifts in: 12, 18 or 24, the chip he picked. A stored value that
     * is none of the three reads as the default, so every screen agrees on it instead of each keeping its own guess.
     */
    /**
     * How a hospital pays. It is the hospital's own property, set beside its target, and it decides one thing only:
     * whether the earnings sheet offers it a shift price and counts it in the estimate. A hospital on a monthly
     * salary has no shift price, so a figure built from one would be money that never arrives.
     */
    static final String PAY_SALARY = "s", PAY_SHIFT = "p";
    /**
     * How a hospital pays: a monthly salary, or a price per shift. A hospital he never answered for is on a salary,
     * because the other default would have every new hospital invent earnings it does not have.
     */
    String payType(int h) {
        if (h < 0 || h >= MAX_IDS) return PAY_SALARY;
        int p = parentOf(h);
        String t = sp.getString("htype_" + p, null);
        if (t != null) return PAY_SHIFT.equals(t) ? PAY_SHIFT : PAY_SALARY;
        // no answer yet. A price he had already typed is evidence he is paid per shift: the field did not exist
        // before this version, and calling those hospitals a salary would delete the money he had already entered
        // on the upgrade. The general price counts too - a man who set only «سعر الشيفت» and never opened a
        // hospital's own field had every hospital read as a salary, which emptied his whole estimate.
        if (priceSet("rate_" + p) || priceSet("rate")) {
            // written down the first time it is inferred: an inferred type that is recomputed on every read changes
            // under him the moment he edits a price, and a hospital whose id is reused would come back with a
            // different arrangement than the one he last saw
            sp.edit().putString("htype_" + p, PAY_SHIFT).putString("htypeAuto_" + p, "1").apply();
            return PAY_SHIFT;
        }
        return PAY_SALARY;
    }
    /** True when a price is actually stored under this key: a number above zero, not a blank or a broken value. */
    private boolean priceSet(String key) {
        try {
            return Double.parseDouble(sp.getString(key, "").trim()) > 0;
        } catch (Exception ignored) {
            return false;
        }
    }
    boolean paidPerShift(int h) { return PAY_SHIFT.equals(payType(h)); }
    void setPayType(int h, String type) {
        // an answer he gave is not an inference: the marker that says "this was worked out from a price" goes
        sp.edit().putString("htype_" + parentOf(h), PAY_SHIFT.equals(type) ? PAY_SHIFT : PAY_SALARY)
                .remove("htypeAuto_" + parentOf(h)).apply();
    }
    /**
     * Forgets every pay type that was only ever inferred from a price. He set that axis himself, and a hospital read
     * as per-shift because a number was typed in its price field must not stay per-shift after the number is cleared:
     * the evidence is gone, so it goes back to the salary the old code would have given it.
     */
    void forgetInferredPay() {
        SharedPreferences.Editor ed = sp.edit();
        boolean any = false;
        for (String k : new ArrayList<>(sp.getAll().keySet())) {
            if (!k.startsWith("htypeAuto_")) continue;
            String p = k.substring("htypeAuto_".length());
            ed.remove(k).remove("htype_" + p);
            any = true;
        }
        if (any) ed.apply();
    }

    int unitOf(int h) {
        // a track has no unit of its own: it shares its hospital's (item 7a)
        int u = h >= 0 && h < MAX_IDS ? sp.getInt("htu_" + parentOf(h), UNIT_H) : UNIT_H;
        return u == 18 || u == 24 ? u : UNIT_H;
    }
    /**
     * Hours as the units they are worth at one hospital: a shift contributes its own hours over that hospital's
     * unit. At 12 an X is two units and a six-hour kind is half; at 18 the same X is one and a third.
     */
    static double unitsOf(double hours, int unit) { return unit <= 0 ? 0 : hours / unit; }
    /**
     * The hours a leave entry counts toward the period. A shift taken as leave counts the hours of the shift it
     * replaced, which is its own kind's length. A leave day has no shift to replace, so it counts one shift at
     * that hospital, which is its unit. The rule used to be a flat twelve for both, which over-counted a six-hour
     * shift and under-counted a twenty-four hour one, and disagreed with the hours the same day carried elsewhere.
     */
    int leaveHours(int kind, int hosp) { return ShiftStore.off(kind) ? unitOf(hosp) : KIND_HOURS[kind]; }
    /**
     * A count of shift units as he would read it: 15, 4.5, 1.33. A fraction is never rounded to a half: half a
     * unit is a six-hour shift and a third of one is real at an eighteen-hour hospital, so rounding it away
     * would print a number he cannot reconcile with his own roster.
     */
    static String unitNum(double units) {
        // a count of shifts carries one decimal at most: a half is kept, and a third is rounded to one place
        // rather than truncated, so an eighteen hour unit never prints a hundredth of a shift
        double r = Math.round(units * 10) / 10.0;   // a tie goes up, as in the PDF (C-4)
        String t = Math.abs(r - Math.rint(r)) < 0.001 ? String.valueOf((long) Math.rint(r))
                : String.format(java.util.Locale.US, "%.1f", r);
        // one place writes a figure for him, and it is the one that isolates a decimal: the printed card read
        // «١٢٫٥» as «٥٫١٢» before that rule existed
        return Loc.num(t);
    }
    /** The count a plural word agrees with: a fraction takes the "many" form. */
    /**
     * The word for a count, decided from the same rounded figure the number prints: unitNum shows 23 hours at a
     * 24-hour hospital as «١», so the word must be the one's form, not the many's. Testing the unrounded value let
     * the figure and its word disagree.
     */
    static int unitWord(double units) {
        double r = Math.round(units * 10) / 10.0;
        return Math.abs(r - Math.rint(r)) < 0.001 ? (int) Math.rint(r) : 11;
    }
    /** The same number at one hospital's own unit: the count that hospital's own target is measured in. */
    String duNumAt(double hours, int h) { return unitNum(unitsOf(hours, unitOf(h))); }
    /** The same count with its word, at one hospital's own unit: the form a per-hospital line prints. */
    String duAt(double hours, int h) { return shiftsCount(unitsOf(hours, unitOf(h))); }
    /**
     * A count of shift units with the word agreeing with it, the way Arabic says a count: one and two are the word
     * alone («شيفت», «شيفتين»), three to ten take «شيفتات» («٤ شيفتات»), a fraction or more takes «شيفت»
     * («٤٫٥ شيفت», «٢١ شيفت»). The figure in front of the dual used to print «٢ شيفتتين».
     */
    /** Days with the word agreeing with the count, for the leave note and the countdown. */
    static String daysWord(int n) {
        // one day is said as a word, not as «١ يوم», and the dual already says two, so it takes no digit either:
        // «٢ يومين» was the bug he caught on the Statistics line
        if (Loc.en) return MainActivity.ar(n) + " " + Loc.plural(n, R.string.day_1, R.string.day_2,
                R.string.day_few, R.string.day_many);
        int m = Math.abs(n) % 100;
        if (n == 1) return Loc.s(R.string.s298);
        if (n == 2) return Loc.s(R.string.day_2);
        return MainActivity.ar(n) + " " + Loc.s(m >= 3 && m <= 10 ? R.string.day_few : R.string.day_many);
    }

    /**
     * The month's mix under the setup grid, or null while the month is empty: «٠ يوم شغل» draws a dot where the
     * count should be, and he wants no message at all before he paints a day. Once there are shifts the noun agrees
     * with the work count (يوم واحد، يومين، ١١ يوم، ٣١ يوم) and the two figures still add up to the month.
     */
    static String monthMixLine(int worked, int off) {
        if (worked <= 0) return null;
        return Loc.f(R.string.setup_month_mix, daysWord(worked), MainActivity.ar(off));
    }

    static String shiftsCount(double units) {
        int n = unitWord(units);
        // the count itself decides, not its last two digits: 102 shifts are «١٠٢ شيفت», never a dual
        String word = Loc.s(n == 1 ? R.string.unit_shift_1 : n == 2 ? R.string.unit_shift_2
                : n >= 3 && n <= 10 ? R.string.unit_shift_few : R.string.unit_shift_many);
        if (!Loc.en && (n == 1 || n == 2)) return word;
        return Loc.f(R.string.unit_fmt, unitNum(units), word);
    }
    /** «حضرت ٧ من ٢١ شيفت في الروستر»: attended over the roster, one hospital, no target in it. */
    static String attendedLine(Attendance at) {
        // no roster at all is a state of its own: «٠ من ٠» reads as a real count of nothing
        if (at.roster <= 0) return Loc.s(R.string.att_no_roster);
        return Loc.f(R.string.att_line, unitNum(at.attended), shiftsCount(at.roster));
    }
    /**
     * The Today card's figure, spelled out: «حضرت ٩ · إجازة ١ · باقي ٥ من ١٥». The same figures as the attended line,
     * said out loud, because a leave day inside the roster made «حضرت ٩ من ١٥» read as a shift he was short. Leave
     * and absence appear only when there is one: a zero on the card is a fact he has to read past.
     */
    static String attendedSplitLine(Attendance at) {
        if (at.roster <= 0) return Loc.s(R.string.att_no_roster);
        // each word and its figure are one unbreakable run, so a card too narrow for the whole line breaks between
        // the segments and never leaves «١٥» alone on a line under «باقي ٦ من»
        StringBuilder b = new StringBuilder();
        // The deducted day is its own segment. It is leave the ring does not count (Attendance.counted), so leaving it
        // inside the leave figure made the parts add up to the roster while the ring counted one fewer: the card said
        // «حضرت ٩ · إجازة ٣ · باقي ٣ من ١٥» and the ring said 11 of 15. Split out, the leave shown is the leave the
        // ring counted, the deducted day is named, and attended + leave + deducted + absence + rest is the roster exactly.
        double off = Math.min(at.deducted, at.leave);
        double countedLeave = Math.max(0, at.leave - off);
        b.append(nb(Loc.s(R.string.k44), unitNum(at.attended)));
        if (countedLeave > 0) b.append("  ·  ").append(nb(Loc.s(R.string.tod_leave), unitNum(countedLeave)));
        if (off > 0) b.append("  ·  ").append(nb(Loc.s(R.string.tod_deducted), unitNum(off)));
        if (at.absent > 0) b.append("  ·  ").append(nb(Loc.s(R.string.tod_absent), unitNum(at.absent)));
        b.append("  ·  ").append(Loc.f(R.string.att_rest, unitNum(at.rest()), unitNum(at.roster)).replace(' ', '\u00A0'));
        return b.toString();
    }

    /**
     * The one small line about deducted leave, or null when there is nothing to warn about: how many days came off,
     * and how many shifts are left to reach the target. Today and the day sheet both print this one.
     */
    static String leaveShortLine(Attendance at) {
        if (!at.leaveLeavesHimShort()) return null;
        return Loc.f(R.string.leave_short_line, daysWord(Math.max(1, at.deductedDays)), shiftsCount(at.gap()),
                unitNum(at.target.value()));
    }

    /** A word and its figure kept on one line: the space between them is the non-breaking one. */
    private static String nb(String word, String figure) { return word + '\u00A0' + figure; }
    /**
     * The attended line on a printed page. A page that is printing a roster is never "no roster yet": a hospital with
     * no shifts on it is a count of zero, «حضرت ٠ من ٠ شيفتات في الروستر», which is the same line every other card
     * carries with its own figures.
     */
    static String attendedLineOnPage(Attendance at) {
        return Loc.f(R.string.att_line, unitNum(at.attended), shiftsCount(at.roster));
    }
    /**
     * The coverage line on a printed card, or null when the page has nothing to compare. A hospital with no shifts on
     * the page used to print «لسه مفيش شيفتات في الروستر» above a line that already says «حضرت ٠ من ٠ شيفتات في
     * الروستر»: the same fact twice. The card keeps the attended-of-total line, the one every other card carries.
     */
    static String coverageLineOnPage(Attendance at) {
        return at.roster > 0 ? coverageLine(at) : null;
    }
    /**
     * The printed card's big figure: the roster against the target, «١٤ من ١٥», or the roster alone when there is no
     * target. The roster here is the effective one, the same figure coverage() and the line under it decide with: a
     * leave he has to make up comes off the roster that is compared with the target, and printing the plain roster put
     * «١٥ من ١٥» above a line that said the roster was one short. Kept here so the card, the shared text and the line
     * read one figure.
     */
    static String bigFigure(Attendance at) {
        return at.target.isSet() ? Loc.f(R.string.stat_of, unitNum(at.effectiveRoster()), unitNum(at.target.value()))
                : at.roster > 0 ? unitNum(at.effectiveRoster()) : "—";
    }
    /** The same comparison as a bare pair, «٤ من ١١»: what the Statistics row prints, and the card's short form. */
    static String attendedOf(Attendance at) {
        if (at.roster <= 0) return Loc.s(R.string.att_no_roster);
        return Loc.f(R.string.stat_of, unitNum(at.attended), unitNum(at.roster));
    }
    /**
     * The same figure the meters draw: what counts toward completion, against the same plain roster. A badge beside a
     * ring is two statements about one thing, and they have to agree (his call, 29 December).
     */
    static String countedOf(Attendance at) {
        if (at.roster <= 0) return Loc.s(R.string.att_no_roster);
        return Loc.f(R.string.stat_of, unitNum(at.counted()), unitNum(at.roster));
    }
    /**
     * The separate line that compares the roster with the target. It says the roster carries more or fewer shifts
     * than the target, never that the target was met or how many are left to work.
     */
    static String coverageLine(Attendance at) {
        // an empty roster is not a count of nothing: «حاطط ٠٠» reads as a figure he entered
        if (at.roster <= 0) return Loc.s(R.string.cov_empty);
        if (!at.target.isSet()) return Loc.s(R.string.cov_none);
        // the figure the sentence compares is the effective roster, the same one coverage() and gap() read: printing
        // the plain roster made the line say fifteen against a target of fifteen and call it short by one
        String r = unitNum(at.effectiveRoster()), t = unitNum(at.target.value());
        switch (at.coverage()) {
            case 1: return Loc.f(R.string.cov_over, r, t, shiftsCount(at.gap()));
            case -1: return Loc.f(R.string.cov_short, r, t, shiftsCount(at.gap()));
            default: return Loc.f(R.string.cov_exact, t);
        }
    }
    /** Green when the roster reaches the target, red when it falls short, quiet when there is no target. */
    /**
     * The wishes calendar's planning line for one hospital: the shifts he has asked for against the target, and
     * what is short or over. «ناقصك» belongs here only, before there is a roster (item 3); the actual roster never
     * says what is left. Above two, an excess is the figure alone, «زيادة ٤», as on the approved mockup.
     */
    static String wishLine(Attendance at) {
        // the same rule as the card and the shared text: the figure the line prints is the figure coverage() decides
        // with, so a leave he has to make up is off the roster in both places
        String r = unitNum(at.effectiveRoster());
        if (!at.target.isSet()) return Loc.f(R.string.wish_none, shiftsCount(at.roster));
        String t = unitNum(at.target.value());
        double gap = at.gap();
        switch (at.coverage()) {
            // the surplus prints as the bare count, as the mockup he approved has it: a whole «زيادة ٤» and a
            // fraction «زيادة ١٫٥»; only one and two take their word, because «زيادة ١» is not how the line reads
            case 1: return Loc.f(R.string.wish_over, r, t, Loc.en || unitWord(gap) <= 2 ? shiftsCount(gap) : unitNum(gap));
            case -1: return Loc.f(R.string.wish_short, r, t, shiftsCount(gap));
            default: return Loc.f(R.string.wish_exact, r, t);
        }
    }
    static int coverageColor(Attendance at) {
        if (!at.target.isSet()) return sk().muted;
        return UiKit.legible(at.coverage() >= 0 ? sk().green : UiKit.ST_COL[2]);
    }
    /** A number as he would type it: whole numbers plain, halves as 8.5. */
    static String num(double v) {
        // one decimal at most, and a figure that rounds to a whole one prints whole: 1.96 is «٢», never «2.0»
        double r = Math.round(v * 10) / 10.0;
        if (Math.abs(r - Math.rint(r)) < 0.001) return String.valueOf((long) Math.rint(r));
        return String.format(java.util.Locale.US, "%.1f", r);
    }
    /** A number in the digits of the screen's language: «٥٫٥» in Arabic, «5.5» in English. */
    static String numLoc(double v) { return Loc.num(num(v)); }
    int startDay() { return sp.getInt("startday", 1); }
    static String key(int y, int m, int d) { return String.format(java.util.Locale.US, "%04d-%02d-%02d", y, m + 1, d); }
    static String key(Calendar c) { return key(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)); }

    /**
     * A calendar for walking a period a day at a time, at noon rather than at midnight. Egypt's DST spring-forward
     * skips 00:00-00:59 on the last Friday of April, so a midnight cursor that adds a day lands at 01:00 and every
     * day after it is an hour late: the last day then compares as after the period's end and is dropped from the
     * exports. At noon the same jump only moves the hour, never the date.
     */
    /** Every day of a period, as the exports walk it: the day keys in order, from the first to the last. */
    static java.util.List<String> dayKeys(Calendar ps, Calendar pe) {
        java.util.List<String> out = new java.util.ArrayList<>();
        Calendar c = dayCursor(ps), end = dayCursor(pe);
        while (!c.after(end)) { out.add(key(c)); c.add(Calendar.DAY_OF_MONTH, 1); }
        return out;
    }

    static Calendar dayCursor(Calendar c) {
        Calendar d = (Calendar) c.clone();
        d.set(Calendar.HOUR_OF_DAY, 12);
        d.set(Calendar.MINUTE, 0);
        d.set(Calendar.SECOND, 0);
        d.set(Calendar.MILLISECOND, 0);
        return d;
    }
    // one shift per hospital per day; off/leave replace everything; a work shift replaces off/leave
    void putShift(String k, List<int[]> l, int kind, int hosp) {
        for (int[] x : l) if (x[0] == kind && x[1] == hosp && !off(kind)) return;
        // changing the code of a shift is an edit of the shift, never of its attendance: the marks on the row it
        // replaces come with it, so مبكر or خصم is still there after D becomes N (item 7's rule)
        int carry = 0, nap = -1, flag = ShiftStore.LEAVE_COUNTED;
        boolean had = false, ans = false;
        String carryNote = null;
        for (int i = l.size() - 1; i >= 0; i--) {
            int[] x = l.get(i);
            if (off(kind) || off(x[0]) || x[1] == hosp) {
                if (!off(kind) && !off(x[0]) && x[1] == hosp) {
                    carry = x.length > 2 ? x[2] : 0;
                    nap = x.length > 3 ? x[3] : -1;
                    flag = ShiftStore.leaveFlagOf(x);
                    ans = ShiftStore.answered(x);
                    // the reason he typed for a deduction is part of the shift, like its marks: the row that carried
                    // it is deleted below, so it is read here and written back on the row that replaces it (the
                    // sealed plan item on putShift)
                    carryNote = note(k, x);
                    had = true;
                }
                delNote(k, x); l.remove(i);
            }
        }
        int[] e = had ? new int[]{kind, hosp, carry, nap, flag} : new int[]{kind, hosp, 0};
        l.add(ans ? ShiftStore.withAnswer(e, true) : e);
        if (carryNote != null && carryNote.length() > 0) db().setNote(pre(), k, kind, hosp, carryNote);
    }
    java.util.Map<String, String> undoSnap; String undoDay = ""; long undoAt = 0;
    void noteRecent(int kind, int hosp) {
        String it = kind + ":" + hosp;
        List<String> r = new ArrayList<>();
        r.add(it);
        for (String x : sp.getString("recent", "").split(",")) if (x.length() > 2 && !x.equals(it) && r.size() < 3) r.add(x);
        StringBuilder sb = new StringBuilder();
        for (String x : r) { if (sb.length() > 0) sb.append(','); sb.append(x); }
        sp.edit().putString("recent", sb.toString()).apply();
    }
    boolean picked = false, animNext = true, curAnim = false; int cellN = 0;
    /** After a save, the day's cell on the calendar swells once so the change is seen. */
    void bumpDay(String k) { View v = cellViews.get(k); if (v != null) { v.setAlpha(1f); Glass.bump(v); } }
    // ---------- navigation state ----------
    static final int TAB_TODAY = 0, TAB_CAL = 1, TAB_STATS = 2, TAB_TOOLS = 3;
    int tab = TAB_TODAY;
    /** Each tab that browses periods keeps its own mode/period; reqMode and periodOffset always describe the tab on screen. */
    boolean calReq = false; int calOff = 0, stOff = 0;
    int insetTop = 0, insetBottom = 0, insetSide = 0;
    Glass.TabBar tabBar;
    View overlay;
    boolean overlayAnim = true;
    boolean reqMode = false;
    /** True only while the first run's roster step draws the calendar: the same screen, without what needs a past. */
    boolean inSetup = false;
    String pre() { return reqMode ? "r_" : "d_"; }
    List<int[]> shiftsOn(String k) { return shiftsOnL(pre(), k); }
    /**
     * One hospital's target for the period on screen, in shifts exactly as he set it (TargetCount.NONE when he has
     * not). This period's own value wins over the latest one, which later periods start from. There is no combined
     * target. A target saved before 5.0 is hours (ht_, htl_), read as the count it always showed at that hospital's
     * unit; freezeTargets turns it into a stored count before anything can change the unit under it.
     */
    TargetCount target(int h) {
        String p = key(periodStart());
        if (sp.contains("hs_" + h + "_" + p)) return TargetCount.fromStore(sp.getString("hs_" + h + "_" + p, ""));
        if (sp.contains("ht_" + h + "_" + p)) return TargetCount.ofHours(sp.getInt("ht_" + h + "_" + p, 0), unitOf(h));
        if (sp.contains("hsl_" + h)) return TargetCount.fromStore(sp.getString("hsl_" + h, ""));
        return TargetCount.ofHours(sp.getInt("htl_" + h, 0), unitOf(h));
    }
    /**
     * One record's target: its own, never the sum with its tracks. A hospital and its second track count apart (his
     * decision, 23 Dec), so the hospital answers for its own target and the track for its own.
     */
    TargetCount placeTarget(int h) { return target(h); }

    /** Saves this period's target, and the one later periods start from. Both target editors save through here. */
    void setTarget(int h, TargetCount t) {
        freezeTargets(h);
        sp.edit().putString("hs_" + h + "_" + key(periodStart()), t.store()).putString("hsl_" + h, t.store()).apply();
    }
    /** What one shift is worth at a hospital. It only converts: the count he typed stays what he typed (rule 3). */
    void setUnit(int h0, int unit) {
        int h = parentOf(h0);
        freezeTargets(h);
        // a track keeps its own hours target, and it is stored in hours like the parent's: freezing only the parent
        // left a track target to be re-read through the new unit (204 hours at 12 became 8.5 at 24, not 17)
        for (int id : allHids()) if (id != h && parentOf(id) == h) freezeTargets(id);
        int u = unit == 18 || unit == 24 ? unit : UNIT_H;
        SharedPreferences.Editor e = sp.edit();
        // the hospital itself first: a hospital the editor is still filling in has no record yet, so it is not in
        // allHids() and the loop below never wrote its unit, and the unit he picked was dropped on Save
        e.putInt("htu_" + h, u);
        for (int id : allHids()) {
            if (parentOf(id) != h) continue;
            e.putInt("htu_" + id, u);
        }
        e.apply();
    }
    /**
     * Turns every hours target of one hospital, in every period, into the count it shows at today's unit, and
     * removes the hours. It runs before a unit or a target is saved, so an older value can never be read through a
     * unit it was not set in: 204 hours at 12 stays 17 when the unit becomes 24, instead of turning into 8.5.
     */
    void freezeTargets(int h) {
        int u = unitOf(h);
        SharedPreferences.Editor e = sp.edit();
        boolean any = false;
        for (java.util.Map.Entry<String, ?> en : sp.getAll().entrySet()) {
            String k = en.getKey();
            if (!(en.getValue() instanceof Integer)) continue;
            String to = k.startsWith("ht_" + h + "_") ? "hs_" + k.substring(3) : k.equals("htl_" + h) ? "hsl_" + h : null;
            if (to == null) continue;
            if (!sp.contains(to)) e.putString(to, TargetCount.ofHours((Integer) en.getValue(), u).store());
            e.remove(k);
            any = true;
        }
        if (any) e.apply();
    }
    /**
     * Days already parsed. Static on purpose: it is a plain map from a date to that date's shifts, it is cleared
     * on every change, and keeping it across a rotation is the difference between reading the roster again on the
     * main thread and not.
     */
    static final int PARSE_CACHE_MAX = 1024;
    /** Capped: past PARSE_CACHE_MAX days the oldest entries are evicted, so a long session cannot grow it without bound. */
    static final java.util.LinkedHashMap<String, List<int[]>> parseCache = new java.util.LinkedHashMap<String, List<int[]>>(64, 0.75f, false) {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String, List<int[]>> eldest) { return size() > PARSE_CACHE_MAX; }
    };
    /**
     * Bumped on every change to the roster or its settings, so a cached period total knows it is stale. Volatile
     * because the receiver's own threads bump it - an answer marked from a notification, a restore, a move - and the
     * screen reads it on its own thread: without the promise, a total could be drawn from the days as they were before
     * the answer landed. Every bump happens inside the parse cache's lock, so two writers cannot lose one between them.
     */
    static volatile int dataVer = 0;
    SharedPreferences.OnSharedPreferenceChangeListener cacheL;
    SharedPreferences.Editor batch;
    RosterDb db() { return RosterDb.get(this); }
    boolean batchTx = false, batchOk = true;
    void beginBatch() { batch = sp.edit(); db().begin(); batchTx = true; batchOk = true; }
    void batchFail() { batchOk = false; }
    void endBatch() {
        if (batch != null) { batch.apply(); batch = null; }
        if (batchTx) { batchTx = false; db().end(batchOk); }
        dbChanged();
    }
    void dbChanged() { bumpVersion(); }

    /**
     * Everything the app remembers about the stored days, dropped. Anything that writes the days without going
     * through saveShifts (a raw write, a wipe) must call this, or the next read answers from the rows it already
     * parsed: a day read before the write came back unchanged after it.
     */
    static void clearCaches() { bumpVersion(); }

    /** One way to say the days changed: the version moves and the parsed days go, under one lock. */
    static void bumpVersion() { synchronized (parseCache) { dataVer++; parseCache.clear(); } }
    /** Load a range of days into the parse cache with one query instead of one query per day. */
    void prefetch(String pf, Calendar from, Calendar to) {
        // both ends are days, not instants: a caller that passes a period end at midnight and a start carrying the
        // time of day made the walk stop before the last day, and that day was read one by one instead of in one range
        from = dayCursor(from);
        to = dayCursor(to);
        boolean need = false;
        Calendar c = (Calendar) from.clone();
        synchronized (parseCache) {
            while (!c.after(to)) { if (!parseCache.containsKey(pf + key(c))) { need = true; break; } c.add(Calendar.DAY_OF_MONTH, 1); }
        }
        if (!need) return;
        final int ver = dataVer;
        java.util.Map<String, String> m = db().getDays(pf, key(from), key(to));
        boolean[] act = new boolean[MAX_IDS];
        for (int h : hids()) act[h] = true;
        c = (Calendar) from.clone();
        synchronized (parseCache) {
            // a write landed while this was reading: these rows are already old, and the next read asks again
            if (ver != dataVer) return;
            while (!c.after(to)) {
                String k = key(c), ck = pf + k;
                if (!parseCache.containsKey(ck)) { String s = m.get(k); parseCache.put(ck, s == null ? new ArrayList<int[]>() : ShiftStore.parse(s, act)); }
                c.add(Calendar.DAY_OF_MONTH, 1);
            }
        }
    }
    /** A note is read and written on the layer the screen is on: a wish's note is not the shift's note. */
    String note(String k, int[] s) { return db().getNote(pre(), k, s[0], s[1]); }
    void setNote(String k, int[] s, String t) { db().setNote(pre(), k, s[0], s[1], t); }
    void delNote(String k, int[] s) { db().setNote(pre(), k, s[0], s[1], null); }
    SharedPreferences.Editor ed() { return batch != null ? batch : sp.edit(); }
    void done(SharedPreferences.Editor e) { if (e != batch) e.apply(); }
    List<int[]> shiftsOnL(String pf, String k) {
        String ck = pf + k;
        List<int[]> c;
        final int ver;
        synchronized (parseCache) { c = parseCache.get(ck); ver = dataVer; }
        if (c == null) {
            String s = db().getDay(pf, k);
            if (s.length() == 0) c = new ArrayList<>();
            else {
                boolean[] act = new boolean[MAX_IDS];
                for (int h : hids()) act[h] = true;
                c = ShiftStore.parse(s, act);
            }
            synchronized (parseCache) { if (ver == dataVer) parseCache.put(ck, c); }
        }
        List<int[]> r = new ArrayList<>(c.size());
        for (int[] x : c) r.add(x.clone());
        return r;
    }
    /**
     * One day's shifts whatever hospital they name. The screen reads a day through the roster it is on, which is
     * right for the screen and wrong for an export: a file of another roster painted an empty grid because the
     * hospitals in it are not in this one.
     */
    List<int[]> allShiftsOn(String k) {
        String s = db().getDay(pre(), k);
        return s.length() == 0 ? new ArrayList<>() : ShiftStore.parseAll(s);
    }
    // undo support: snapshot raw values of days (both layers + notes), restore later
    java.util.LinkedHashMap<String, String> snapDays(java.util.Collection<String> days) {
        java.util.LinkedHashMap<String, String> m = new java.util.LinkedHashMap<>();
        for (String d : new java.util.HashSet<>(days)) {
            m.put("d_" + d, db().getRaw("d_" + d)); m.put("r_" + d, db().getRaw("r_" + d));
            for (String nk : db().noteKeys(d)) m.put(nk, db().getRaw(nk));
        }
        return m;
    }
    void restoreSnap(java.util.Map<String, String> m, java.util.Collection<String> days) {
        beginBatch();
        try {
            for (String d : new java.util.HashSet<>(days)) for (String nk : db().noteKeys(d)) if (!m.containsKey(nk)) db().putRaw(nk, null);
            for (java.util.Map.Entry<String, String> x : m.entrySet()) db().putRaw(x.getKey(), x.getValue());
        } catch (RuntimeException bx) { batchFail(); throw bx; } finally { endBatch(); }
        syncOut(); render();
    }
    interface Done { void ok(Object r); }
    /** The progress overlay. Kept in a field so it can always be cleared, including after the app returns from a share sheet. */
    AlertDialog busy;
    void closeBusy() {
        AlertDialog d = busy;
        busy = null;
        if (d == null) return;
        try { if (d instanceof SheetDialog) ((SheetDialog) d).closeNow(); else d.dismiss(); } catch (Exception ignored) {}
    }
    /** The thread the last job ran on, for a test to wait on. */
    static volatile Thread lastWork;
    void work(final java.util.concurrent.Callable<Object> job, final Done done) {
        closeBusy();
        LinearLayout b = dialogBox();
        b.setGravity(Gravity.CENTER);
        android.widget.ProgressBar pb = new android.widget.ProgressBar(this);
        b.addView(pb, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView t = tv(Loc.s(R.string.s21), 16, sk().cyan, true); t.setGravity(Gravity.CENTER); t.setPadding(0, dp(10), 0, 0);
        b.addView(t);
        final AlertDialog dlg = styled(b);
        dlg.setCancelable(false);
        busy = dlg;
        dlg.show();
        lastWork = new Thread(() -> {
            Object r = null; String err = null;
            try { r = job.call(); } catch (Exception e0) { err = e0.getMessage() != null ? e0.getMessage() : e0.getClass().getSimpleName(); } catch (OutOfMemoryError oom) { err =Loc.s(R.string.k5); }
            final Object fr = r; final String fe = err;
            runOnUiThread(() -> {
                // the screen may be gone by now (a rotation, or Back while the file was being drawn): a destroyed
                // activity can show no dialog and start no share sheet, so the result is dropped (item 5)
                if (isFinishing() || isDestroyed()) { try { dlg.dismiss(); } catch (Exception ignored) {} return; }
                if (busy == dlg) closeBusy(); else try { dlg.dismiss(); } catch (Exception ignored) {}
                if (fe != null) new Dlg.Builder(this).setMessage(Loc.s(R.string.s22) + fe).setPositiveButton(Loc.s(R.string.s23), null).show();
                else done.ok(fr);
            });
        });
        lastWork.start();
    }
    android.widget.FrameLayout fl;
    View undoBar;
    void showUndo(String msg, final Runnable undo) {
        if (undoBar != null) { fl.removeView(undoBar); undoBar = null; }
        final LinearLayout b = new LinearLayout(this);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setBackground(Glass.surface(sk().m.radius, sk().cyan, 1f));
        b.setPaddingRelative(dp(18), dp(8), dp(8), dp(8));
        b.addView(tv(msg, 14, sk().txt, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView u = pill(Loc.s(R.string.s24), sk().cyan, true);
        u.setOnClickListener(v -> { fl.removeView(b); if (undoBar == b) undoBar = null; undo.run(); });
        b.addView(u, new LinearLayout.LayoutParams(-2, -2));
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        lp.setMargins(dp(16), 0, dp(16), dp(98) + insetBottom);
        fl.addView(b, lp);
        undoBar = b;
        MotionFx.enter(b, 0);
        b.postDelayed(() -> {
            if (undoBar == b) { undoBar = null; b.animate().alpha(0f).translationY(dp(30)).setDuration(220).withEndAction(() -> fl.removeView(b)).start(); }
        }, 5000);
    }
    void saveShifts(String k, List<int[]> l) { saveShifts(k, l, true); }
    void saveShifts(String k, List<int[]> l, boolean notify) {
        // the day as he sees it holds only this roster's shifts: another roster's shifts on the same date are kept
        // exactly as they are, never dropped by a save made here (item 8)
        final List<Integer> mine = hids();
        final List<int[]> ours = l;
        // the read and the write are one transaction, so another write cannot land between them
        db().editDay(pre(), k, new RosterDb.DayEdit() {
            @Override public String apply(String raw) {
                List<int[]> keep = new ArrayList<>(ours);
                for (int[] x : ShiftStore.parseAll(raw))
                    // an off day names no hospital, so it is never another roster's to keep: it is the day's own
                    // state, and the list being saved has already said what the day is. Keeping it put an off day
                    // back after he removed it in a roster that does not hold hospital 0, and added another copy of
                    // it on every save
                    if (!ShiftStore.off(x[0]) && !mine.contains(x[1]) && allHids().contains(x[1])) keep.add(x);
                return ShiftStore.encode(keep);
            }
        });
        // the roster changed, so every answer keyed on dataVer is stale: the period totals were keyed on it and a
        // day saved in the same session kept the numbers from before the save. The learned pattern is keyed on it
        // too (the fifth review, item 7), and it read the same old answer after an edit.
        synchronized (parseCache) { dataVer++; parseCache.remove(pre() + k); }
        if (notify) syncOut();
    }
    /** One background thread for alarms/widget work, so saving never waits for AlarmManager. */
    static final java.util.concurrent.ExecutorService WORK = java.util.concurrent.Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "sync"); t.setDaemon(true); return t; });
    final java.util.concurrent.atomic.AtomicBoolean syncPending = new java.util.concurrent.atomic.AtomicBoolean(false);
    void syncOut() { if (!reqMode) syncNow(); }
    /** Re-arm reminders and refresh the widget (coalesced: many saves in a row cost one run). */
    void syncNow() {
        if (!syncPending.compareAndSet(false, true)) return;
        final Context app = getApplicationContext();
        WORK.execute(() -> {
            syncPending.set(false);
            // a save re-arms only what it changed: the nine-day booking used to run on every write.
            // the ask question is booked here too: it used to be booked only by the daily pass, so a shift he
            // entered in the evening got no question the next morning
            try { Reminder.rescheduleIfChanged(app); ShiftWidget.refresh(app); } catch (Exception ignored) {}
            try { Reminder.scheduleAsk(app); } catch (Throwable ignored) {}
            NapAlarm.schedule(app);   // the half of the night he picked moves its alarm with it
        });
    }
    Calendar today() {
        Calendar c = Calendar.getInstance();
        // one clock for the whole app: the seam PeriodAgg already reads decides what «today» is, so a test can hold a
        // date still instead of passing on some days of the month and failing on others
        if (PeriodAgg.NOW != 0) c.setTimeInMillis(PeriodAgg.NOW);
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        return c;
    }
    Calendar periodStart() { return PeriodCalc.start(today(), startDay(), periodOffset); }
    int sc(int[] s) { return off(s[0]) ? (s[0] == 3 ? sk().muted : sk().amber) : hospColor(s[1]); }
    String shiftLabel(int[] s) { return off(s[0]) ? KIND_NAME[s[0]] : KIND_NAME[s[0]] + " ● " + hospName(s[1]); }

    /**
     * The label a document uses when it leaves the app: the kind, the hospital, and whether that shift was taken as
     * leave or marked absent. A night he worked and a night he took off printed identically, and the person reading
     * the roster had no way to tell them apart.
     */
    String exportLabel(int[] s) {
        String base = shiftLabel(s);
        int st = s.length > 2 ? s[2] : 0;
        if (ShiftStore.isLeave(st)) return base + " (" + Loc.s(R.string.word_leave) + ")";
        if (ShiftStore.isAbsent(st)) return base + " (" + Loc.s(R.string.word_absent) + ")";
        return base;
    }
    Calendar periodEnd() { return PeriodCalc.end(periodStart()); }
    boolean selMode = false;
    java.util.TreeSet<String> selected = new java.util.TreeSet<>();
    int hospText(int h) { return txtOn(hospColor(h)); }
    int scText(int[] s) { return off(s[0]) ? (s[0] == 3 ? sk().muted : sk().amberTxt) : hospText(s[1]); }
    int hospColor(int h) { int p = parentOf(h); return matte(sp.getInt("hc" + p, PALETTE[p % PALETTE.length])); }
    int fillOf(int[] s) { return off(s[0]) ? (s[0] == 3 ? sk().hdr : sk().amber) : hospColor(s[1]); }
    int inkOf(int[] s) { return off(s[0]) ? (s[0] == 3 ? sk().txt : Color.BLACK) : inkOnSolid(hospColor(s[1])); }
    String kindLbl(int[] s) { return KIND_NAME[s[0]] + (!reqMode && s.length > 2 ? stMarks(s[2]) : ""); }

    /**
     * A work shift he has answered with nothing wrong with it: on time, and no early, late, deduction, leave or
     * absence beside it. «في الميعاد» is the absence of a mark by design, which left the month grid unable to tell a
     * shift he had answered from one he had never touched - so the grid colours it the way the day screen already
     * colours «في الميعاد» (the app's green) instead of adding a sixth glyph to a legend of five deviations.
     */
    boolean answeredOnTime(int[] s) {
        return s != null && !off(s[0]) && ShiftStore.answered(s) && !(s.length > 2 && ShiftStore.any(s[2]));
    }

    /** The record of a second track of this hospital, or -1 when it has only one. */
    int trackOf(int h) { return trackOf(sp, h); }
    static int trackOf(SharedPreferences sp, int h) {
        for (int t : allHids(sp)) if (t != h && isTrack(sp, t) && parentOf(sp, t) == h) return t;
        return -1;
    }
    /**
     * Name of a track: his own name for it, else the word of its work type. The type he sets is what names the
     * track, so the two tracks of one hospital are «تكليف» and «خاص» by default and a private hospital is «خاص».
     */
    String trackName(int h) { return trackName(sp, h); }
    static String trackName(SharedPreferences sp, int h) {
        String n = sp.getString("tn" + h, "").trim();
        return n.length() > 0 ? n : typeWord(workType(sp, h));
    }
    /**
     * The work type of one record, the pills in its editor: 0 is assigned (تكليف), 1 is private (خاص). A hospital
     * stores its own type, and its second track carries the other one, so a two-track hospital always reads one of
     * each and the stored type is never a setting nothing uses.
     */
    static int workType(SharedPreferences sp, int i) {
        int p = parentOf(sp, i);
        int k = sp.getInt("hk" + p, 0) == 1 ? 1 : 0;
        return p == i ? k : 1 - k;
    }
    int workType(int i) { return workType(sp, i); }
    /** The word a work type is called, in the app's language. */
    static String typeWord(int kind) { return Loc.s(kind == 1 ? R.string.track_special : R.string.track_assigned); }
    /** True when a record's type is worth a tag beside its name: a private one, or one of two tracks. */
    boolean showsType(int h) { return workType(h) == 1 || isTrack(h) || trackOf(h) >= 0; }
    /** The tag that belongs beside a record's name, or null when there is nothing to add. */
    String typeTag(int h) { return showsType(h) ? typeWord(workType(h)) : null; }
    /** True when the track has no name of his own, so its name is the word of its type. */
    boolean nameIsTypeWord(int h) { return sp.getString("tn" + h, "").trim().length() == 0; }
    /**
     * The name to draw beside the type tag. A track he never named stops at its hospital and the tag says the rest,
     * so the same word is not printed twice («خاص» beside «خاص»). Every surface that draws the tag reads this, and
     * every surface without a tag keeps the track's name, so two tracks of one hospital stay distinguishable.
     */
    String nameBesideTag(int h) {
        if (typeTag(h) == null || !nameIsTypeWord(h)) return hospName(h);
        return hospNameBase(isTrack(h) ? parentOf(h) : h);
    }
    /**
     * The name a compact surface draws for a record: the short name, not the registered one. Today and the calendar's
     * hospital card both read this, so the two can never name one hospital twice - the card used to carry the full
     * registered name and Today the short one, and the long name was the only thing that could not fit the card.
     * A record with a work type keeps its type word: the card has no tag view beside the name to carry it.
     */
    String displayName(int h) { return typeTag(h) == null ? hospNameShort(h) : shortBesideTag(h); }
    /** The shortened form of {@link #nameBesideTag}, for the lines that have one row of room. */
    String shortBesideTag(int h) {
        if (typeTag(h) == null || !nameIsTypeWord(h)) return hospNameShort(h);
        return shortOf(hospNameBase(isTrack(h) ? parentOf(h) : h));
    }
    /** Adds a second track right after its hospital. Returns the new record id, or -1 when none is free. */
    int addTrack(int parent) {
        int nid = freeHid();
        if (nid < 0 || trackOf(parent) >= 0 || isTrack(parent)) return -1;
        List<Integer> all = new ArrayList<>(allHids());
        // a record that is not in the roster has no place to be added after: the old code added the
        // track at the top of the list, pointing at a hospital nothing drew (the sealed plan item)
        if (!all.contains(parent)) return -1;
        all.add(all.indexOf(parent) + 1, nid);
        SharedPreferences.Editor e = sp.edit();
        putHids(e, all);
        e.putInt("hp" + nid, parent).putString("tn" + nid, "");
        setRosters(e, nid, rostersOf(parent));
        e.apply();
        hidsC = null;
        dbChanged();
        return nid;
    }
    /** Parent record of a work track; a hospital that is not a track is its own parent. */
    int parentOf(int h) { return parentOf(sp, h); }
    static int parentOf(SharedPreferences sp, int h) { return sp.getInt("hp" + h, h); }
    boolean isTrack(int h) { return isTrack(sp, h); }
    static boolean isTrack(SharedPreferences sp, int h) { return parentOf(sp, h) != h; }

    /**
     * The tracks under one hospital, the hospital itself left out. A track is part of the place it belongs to, so
     * every figure printed for that place has to add its tracks in: the shared text summed the hospital alone and
     * dropped every shift he filed under a second track, while the day lines above it still printed them.
     */
    List<Integer> tracksOf(int h) {
        List<Integer> r = new ArrayList<>();
        // looked up in the roster the hospital is drawn in, not in the one on screen (reviewer M7): the search ran
        // over hids(), so a page for a hospital of another roster found no track under it and printed the hospital
        // alone. A track has to share a roster with its hospital to be counted, so no other roster's shifts come in.
        for (int x : allHids()) if (x != h && parentOf(x) == h && sharesRoster(x, h)) r.add(x);
        return r;
    }

    /**
     * Every record a figure can be printed for, in roster order: each hospital, then the tracks it holds. A hospital
     * and its second track count apart (his decision, 23 Dec), so a surface that prints one figure per place walks
     * this list and prints one row per record.
     */
    List<Integer> records() {
        List<Integer> r = new ArrayList<>();
        for (int h : hospitals()) { r.add(h); r.addAll(tracksOf(h)); }
        return r;
    }

    /** The hospitals that own a place of their own: a track is not a place, it is a record under one. */
    /**
     * When the roster was last backed up, whichever way it was done: the automatic weekly copy or a manual one. The
     * month review read only the manual stamp, so a phone backed up every week said it never had been.
     */
    long lastBackupAt() { return Math.max(sp.getLong("lastAuto", 0L), sp.getLong("lastBackup", 0L)); }

    List<Integer> hospitals() {
        List<Integer> r = new ArrayList<>();
        for (int h : hids()) if (!isTrack(h)) r.add(h);
        return r;
    }

    /**
     * A hospital delete that a crash interrupted. The id is written here before anything is removed and cleared
     * only once every trace of it is gone, so the next launch finishes the job instead of leaving shifts, settings
     * or photos behind for a hospital he already deleted.
     */
    static final String K_PENDING_DEL = "pendingHospDel";

    /**
     * Removes one hospital record and everything stored for it: settings, filters, targets and its shifts.
     *
     * A record is one thing for every roster, so a hospital another roster still holds is refused here rather than
     * taken out of a roster he is not looking at (D6). The caller says so in words; this only refuses.
     */
    /**
     * Takes a second record away. A track is its parent's own record and sits in the parent's rosters, so taking it
     * away crosses no roster boundary the way deleting a hospital does: the shared-hospital refusal (D6) does not
     * apply to it. Asking for the hospital delete instead refused it silently, and the empty track stayed in the list
     * with its switch still on.
     */
    boolean deleteTrack(int track) {
        if (!isTrack(track)) return false;
        markPending(track, true);
        purgeHospital(track);
        markPending(track, false);
        return true;
    }

    boolean deleteHospital(int hid) {
        if (sharedHosp(hid)) return false;
        markPending(hid, true);
        purgeHospital(hid);
        markPending(hid, false);
        return true;
    }

    /** Whether more than one roster holds this hospital: the delete is refused while that is true. */
    boolean sharedHosp(int hid) { return rostersOf(hid).size() > 1; }

    /** Adds or removes one id in the pending-delete list, kept as a plain comma list with no empty entries. */
    private void markPending(int hid, boolean on) {
        java.util.TreeSet<String> ids = new java.util.TreeSet<>();
        for (String x : sp.getString(K_PENDING_DEL, "").split(",")) if (!x.isEmpty()) ids.add(x);
        if (on) ids.add("" + hid); else ids.remove("" + hid);
        StringBuilder sb = new StringBuilder();
        for (String x : ids) { if (sb.length() > 0) sb.append(','); sb.append(x); }
        sp.edit().putString(K_PENDING_DEL, sb.toString()).apply();
    }

    /** Finishes any hospital delete a crash interrupted. Once per process; safe to call on every start. */
    static boolean deletesChecked = false;
    void finishPendingDeletes() {
        if (deletesChecked) return;
        deletesChecked = true;
        String pend = sp.getString(K_PENDING_DEL, "");
        if (pend == null || pend.isEmpty()) return;
        for (String x : pend.split(",")) {
            if (x.isEmpty()) continue;
            try { purgeHospital(Integer.parseInt(x)); } catch (Throwable ignored) {}
        }
        sp.edit().putString(K_PENDING_DEL, "").apply();
        hidsC = null;
    }

    /** Every trace of one hospital: its keys, its place in the list, its shifts and its photos. Safe to run
     *  twice, which is what a resumed delete does. */
    void purgeHospital(int hid) {
        List<Integer> all = new ArrayList<>(allHids());
        all.remove((Integer) hid);
        SharedPreferences.Editor ed = sp.edit();
        putHids(ed, all);
        // the roster list of a hospital that sits in more than one roster, and the mark that says its work type was
        // derived rather than typed: both were left behind for the next record to inherit (the fourth review, item 3)
        ed.remove("hr" + hid).remove("hrs" + hid).remove("htypeAuto_" + hid)
                .remove("hk" + hid).remove("hp" + hid).remove("tn" + hid)
                .remove("h" + hid).remove("hc" + hid).remove("he" + hid)
                .remove("htl_" + hid).remove("hsl_" + hid).remove("htu_" + hid).remove("rate_" + hid).remove("wlh_" + hid)
                .remove("htype_" + hid);
        ed.putString("hfilt", sp.getString("hfilt", "").replace(String.valueOf(ShiftStore.idChar(hid)), ""));
        for (String k : new ArrayList<>(sp.getAll().keySet()))
            if (k.startsWith("ht_" + hid + "_") || k.startsWith("hs_" + hid + "_")) ed.remove(k);
        ed.apply();
        db().removeHospital(hid);
        RosterPhoto.deleteAll(this, hid);
        dbChanged();
        hidsC = null;
    }
}
