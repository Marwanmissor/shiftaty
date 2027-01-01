package com.marwan.shifts;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Old installs and old backups can hold more than four hospitals in one roster (item 6). The user keeps four.
 * The rest either move to a new roster or are deleted. Nothing is written until he picks one of those.
 */
final class HospitalChooser {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    static UiKit.Skin sk() { return UiKit.skin(); }
    private HospitalChooser() {}

    /** The first roster with more than MAX_PER_ROSTER hospitals, or null when every roster is within the limit. */
    static Integer needed(DataLayer a) {
        for (int r : a.rosters()) if (hospitalsOf(a, r).size() > DataLayer.MAX_PER_ROSTER) return r;
        return null;
    }

    /** Hospitals of one roster; a track is never a place of its own, so it is not listed. */
    static List<Integer> hospitalsOf(DataLayer a, int roster) {
        List<Integer> r = new ArrayList<>();
        for (int h : a.allHids()) if (!a.isTrack(h) && a.inRoster(h, roster)) r.add(h);
        return r;
    }

    /** Opens the chooser for the first overfull roster, if there is one. Called after the first render. */
    static void maybeShow(final MainActivity a) {
        final Integer roster = needed(a);
        if (roster == null) return;
        final List<Integer> all = hospitalsOf(a, roster);
        final int[] counts = a.db().shiftCounts();
        final Set<Integer> keep = new HashSet<>();

        LinearLayout box = a.dialogBox();
        final AlertDialog dlg = a.styled(box);
        box.addView(a.tv(Loc.s(R.string.chooser_title), 17, sk().txt, true));
        box.addView(a.tv(Loc.s(R.string.chooser_body), 14, sk().muted, false));

        final TextView move = a.tv(Loc.s(R.string.chooser_move), 15, sk().acc, true);
        final TextView del = a.tv(Loc.s(R.string.chooser_delete), 15, sk().acc, true);
        final TextView hint = a.tv(Loc.s(R.string.chooser_pick), 13, sk().muted, false);
        hint.setGravity(Gravity.CENTER);

        final Runnable refresh = () -> {
            boolean ok = keep.size() == DataLayer.MAX_PER_ROSTER;
            move.setEnabled(ok);
            del.setEnabled(ok);
            move.setAlpha(ok ? 1f : 0.4f);
            del.setAlpha(ok ? 1f : 0.4f);
            hint.setVisibility(ok ? android.view.View.GONE : android.view.View.VISIBLE);
        };

        for (final int h : all) {
            CheckBox cb = new CheckBox(a);
            // the count is the hospital's shifts and its second track's, because both go when it is deleted
            int n = counts[h] + (a.trackOf(h) >= 0 ? counts[a.trackOf(h)] : 0);
            cb.setText(a.hospName(h) + "  ·  " + DataLayer.shiftsCount(n));
            cb.setOnCheckedChangeListener((v, on) -> {
                if (on) keep.add(h); else keep.remove(h);
                refresh.run();
            });
            box.addView(cb);
        }
        box.addView(hint);

        move.setPadding(a.dp(4), a.dp(12), a.dp(4), a.dp(12));
        move.setOnClickListener(v -> {
            if (keep.size() != DataLayer.MAX_PER_ROSTER) return;
            dlg.dismiss();
            move(a, roster, keep);
        });
        del.setPadding(a.dp(4), a.dp(12), a.dp(4), a.dp(12));
        del.setOnClickListener(v -> {
            if (keep.size() != DataLayer.MAX_PER_ROSTER) return;
            dlg.dismiss();
            confirmDelete(a, roster, keep, counts);
        });
        TextView later = a.tv(Loc.s(R.string.chooser_later), 15, sk().muted, false);
        later.setPadding(a.dp(4), a.dp(12), a.dp(4), a.dp(12));
        later.setOnClickListener(v -> dlg.dismiss());
        box.addView(move);
        box.addView(del);
        box.addView(later);
        refresh.run();
        dlg.setCancelable(true);
        dlg.show();
    }

    /**
     * Moves every hospital the user did not keep to new rosters, four at most each. One commit, and no shift,
     * target or unit key is touched: only the roster number of the hospitals (and their tracks) changes.
     */
    static void move(DataLayer a, int roster, Set<Integer> keep) {
        List<Integer> extras = new ArrayList<>();
        for (int h : hospitalsOf(a, roster)) if (!keep.contains(h)) extras.add(h);
        SharedPreferences.Editor e = a.sp.edit();
        int next = Collections.max(a.rosters()) + 1;
        int inGroup = 0;
        for (int h : extras) {
            if (inGroup == DataLayer.MAX_PER_ROSTER) { next++; inGroup = 0; }
            moveOne(a, e, h, roster, next);
            for (int t : a.allHids()) if (a.isTrack(t) && a.parentOf(t) == h) moveOne(a, e, t, roster, next);
            inGroup++;
        }
        e.apply();
        a.dbChanged();
        a.hidsC = null;
        a.render();
        Toast.makeText(a, Loc.s(R.string.chooser_moved), Toast.LENGTH_SHORT).show();
    }

    /** One record leaves this roster and joins the new one; every other roster it was in is left alone. */
    static void moveOne(DataLayer a, SharedPreferences.Editor e, int h, int from, int to) {
        List<Integer> rs = new ArrayList<>(a.rostersOf(h));
        rs.remove(Integer.valueOf(from));
        if (!rs.contains(to)) rs.add(to);
        DataLayer.setRosters(e, h, rs);
    }

    static void confirmDelete(final MainActivity a, final int roster, final Set<Integer> keep, final int[] counts) {
        // the last dialog before an irreversible delete says what will go: one line per hospital, with the shifts
        // it carries and its second track's, which used to be deleted without being counted
        StringBuilder body = new StringBuilder(Loc.s(R.string.chooser_delete_body));
        for (int h : hospitalsOf(a, roster)) {
            if (keep.contains(h)) continue;
            int n = counts[h] + (a.trackOf(h) >= 0 ? counts[a.trackOf(h)] : 0);
            body.append('\n').append("• ").append(a.hospNameBase(h)).append(" — ").append(DataLayer.shiftsCount(n));
        }
        new Dlg.Builder(a)
                .setTitle(Loc.s(R.string.chooser_delete_title))
                .setMessage(body.toString())
                .setPositiveButton(Loc.s(R.string.chooser_delete), (d, w) -> {
                    // one transaction: a crash halfway used to leave some hospitals gone and some kept
                    a.db().begin();
                    boolean ok = false;
                    boolean shared = false;
                    try {
                        for (int h : hospitalsOf(a, roster)) {
                            if (keep.contains(h)) continue;
                            // a hospital another roster still holds stays, and he is told: the record is one thing
                            // for every roster (D6)
                            if (a.sharedHosp(h)) { shared = true; continue; }
                            for (int t : a.allHids()) if (a.isTrack(t) && a.parentOf(t) == h) a.deleteHospital(t);
                            a.deleteHospital(h);
                        }
                        ok = true;
                    } finally {
                        a.db().end(ok);
                    }
                    if (shared) android.widget.Toast.makeText(a, Loc.s(R.string.hosp_shared), android.widget.Toast.LENGTH_LONG).show();
                    a.render();
                })
                .setNeutralButton(Loc.s(R.string.sb_save_now), (d, w) -> a.backup())
                .setNegativeButton(Loc.s(R.string.s8), null)
                .show();
    }
}
