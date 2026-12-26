package com.marwan.shifts;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * «شارك التطبيق»: the permanent download link as a code a friend can scan, plus the link itself and the two ways to
 * pass it on. The code is drawn from a finished matrix (QrData), so it stays sharp at any size and the app needs no
 * QR library and no internet to show it.
 */
class ShareApp {

    /** The look resolved when the theme was applied: read from the skin, never from a static field. */
    UiKit.Skin sk() { return UiKit.skin(); }
    /** The permanent link: every release replaces Shiftaty.apk, so this address never changes. */
    static final String LINK = "https://github.com/Marwanmissor/shiftaty/releases/latest/download/Shiftaty.apk";

    private final MainActivity a;
    ShareApp(MainActivity a) { this.a = a; }

    int dp(int v) { return Glass.dp(v); }

    /** The code itself: dark modules on white, with the four-module quiet zone scanners need. */
    static class Code extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Code(Context c) { super(c); setContentDescription(Loc.s(R.string.sh_title)); }

        @Override protected void onMeasure(int w, int h) {
            int s = Math.min(MeasureSpec.getSize(w), MeasureSpec.getSize(h));
            if (s <= 0) s = (int) (200 * getResources().getDisplayMetrics().density);
            setMeasuredDimension(s, s);
        }

        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            int n = QrData.N + 8;                       // 4 modules of quiet zone on each side
            float m = Math.min(w, h) / (float) n;
            float ox = (w - m * n) / 2f, oy = (h - m * n) / 2f;
            p.setColor(Color.WHITE);
            cv.drawRect(ox, oy, ox + m * n, oy + m * n, p);
            p.setColor(0xFF000000);
            for (int y = 0; y < QrData.N; y++)
                for (int x = 0; x < QrData.N; x++)
                    if (QrData.dark(x, y))
                        cv.drawRect(ox + (x + 4) * m, oy + (y + 4) * m, ox + (x + 5) * m, oy + (y + 5) * m, p);
        }
    }

    void open() {
        LinearLayout box = a.dialogBox();
        final android.app.AlertDialog dlg = a.styled(box);
        TextView title = a.tv(Loc.s(R.string.sh_title), 19, sk().txt, true);
        box.addView(title);
        TextView sub = a.tv(Loc.s(R.string.sh_sub), 12, sk().muted, false);
        sub.setPadding(0, dp(3), 0, dp(12));
        box.addView(sub);

        android.widget.FrameLayout plate = new android.widget.FrameLayout(a);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(sk().m.radius));
        plate.setBackground(bg);
        int side = Math.min(dp(230), a.getResources().getDisplayMetrics().widthPixels - dp(90));
        Code code = new Code(a);
        android.widget.FrameLayout.LayoutParams clp = new android.widget.FrameLayout.LayoutParams(side, side, Gravity.CENTER);
        clp.setMargins(dp(12), dp(12), dp(12), dp(12));
        plate.addView(code, clp);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
        plp.gravity = Gravity.CENTER_HORIZONTAL;
        box.addView(plate, plp);

        TextView link = a.tv(LINK, 11, sk().acc, false);
        link.setGravity(Gravity.CENTER);
        link.setPadding(0, dp(12), 0, dp(4));
        box.addView(link);
        TextView note = a.tv(Loc.s(R.string.sh_note), 11, sk().muted, false);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, 0, 0, dp(12));
        box.addView(note);

        LinearLayout row = new LinearLayout(a);
        TextView copy = a.tv(Loc.s(R.string.sh_copy), 13, sk().onAcc, true);
        copy.setGravity(Gravity.CENTER);
        GradientDrawable cg = new GradientDrawable();
        cg.setColor(sk().acc);
        cg.setCornerRadius(dp(sk().m.radiusPill));
        copy.setBackground(cg);
        copy.setPadding(dp(8), dp(12), dp(8), dp(12));
        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Shiftaty", LINK));
            copy.setText(Loc.s(R.string.sh_copied));
        });
        a.pressFx(copy);
        TextView send = a.tv(Loc.s(R.string.sh_send), 13, sk().txt, true);
        send.setGravity(Gravity.CENTER);
        GradientDrawable sg = new GradientDrawable();
        sg.setColor(Color.TRANSPARENT);
        sg.setCornerRadius(dp(sk().m.radiusPill));
        sg.setStroke(dp(1), sk().line);
        send.setBackground(sg);
        send.setPadding(dp(8), dp(12), dp(8), dp(12));
        send.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, Loc.s(R.string.sh_message) + "\n" + LINK);
            a.chooser(i, R.string.sh_title);
        });
        a.pressFx(send);
        LinearLayout.LayoutParams w1 = new LinearLayout.LayoutParams(0, -2, 1);
        w1.setMarginEnd(dp(6));
        row.addView(copy, w1);
        row.addView(send, new LinearLayout.LayoutParams(0, -2, 1));
        box.addView(row);

        dlg.show();
        dlg.getWindow().setLayout(a.dialogWidth(0.92f), -2);
    }

    /** Kept for the notification-free path: the raw link, if anything else needs it. */
}
