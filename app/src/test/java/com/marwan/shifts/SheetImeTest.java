package com.marwan.shifts;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import android.app.AlertDialog;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A sheet a man has to type in has to accept the keyboard. The dialog theme the sheets are built on marks the window
 * ALT_FOCUSABLE_IM and asks the IME to stay hidden, so the Add-hospital sheet gave a cursor in every field and no
 * keyboard at all: a first-run user could not type his hospital's name. This reads the window the app actually
 * builds, not a setting that was meant to produce it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-w411dp-h891dp-xxhdpi")
public class SheetImeTest {

    private AlertDialog sheetWith(EditText[] out) {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        LinearLayout box = a.dialogBox();
        AlertDialog d = a.styled(box);
        EditText ar = a.field("", false);
        ar.setHint("Arabic name");
        box.addView(ar);
        // a target is a fraction field: the sheet's own box takes a half shift, and the keyboard must offer it
        EditText target = a.fieldFrac("");
        box.addView(target);
        d.show();
        out[0] = ar;
        out[1] = target;
        return d;
    }

    @Test public void theSheetWindowAcceptsTheKeyboard() {
        EditText[] f = new EditText[2];
        AlertDialog d = sheetWith(f);
        WindowManager.LayoutParams lp = d.getWindow().getAttributes();
        assertFalse("the sheet must not hold the IME off",
                (lp.flags & WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM) != 0);
        assertFalse("the sheet must be a focusable window",
                (lp.flags & WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0);
        // SOFT_INPUT_MASK_STATE is the low nibble and SOFT_INPUT_MASK_ADJUST the next: 2 and 3 mean hidden,
        // 1 in the adjust nibble is ADJUST_RESIZE
        int state = lp.softInputMode & 0x0f;
        assertTrue("the sheet must not ask the keyboard to stay hidden", state != 2 && state != 3);
        assertEquals("the sheet must resize for the keyboard", 1, (lp.softInputMode & 0xf0) >> 4);
    }

    /** The target is a count: the digits pad, and «٨٫٥» typed on it is eight and a half, never zero. */
    @Test public void theTargetFieldTakesDigitsAndReadsTheArabicComma() {
        EditText[] f = new EditText[2];
        sheetWith(f);
        int type = f[1].getInputType();
        assertEquals("the target must open the digits pad",
                InputType.TYPE_CLASS_NUMBER, type & InputType.TYPE_MASK_CLASS);
        assertTrue("the target must accept a half shift",
                (type & InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0);
        TargetCount t = TargetCount.parse("٨٫٥");
        assertEquals("eight and a half is not zero", 8.5, t.num / (double) t.den, 0.0001);
        TargetCount p = TargetCount.parse("٨,٥");
        assertEquals("the comma the pad types reads the same", 8.5, p.num / (double) p.den, 0.0001);
        assertEquals("a whole count still reads", 12.0, TargetCount.parse("١٢").num / (double) TargetCount.parse("١٢").den, 0.0001);
    }
}
