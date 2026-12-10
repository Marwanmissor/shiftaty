package com.marwan.shifts;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;

/**
 * The two dialogs that hold his work, hosted the way the framework can rebuild them: the day sheet and the
 * period's target. Both used to be plain dialogs owned by the activity, so a rotation threw them away and he had
 * to open the day again and pick the shift again. A DialogFragment is re-created by the framework after the phone
 * turns, with the state it was shown with, so the sheet comes back on the same day, the same shift and the same
 * hospital, and the target comes back with the numbers he had typed but not saved.
 *
 * The sheet also keeps its own copy of what it is showing. Reading it back from the activity only works while the
 * activity is still attached, and the framework can ask for the state when it is not: the copy is what the save
 * reads, so an open sheet cannot lose what he had picked on that path.
 */
public class SheetFragment extends DialogFragment {
    static final String TAG = "sheet";
    static final String A_KIND = "kind", A_DAY = "day", A_SELKIND = "selKind", A_SELHOSP = "selHosp",
            A_HOSP = "hosp", A_TYPED_SHIFTS = "typedShifts", A_TYPED_HOURS = "typedHours", A_LAST_HOURS = "lastHours";
    static final String DAY = "day", TARGET = "target";

    /** The day sheet's selection, kept here as well as in the activity. */
    int selKind = -1, selHosp = 0;
    /** The target sheet's two fields, kept for the save: they are built once, and live as long as the activity. */
    EditText shiftsField, hoursField;
    boolean lastHours;
    /** What this sheet last knew he had typed, so a save that lands before the fields exist still carries it. */
    String typedShifts, typedHours;

    /** The day sheet for one day key; rKind/rHosp are the shift it should open on, -1 for whatever the day holds. */
    static SheetFragment day(String key, int rKind, int rHosp) {
        SheetFragment f = new SheetFragment();
        Bundle b = new Bundle();
        b.putString(A_KIND, DAY);
        b.putString(A_DAY, key);
        b.putInt(A_SELKIND, rKind);
        b.putInt(A_SELHOSP, rHosp);
        f.setArguments(b);
        return f;
    }

    /** The period target of one hospital. */
    static SheetFragment target(int h) {
        SheetFragment f = new SheetFragment();
        Bundle b = new Bundle();
        b.putString(A_KIND, TARGET);
        b.putInt(A_HOSP, h);
        f.setArguments(b);
        return f;
    }

    boolean isDay() {
        Bundle a = getArguments();
        return a != null && DAY.equals(a.getString(A_KIND, ""));
    }

    /** The activity the sheet belongs to, or null while a rotation is replacing it, or after it has gone. */
    MainActivity act() {
        Activity a = getActivity();
        return a instanceof MainActivity ? (MainActivity) a : null;
    }

    /** The activity tells the sheet what it is showing, every time the body is drawn. */
    void selection(int kind, int hosp) { selKind = kind; selHosp = hosp; }

    /** The target's two fields, so the save reads them even when the activity is already detached. */
    void watchTarget(EditText shifts, EditText hours) { shiftsField = shifts; hoursField = hours; }

    @Override public Dialog onCreateDialog(Bundle state) {
        MainActivity m = act();
        Bundle a = getArguments();
        if (m == null || a == null) return super.onCreateDialog(state);
        if (!isDay()) {
            LinearLayout box = m.dialogBox();
            AlertDialog dlg = m.styled(box);
            if (state != null) {
                typedShifts = state.getString(A_TYPED_SHIFTS);
                typedHours = state.getString(A_TYPED_HOURS);
                lastHours = state.getBoolean(A_LAST_HOURS, false);
            }
            m.fillTarget(this, box, dlg, a.getInt(A_HOSP, 0), typedShifts, typedHours, lastHours);
            return dlg;
        }
        // the shift he had picked inside the sheet is part of it: a rotation puts the same one back, not the one
        // the day happened to open on
        int kind = state != null ? state.getInt(A_SELKIND, -1) : a.getInt(A_SELKIND, -1);
        int hosp = state != null ? state.getInt(A_SELHOSP, 0) : a.getInt(A_SELHOSP, 0);
        return m.daySheet(this, a.getString(A_DAY, ""), kind, hosp);
    }

    @Override public void onSaveInstanceState(Bundle o) {
        super.onSaveInstanceState(o);
        MainActivity m = act();
        if (isDay()) {
            if (m != null) selection(m.selKind, m.selHosp);
            o.putInt(A_SELKIND, selKind);
            o.putInt(A_SELHOSP, selHosp);
            return;
        }
        if (m != null && m.targetShiftsField != null && m.targetHoursField != null) {
            watchTarget(m.targetShiftsField, m.targetHoursField);
            lastHours = m.targetLastHours;
        }
        if (shiftsField != null) {
            typedShifts = shiftsField.getText().toString();
            typedHours = hoursField.getText().toString();
        }
        // the fields may not be built yet when the framework asks: what this sheet already held is what the next
        // state carries, so the text the state before it carried is never dropped on the way through
        if (typedShifts != null) o.putString(A_TYPED_SHIFTS, typedShifts);
        if (typedHours != null) o.putString(A_TYPED_HOURS, typedHours);
        o.putBoolean(A_LAST_HOURS, lastHours);
    }

    @Override public void onStart() {
        super.onStart();
        Dialog d = getDialog();
        if (d == null || d.getWindow() == null) return;
        if (isDay()) {
            // the sheet docks at the foot of the screen at its full width, and has to be put there again every
            // time the fragment re-creates it
            Window w = d.getWindow();
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(getResources().getDisplayMetrics().widthPixels, -2);
        }
    }

    @Override public void onDismiss(android.content.DialogInterface d) {
        super.onDismiss(d);
        MainActivity m = act();
        if (m != null) m.sheetClosed(this);
    }
}
