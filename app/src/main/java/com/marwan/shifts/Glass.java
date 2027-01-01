package com.marwan.shifts;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;
import android.graphics.drawable.Drawable;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

/**
 * "Liquid glass" design system: translucent surfaces with a lit rim, a soft coloured caustic and a top
 * highlight, spring motion, and a few custom views (tab bar with a draggable lens, segmented control,
 * progress ring, bar chart). Everything is drawn with plain Canvas calls, no libraries.
 */
final class Glass {

    /** The look resolved when the theme was applied: the surfaces are drawn from it, never from a static field. */
    static UiKit.Skin sk() { return UiKit.skin(); }
    private Glass() {}

    static float D = 3f;
    static int dp(float v) { return (int) (v * D + 0.5f); }
    static int al(int a, int c) { return (a << 24) | (c & 0xFFFFFF); }
    static int mixWhite(int c, float t) { return Color.rgb((int) (Color.red(c) * (1 - t) + 255 * t), (int) (Color.green(c) * (1 - t) + 255 * t), (int) (Color.blue(c) * (1 - t) + 255 * t)); }
    static int deeper(int c, float f) { return Color.rgb((int) (Color.red(c) * f), (int) (Color.green(c) * f), (int) (Color.blue(c) * f)); }

    // ---------- motion ----------
    /** Damped oscillation that settles on 1: gives the springy, liquid overshoot. */
    static class Spring implements android.animation.TimeInterpolator {
        final float damp, freq;
        Spring(float damp, float freq) { this.damp = damp; this.freq = freq; }
        @Override public float getInterpolation(float t) {
            if (t <= 0f) return 0f;
            if (t >= 1f) return 1f;
            return (float) (1.0 - Math.exp(-damp * t) * Math.cos(2.0 * Math.PI * freq * t));
        }
    }
    static final Spring SPRING = new Spring(6.5f, 1.4f);
    static final Spring SOFT = new Spring(8f, 0.9f);

    /**
     * Press feedback: shrinks on touch, springs back on release, and does not consume the touch. The rule lives in
     * MotionFx now, so a phone in power save and the themes that must not glow answer the finger without moving.
     */
    static void press(final View v) { MotionFx.press(v); }

    /** Rise-and-settle entrance used for cards and rows. */
    static void enter(View v, int delay) {
        // Entering twice must still bring the view in. MainActivity.render() brings every direct child of a page root
        // in after the screen has built it, and a screen that also brings one of its own children in ended up
        // animating that child twice: the second call read back the zero the first had just written and animated the
        // tile to nothing. It kept its full size and kept taking taps, and drew no pixels - the blank «Team // 08»
        // tile and the blank tasbih tile on the beta build. So: restart the animation, and never target nothing.
        // The timing is MotionFx's: a page is readable in a quarter of a second and its last row is never far behind.
        MotionFx.enter(v, delay);
    }
    /** Pop-in for small items such as calendar cells. */
    static void pop(View v, int delay) {
        v.animate().cancel();
        final float a0 = v.getAlpha() <= 0f ? 1f : v.getAlpha();
        if (!MotionFx.on(v.getContext())) { v.setAlpha(a0); v.setScaleX(1f); v.setScaleY(1f); return; }
        v.setAlpha(0f); v.setScaleX(0.9f); v.setScaleY(0.9f);
        v.animate().alpha(a0).scaleX(1f).scaleY(1f).setStartDelay(Math.min(MotionFx.MAX_STAGGER, Math.max(0, delay)))
                .setDuration(MotionFx.NORMAL).setInterpolator(MotionFx.EASE_OUT).withLayer().start();
    }
    /** A quick swell and settle: confirms that a cell or card just changed. */
    static void bump(final View v) {
        if (v == null) return;
        v.animate().cancel();
        v.setScaleX(1f); v.setScaleY(1f);
        v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        if (!MotionFx.on(v.getContext())) return;
        v.animate().scaleX(1.14f).scaleY(1.14f).setDuration(110).setInterpolator(new DecelerateInterpolator()).withEndAction(() ->
            v.animate().scaleX(1f).scaleY(1f).setDuration(MotionFx.NORMAL).setInterpolator(MotionFx.EASE_OUT).start()).start();
    }

    interface Fmt { String f(double v); }
    /** Number that ticks up from zero. */

    // ---------- surfaces ----------
    /** Frosted glass panel. `accent` tints the caustic and the rim; `strength` 0..1 is how opaque it is. */
    static class Surface extends Drawable {
        final float r; final int accent; final float strength;
        final Paint pf = new Paint(Paint.ANTI_ALIAS_FLAG), pr = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        final float sw = dp(1);
        Surface(float rPx, int accent, float strength) {
            this.r = rPx; this.accent = accent; this.strength = strength;
            pr.setStyle(Paint.Style.STROKE); pr.setStrokeWidth(sw);
        }
        @Override protected void onBoundsChange(Rect b) {
            float w = b.width(), h = b.height();
            if (w <= 0 || h <= 0) return;
            boolean light = UiKit.LIGHT;
            int base = sk().card;
            // One flat fill, and nothing over it. The surface used to be four layers - a vertical gradient, a radial
            // tint of the accent, a top gloss and a lit rim - which is what made a card read as a plastic lid (the
            // sealed plan's flat pass). What is left is the card's own colour, opaque in every look that is not glass
            // so nothing behind it tints it; the glass look keeps the wash it had, because its card is a wash over the
            // aurora and an opaque card there would put the aurora out.
            boolean gl = UiKit.glass(UiKit.CUR);
            int fill;
            if (gl) fill = light ? al(0x8C, 0xFFFFFF) : al(Math.round(0x1C + 0x12 * strength), base);
            else fill = base;
            pf.setShader(null);
            pf.setColor(fill);
            // the border is the only other thing this surface draws, and only where a guard asked for one
            pr.setShader(null);
            pr.setColor(sk().line);
        }
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            rf.set(b.left + sw / 2, b.top + sw / 2, b.right - sw / 2, b.bottom - sw / 2);
            // the corner is the look's own, capped under half the box: a glass surface can no longer come out as a
            // capsule because the caller passed a radius taller than the thing it draws (his rule, 27 December)
            float rr = cornerFor(b.width(), b.height());
            c.drawRoundRect(rf, rr, rr, pf);
            // no gloss and no lit rim: a card is a flat surface, and the line that separates it is the one a guard
            // decided on rather than a highlight painted on every card in the app
            if (UiKit.guardBorderDp() > 0) c.drawRoundRect(rf, rr, rr, pr);
        }
        /**
         * The corner this surface draws at: the look's own, capped under half the height so an elongated box can never
         * end in a half circle - and left alone when the box is square, because a circle is a shape of its own and the
         * calendar's marked day is one (his rule, 27 December).
         */
        float cornerFor(float w, float h) {
            // a circle is only a circle while the box is actually square: at the largest font a day cell grows taller
            // than it is wide, and half the short side then draws a vertical pill (his frame, 27 December)
            return Math.abs(w - h) < 1f ? Math.min(r, h / 2f) : Math.min(r, Math.min(w, h) * 0.3f);
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    /** Solid, glossy "liquid" colour (selected pills, shift cells): gradient body, top gloss, lit rim, soft bottom shade. */
    static class Accent extends Drawable {
        final float r; final int color;
        final Paint pf = new Paint(Paint.ANTI_ALIAS_FLAG), pgl = new Paint(Paint.ANTI_ALIAS_FLAG), pr = new Paint(Paint.ANTI_ALIAS_FLAG), ps = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        final float sw = dp(1);
        /** A direction row fills flat, so the gloss pass has nothing to draw and must not draw at all. */
        final boolean flatFill = sk().m.flat;
        Accent(float rPx, int color) {
            this.r = rPx; this.color = color;
            pr.setStyle(Paint.Style.STROKE); pr.setStrokeWidth(sw);
            ps.setStyle(Paint.Style.STROKE); ps.setStrokeWidth(sw * 2f);
        }
        @Override protected void onBoundsChange(Rect b) {
            float w = b.width(), h = b.height();
            if (w <= 0 || h <= 0) return;
            // A direction row draws a flat fill: the white the gradient mixed in took the label down to 3.9:1, and
            // the sheets fill these flat anyway. The old six keep their gloss.
            if (flatFill) { pf.setShader(null); pf.setColor(color); }
            else {
                pf.setShader(new LinearGradient(b.left, b.top, b.right * 0.9f + b.left * 0.1f, b.bottom, new int[]{mixWhite(color, 0.22f), color, deeper(color, 0.78f)}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                pgl.setShader(new LinearGradient(0, b.top, 0, b.top + h * 0.58f, 0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            }
            pr.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom, new int[]{0xB3FFFFFF, 0x26FFFFFF, 0x4DFFFFFF}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            ps.setShader(new LinearGradient(0, b.bottom - h * 0.35f, 0, b.bottom, 0x00000000, 0x33000000, Shader.TileMode.CLAMP));
        }
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            rf.set(b.left + sw / 2, b.top + sw / 2, b.right - sw / 2, b.bottom - sw / 2);
            float rr = cornerFor(b.width(), b.height());
            c.drawRoundRect(rf, rr, rr, pf);
            if (!flatFill) c.drawRoundRect(rf, rr, rr, pgl);
            // the rim and the bottom shadow are strokes of this drawable's own: they ask the switch too, or a
            // selected chip keeps the border the shape pass was meant to take off
            if (UiKit.guardBorderDp() > 0) {
                c.drawRoundRect(rf, rr, rr, ps);
                c.drawRoundRect(rf, rr, rr, pr);
            }
        }
        /**
         * The corner this surface draws at: the look's own, capped under half the height so an elongated box can never
         * end in a half circle - and left alone when the box is square, because a circle is a shape of its own and the
         * calendar's marked day is one (his rule, 27 December).
         */
        float cornerFor(float w, float h) {
            // the short side, not the height: a day cell at the largest font is taller than it is wide, and capping by
            // the height still left its corner at two thirds of half - a pill to the eye (his frame, 27 December)
            return Math.abs(w - h) < 1f ? Math.min(r, h / 2f) : Math.min(r, Math.min(w, h) * 0.3f);
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    static Drawable surface(int radiusDp, int accent, float strength) {
        // the caller's radius, not a floor: the floor is what kept every control a capsule after its corner was set
        return new Surface(dp(radiusDp), accent, strength);
    }
    static Drawable accent(int radiusDp, int color) { return new Accent(dp(radiusDp), color); }

    /** A plain panel: one fill, one rule, no gradient and no rim. A flat direction draws every surface this way. */
    /**
     * The bar's corner, one rule for every path that draws it: the look's own, capped so a wide bar cannot become a
     * capsule. The glass path used to pass a fixed 18 while the flat path read the look, so five of the six looks
     * drew the same bar.
     */
    static int barCorner() { return sk().m.flat && UiKit.squared() ? 0 : Math.min(18, sk().m.radius); }
    /** The open tab's block inside the bar: the look's corner, capped tighter because the block is smaller. */
    static int lensCorner() { return Math.min(14, sk().m.radius); }
    /** The segment's track: the look's corner, capped so the track stays a track. */
    static int trackCorner() { return sk().m.flat && UiKit.squared() ? 0 : Math.min(22, sk().m.radius); }

    /**
     * A gradient box whose corner is clamped to a share of its own short side as it is laid out. A GradientDrawable
     * takes one radius and keeps it whatever the box does, so a cell that grows taller at the largest font turned its
     * circle into a vertical pill; this one asks the box each time it is laid out.
     */
    static class Capped extends android.graphics.drawable.GradientDrawable {
        final float share;
        float asked = -1;
        Capped(float share) { this.share = share; }
        @Override public void setCornerRadius(float r) { asked = r; super.setCornerRadius(r); }
        /** The corner it will draw on a box of this size: what a test must read, since the drawn one is the capped one. */
        float cornerFor(float w, float h) {
            if (asked <= 0) return 0;
            boolean square = Math.abs(w - h) <= 1;
            return Math.min(asked, square ? h / 2f : Math.min(w, h) * share);
        }
        @Override protected void onBoundsChange(android.graphics.Rect b) {
            if (asked > 0) {
                // a square box keeps its circle (a marked day is one), an elongated box is capped by its short side -
                // the same rule the glass surfaces follow, so a cell's fill and its ring cannot be two shapes
                boolean square = Math.abs(b.width() - b.height()) <= 1;
                float cap = square ? b.height() / 2f : Math.min(b.width(), b.height()) * share;
                super.setCornerRadius(Math.min(asked, cap));
            }
            super.onBoundsChange(b);
        }
    }

    /**
     * A fill whose corner is the look's own and can never reach half the height of what it is drawn on. His definition,
     * 27 December: a capsule is an element whose ends are half circles, and he wants none of them on a surface, a row,
     * a button or a chip. The corner is read from the box as it is drawn, so no site can hand in a radius that turns a
     * five-dp track into a pill, and a long row still takes the look's own scale.
     */
    static class Soft extends Drawable {
        final int fill, stroke, strokeDp;
        final RectF rf = new RectF();
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Soft(int fill, int stroke, int strokeDp) {
            this.fill = fill; this.stroke = stroke; this.strokeDp = strokeDp;
            p.setStyle(Paint.Style.FILL);
        }
        /** The corner this fill draws at: the look's own, capped well under half so no box can end in a half circle. */
        float cornerFor(float w, float h) {
            return Math.abs(w - h) < 1f ? Math.min(dp(sk().m.radius), h / 2f)
                    : Math.min(dp(sk().m.radius), Math.max(dp(1), Math.min(w, h) * 0.3f));
        }
        @Override public void draw(Canvas c) {
            float r = cornerFor(rf.width(), rf.height());
            p.setStyle(Paint.Style.FILL);
            p.setColor(fill);
            c.drawRoundRect(rf, r, r, p);
            if (strokeDp > 0) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(strokeDp);
                p.setColor(stroke);
                c.drawRoundRect(rf, r, r, p);
            }
        }
        @Override protected void onBoundsChange(android.graphics.Rect b) { rf.set(b); }
        @Override public void setAlpha(int alpha) { p.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { p.setColorFilter(cf); invalidateSelf(); }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    static Drawable solidBox(int radiusDp, int fill, int stroke, int strokeDp) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(fill);
        // the radius is the caller's, not a floor: SOFT_RADIUS turned every chip into a capsule whatever it asked
        // for, which is the shape he asked to be rid of (his pick, 26 December)
        d.setCornerRadius(dp(radiusDp));
        int w = UiKit.guardBorderDp();
        if (stroke != 0 && w > 0) d.setStroke(Math.max(1, dp(Math.max(strokeDp, w))), stroke);
        return d;
    }
    /** Very faint glass for empty calendar cells and list rows. */
    /** A faint panel takes the caller's radius like every other surface: the floor here was the last thing keeping a
     *  sharp look's month grid as round as a soft one's. */
    static Drawable faint(int radiusDp) { return new Surface(dp(radiusDp), sk().frost, 0f); }

    // ---------- tab bar with a lens you can drag ----------
    /**
     * One virtual child per tab. A bar drawn as a single view is one opaque node to TalkBack, so the tabs cannot be
     * focused and a double tap lands on nothing; this gives each label its own node, its own click and its own name.
     */
    static final class TabsA11y extends AccessibilityNodeProvider {
        interface Src { int sel(); void pick(int i); }
        /** Which end the host draws its first label on. The bar is right-to-left in both languages; a segment follows
         * the language. Asked on every call, because a language switch redraws these views without rebuilding them. */
        interface Dir { boolean firstOnRight(); }
        private final View host; private final String[] labels; private final Src src; private final Dir dir;

        TabsA11y(View host, String[] labels, Src src, Dir dir) {
            this.host = host; this.labels = labels; this.src = src; this.dir = dir;
        }

        private android.graphics.Rect bounds(int i) {
            int w = host.getWidth(), h = host.getHeight(), n = labels.length;
            float tw = w / (float) n;
            // the focus box follows what the host actually draws. One rectangle served both: the bar's order was
            // hard-coded right-to-left, which is right for the bar in both languages and wrong for a segment, which
            // mirrors with the language - in English TalkBack's rectangle sat on the other cell (Gemini, 90)
            int left = dir.firstOnRight() ? Math.round(w - (i + 1) * tw) : Math.round(i * tw);
            int right = Math.round(left + tw);
            return new android.graphics.Rect(left, 0, right, h);
        }

        @Override public AccessibilityNodeInfo createAccessibilityNodeInfo(int id) {
            if (id == View.NO_ID) {
                AccessibilityNodeInfo root = AccessibilityNodeInfo.obtain(host);
                host.onInitializeAccessibilityNodeInfo(root);
                root.setClassName("android.widget.TabWidget");
                for (int i = 0; i < labels.length; i++) root.addChild(host, i);
                return root;
            }
            if (id < 0 || id >= labels.length) return null;
            AccessibilityNodeInfo n = AccessibilityNodeInfo.obtain(host, id);
            n.setSource(host, id);
            n.setParent(host);
            n.setPackageName(host.getContext().getPackageName());
            n.setClassName("android.widget.Button");
            n.setText(labels[id]);
            n.setContentDescription(labels[id]);
            n.setSelected(id == src.sel());
            n.setClickable(true);
            n.setEnabled(true);
            n.setFocusable(true);
            n.setBoundsInParent(bounds(id));
            n.addAction(AccessibilityNodeInfo.ACTION_CLICK);
            return n;
        }

        @Override public boolean performAction(int id, int action, Bundle args) {
            if (id >= 0 && id < labels.length && action == AccessibilityNodeInfo.ACTION_CLICK) {
                src.pick(id);
                return true;
            }
            return false;
        }
    }

    /**
     * The bar's own surface, one flat drawable for the three modes: the card under the tabs (docked), a hairline along
     * the top edge, and the 3dp accent rail that says the bar is here. No gradient, no glass, no shadow - a bar is a
     * strip of the page, and the only thing it adds is the line that separates it and the accent that marks it.
     */
    static final class BarSurface extends android.graphics.drawable.Drawable {
        /** No fill, the card's own colour, or the page's ground: the work order gives the transparent bar sk().bg. */
        static final int NONE = 0, CARD = 1, GROUND = 2;
        final int fill;
        final boolean hairline;
        final int radiusDp;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), e = new Paint(Paint.ANTI_ALIAS_FLAG),
                rail = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        BarSurface(int fill, boolean hairline, int radiusDp) {
            this.fill = fill; this.hairline = hairline; this.radiusDp = radiusDp;
            e.setStyle(Paint.Style.STROKE);
            e.setStrokeWidth(dp(1));
        }
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            if (b.width() <= 0 || b.height() <= 0) return;
            // the corner is the look's own, capped at 30% of the short side like every other surface, so the floating
            // tray reads as a soft square and never as a capsule
            float rr = Math.min(dp(radiusDp), Math.min(b.width(), b.height()) * 0.3f);
            r.set(b.left, b.top, b.right, b.bottom);
            if (fill != NONE) {
                // the transparent bar paints the page's ground rather than nothing: a bar with no fill at all lets the
                // page's own rows show through the labels, which is a collision and not a look (his frame, 28 December)
                p.setShader(null);
                p.setColor(fill == CARD ? sk().card : sk().bg);
                c.drawRoundRect(r, rr, rr, p);
            }
            if (hairline) {
                e.setColor(sk().line);
                if (rr > 0) c.drawRoundRect(r, rr, rr, e);
                else c.drawLine(b.left, b.top + dp(0.5f), b.right, b.top + dp(0.5f), e);
            }
            // the accent rail: the bar's one colour, at its top edge
            rail.setShader(null); rail.setColor(sk().acc);
            c.save();
            if (rr > 0) {
                android.graphics.Path clip = new android.graphics.Path();
                clip.addRoundRect(r, rr, rr, android.graphics.Path.Direction.CW);
                c.clipPath(clip);
            }
            c.drawRect(b.left, b.top, b.right, b.top + dp(3), rail);
            c.restore();
        }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    static class TabBar extends View {
        interface OnTab { void pick(int i); }
        final String[] labels; final int n; int sel; final OnTab cb;
        Runnable onReselect;
        float lensX, stretch = 1f, grab = 0f;
        float startX; boolean dragging;
        ValueAnimator lensAnim, grabAnim;
        final float[] bounce = new float[8];
        final Paint ip = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rt = new RectF();
        Drawable lens;
        TabBar(Context c, String[] labels, int sel, OnTab cb) {
            super(c);
            this.labels = labels; this.n = labels.length; this.sel = sel; this.cb = cb;
            ip.setStyle(Paint.Style.STROKE); ip.setStrokeCap(Paint.Cap.ROUND); ip.setStrokeJoin(Paint.Join.ROUND); ip.setStrokeWidth(dp(2));
            tp.setTextAlign(Paint.Align.CENTER); tp.setTextSize(labelSize());
            tp.setTypeface(Fonts.ui(true));
            setBackground(bar());
            // the tabs are the accessible things here, each with its own name; the bar itself is only their row
            setContentDescription(null);
            setFocusable(true);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
            final TabsA11y a11y = new TabsA11y(this, labels, new TabsA11y.Src() {
                @Override public int sel() { return sel; }
                @Override public void pick(int i) { choose(i); }
            }, () -> true);   // the bar does not mirror: its first tab is on the right in both languages
            setAccessibilityDelegate(new AccessibilityDelegate() {
                @Override public AccessibilityNodeProvider getAccessibilityNodeProvider(View h) { return a11y; }
            });
        }
        /**
         * 12 sp at the default system size, larger when he has turned text up, and capped so it still fits the 68 dp
         * bar: a label that ignores the system size is unreadable for the people who need it raised.
         */
        float labelSize() {
            float fs = getResources().getConfiguration().fontScale;
            return Math.min(dp(15f), Math.max(dp(12f), dp(12f) * fs));
        }
        /** A tab picked by finger or by TalkBack: the same lens move, haptic and callback either way. */
        void choose(int i) {
            if (i == sel) return;
            sel = i; bump(i);
            performHapticFeedback(android.os.Build.VERSION.SDK_INT >= 21 ? HapticFeedbackConstants.CLOCK_TICK : HapticFeedbackConstants.VIRTUAL_KEY);
            cb.pick(i);
            animateLens(cx(sel));
            invalidate();
        }
        /** New labels in place, for a language switch that must not restart the app. */
        void setLabels(String[] l) {
            for (int i = 0; i < labels.length && i < l.length; i++) labels[i] = l[i];
            invalidate();
        }
        float tabW() { return getWidth() / (float) n; }
        /**
         * The first tab sits at the same edge in both languages (his voice note, 24 December): the bar does not
         * mirror, so «اليوم» is in the same place whether he is reading Arabic or English. The order is fixed, and a
         * thumb that has learned where a tab is does not have to learn it again in the other language.
         */
        float cx(int i) { return getWidth() - (i + 0.5f) * tabW(); }
        int idxAt(float x) { int i = (int) ((getWidth() - x) / tabW()); return Math.max(0, Math.min(n - 1, i)); }
        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            float lw = tabW() * 0.94f, lh = h - dp(10);
            lens = lensDrawable();
            lens.setBounds((int) (-lw / 2), (int) (-lh / 2), (int) (lw / 2), (int) (lh / 2));
            if (!dragging && (lensAnim == null || !lensAnim.isRunning())) lensX = cx(sel);
        }
        /** Rebuild the glass surfaces after a theme change: their gradients are cached per bounds. */
        /** A direction with square corners draws its bar as a ruled strip of cells, not a floating glass pill.
         *  It is asked at draw time: a theme switched in place hands the same bar a different shape. */
        boolean square() { return UiKit.squared(); }
        android.graphics.drawable.Drawable bar() {
            // The bar's surface is the look's own answer now (work order 90, section 4, and the sealed plan's three
            // modes). His note of 27 December - transparent, no card, no glass, no scrim, and give the bar edges - is
            // the floating mode, and it is the one every look drew until the modes existed; he chose the modes when
            // the two were put to him, so a look that asks for DOCKED or TRANSPARENT gets the full-width bar.
            LayoutSpec.NavBarMode m = UiKit.skin() != null ? UiKit.skin().spec.nav : LayoutSpec.NavBarMode.FLOATING_FLAT;
            switch (m) {
                case DOCKED_FLAT:      return new BarSurface(BarSurface.CARD, true, 0);
                case TRANSPARENT_FLAT: return new BarSurface(BarSurface.GROUND, false, 0);
                // the floating tray is a matte panel with a line round it and the accent rail above: a tray, not
                // a see-through strip, which is what the work order asks for and what makes it read as one thing
                default:               return new BarSurface(BarSurface.CARD, true, Ctrl.chipRadius());
            }
        }
        /** The open tab's block: a soft accent on a flat direction, a glass lens on the others. */
        android.graphics.drawable.Drawable lensDrawable() {
            // the open tab is marked by a soft accent block at the look's own corner, not a glass capsule: the gloss
            // under the label was the bright white that washed the icon and the word out (his video, 27 December)
            return solidBox(lensCorner(), sk().accSoft, 0, 0);
        }
        void refresh() {
            setBackground(bar());
            int w = getWidth(), h = getHeight();
            if (w > 0 && h > 0) {
                float lw = tabW() * 0.94f, lh = h - dp(10);
                lens = lensDrawable();
                lens.setBounds((int) (-lw / 2), (int) (-lh / 2), (int) (lw / 2), (int) (lh / 2));
                lensX = cx(sel);
            }
            invalidate();
        }
        void setSelected(int i, boolean animate) {
            if (i == sel && !dragging) return;
            sel = i;
            bump(i);
            if (animate) animateLens(cx(i)); else { lensX = cx(i); invalidate(); }
        }
        void bump(final int i) {
            if (!MotionFx.on(getContext())) { bounce[i] = 0f; invalidate(); return; }
            ValueAnimator b = ValueAnimator.ofFloat(0.3f, 0f);
            b.setDuration(MotionFx.NORMAL); b.setInterpolator(MotionFx.EASE_OUT);
            b.addUpdateListener(a -> { bounce[i] = (Float) a.getAnimatedValue(); invalidate(); });
            b.start();
        }
        void animateLens(final float to) {
            if (lensAnim != null) lensAnim.cancel();
            // no motion: the block is under the tab he opened, at once
            if (!MotionFx.on(getContext())) { lensX = to; stretch = 1f; invalidate(); return; }
            final float from = lensX;
            lensAnim = ValueAnimator.ofFloat(0f, 1f);
            lensAnim.setDuration(MotionFx.NORMAL); lensAnim.setInterpolator(MotionFx.STANDARD);
            lensAnim.addUpdateListener(a -> {
                float f = (Float) a.getAnimatedValue();
                lensX = from + (to - from) * f;
                stretch = 1f + 0.18f * Math.min(1f, Math.abs(to - lensX) / Math.max(1f, tabW()));
                invalidate();
            });
            lensAnim.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(android.animation.Animator x) { lensX = to; stretch = 1f; invalidate(); }
            });
            lensAnim.start();
        }
        void grab(float to) {
            if (grabAnim != null) grabAnim.cancel();
            if (!MotionFx.on(getContext())) { grab = 0f; invalidate(); return; }
            grabAnim = ValueAnimator.ofFloat(grab, to);
            grabAnim.setDuration(to > grab ? MotionFx.PRESS_DOWN : MotionFx.PRESS_UP); grabAnim.setInterpolator(MotionFx.EASE_OUT);
            grabAnim.addUpdateListener(a -> { grab = (Float) a.getAnimatedValue(); invalidate(); });
            grabAnim.start();
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            float x = e.getX();
            if (a == MotionEvent.ACTION_DOWN) {
                startX = x; dragging = false;
                getParent().requestDisallowInterceptTouchEvent(true);
                grab(1f);
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                return true;
            } else if (a == MotionEvent.ACTION_MOVE) {
                if (!dragging && Math.abs(x - startX) > dp(8)) { dragging = true; if (lensAnim != null) lensAnim.cancel(); }
                if (dragging) {
                    float lo = tabW() / 2, hi = getWidth() - tabW() / 2;
                    lensX = Math.max(lo, Math.min(hi, x));
                    stretch = 1.1f;
                    invalidate();
                }
                return true;
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                int i = a == MotionEvent.ACTION_CANCEL ? sel : idxAt(dragging ? lensX : x);
                dragging = false;
                grab(0f);
                if (i != sel) {
                    sel = i; bump(i);
                    performHapticFeedback(android.os.Build.VERSION.SDK_INT >= 21 ? HapticFeedbackConstants.CLOCK_TICK : HapticFeedbackConstants.VIRTUAL_KEY);
                    cb.pick(i);
                } else if (a == MotionEvent.ACTION_UP) { performClick(); if (onReselect != null) onReselect.run(); }
                animateLens(cx(sel));
                return true;
            }
            return true;
        }
        @Override public boolean performClick() { return super.performClick(); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w == 0) return;
            if (lens != null && !square()) {
                c.save();
                c.translate(lensX, h / 2f);
                c.scale(stretch * (1f + 0.07f * grab), 1f + 0.05f * grab);
                lens.draw(c);
                c.restore();
            }
            if (!Ctrl.on() && square()) {
                // the ruled bar marks the open tab with a rule of the accent along its top edge, and a hairline
                // between the cells, the way the sheet's printed strip does
                float tw = tabW();
                android.graphics.Paint pr = ip;
                pr.setStyle(android.graphics.Paint.Style.FILL);
                pr.setColor(UiKit.solid(sk().cyan));
                // the rule sits on the lens centre, the same centre the icons light from, so it lands on the open
                // tab in either reading direction; placing it by a left-to-right column put it one cell off in Arabic
                c.drawRect(lensX - tw / 2f, 0, lensX + tw / 2f, dp(3), pr);
                pr.setColor(sk().line);
                for (int i = 1; i < n; i++) c.drawRect(i * tw, 0, i * tw + dp(1), h, pr);
                pr.setStyle(android.graphics.Paint.Style.STROKE);
            }
            int active = UiKit.LIGHT ? UiKit.txtOn(sk().cyan) : sk().cyan;
            for (int i = 0; i < n; i++) {
                // the tab nearest the lens lights up, so the icon follows the finger while dragging
                boolean on = Math.abs(lensX - cx(i)) < tabW() * 0.5f;
                float s = dp(22) * (1f + bounce[i]) * (on ? 1.06f : 1f);
                int col = on ? active : sk().muted;
                ip.setColor(col);
                float cx = cx(i), cy = h * 0.37f;
                icon(c, i, cx, cy, s);
                tp.setColor(col);
                tp.setTypeface(Fonts.ui(on));
                float size = labelSize();
                tp.setTextSize(size);
                while (size > dp(9) && tp.measureText(labels[i]) > tabW() * 0.92f) { size -= dp(0.5f); tp.setTextSize(size); }
                c.drawText(labels[i], cx, h * 0.8f, tp);
            }
        }
        void icon(Canvas c, int i, float cx, float cy, float s) {
            float r = s / 2f;
            switch (i) {
                case 0: // today: clock
                    c.drawCircle(cx, cy, r, ip);
                    c.drawLine(cx, cy, cx, cy - r * 0.55f, ip);
                    c.drawLine(cx, cy, cx + r * 0.42f, cy + r * 0.22f, ip);
                    break;
                case 1: // calendar
                    rt.set(cx - r, cy - r * 0.8f, cx + r, cy + r);
                    c.drawRoundRect(rt, r * 0.3f, r * 0.3f, ip);
                    c.drawLine(cx - r, cy - r * 0.15f, cx + r, cy - r * 0.15f, ip);
                    c.drawLine(cx - r * 0.5f, cy - r * 1.1f, cx - r * 0.5f, cy - r * 0.55f, ip);
                    c.drawLine(cx + r * 0.5f, cy - r * 1.1f, cx + r * 0.5f, cy - r * 0.55f, ip);
                    break;
                case 2: // bars
                    c.drawLine(cx - r * 0.65f, cy + r * 0.9f, cx - r * 0.65f, cy + r * 0.1f, ip);
                    c.drawLine(cx, cy + r * 0.9f, cx, cy - r * 0.9f, ip);
                    c.drawLine(cx + r * 0.65f, cy + r * 0.9f, cx + r * 0.65f, cy - r * 0.35f, ip);
                    break;
                default: // tools: 2x2 rounded squares
                    float g = r * 0.12f, q = r * 0.34f;
                    for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) {
                        float x0 = cx + (a == 0 ? -r + g : g), y0 = cy + (b == 0 ? -r + g : g);
                        rt.set(x0, y0, x0 + r - g, y0 + r - g);
                        c.drawRoundRect(rt, q, q, ip);
                    }
            }
        }
    }

    // ---------- segmented control ----------
    static class Segment extends View {
        interface OnPick { void pick(int i); }
        final String[] labels; final int[] colors; final int n; int sel; final OnPick cb;
        float lensX; ValueAnimator anim;
        boolean square() { return UiKit.squared(); }
        final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        Drawable lens;
        Segment(Context c, String[] labels, int[] colors, int sel, OnPick cb) {
            super(c);
            this.labels = labels; this.colors = colors; this.n = labels.length; this.sel = sel; this.cb = cb;
            tp.setTextAlign(Paint.Align.CENTER); tp.setTextSize(dp(14)); tp.setTypeface(Fonts.ui(true));
            if (Ctrl.on()) setBackground(Ctrl.segTrack());
            else if (sk().m.flat) setBackground(solidBox(trackCorner(), sk().card,
                    sk().line, Math.max(1, sk().m.rule)));
            else setBackground(surface(trackCorner(), sk().cyan, 0.45f));
            final TabsA11y a11y = new TabsA11y(this, labels, new TabsA11y.Src() {
                @Override public int sel() { return sel; }
                @Override public void pick(int i) { choose(i); }
            }, () -> UiKit.RTL);   // the same rule cx() draws by, read live so a language switch moves the box too
            setAccessibilityDelegate(new AccessibilityDelegate() {
                @Override public AccessibilityNodeProvider getAccessibilityNodeProvider(View h) { return a11y; }
            });
        }
        /** A cell picked by finger or by TalkBack: the same lens move and callback either way. */
        void choose(int i) {
            if (i == sel || i < 0 || i >= n) { performClick(); return; }
            sel = i;
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            lens = segLens(i);
            lens.setBounds((int) (-(tabW() - dp(6)) / 2), (int) (-(getHeight() - dp(6)) / 2f), (int) ((tabW() - dp(6)) / 2), (int) ((getHeight() - dp(6)) / 2f));
            final float from = lensX, to = cx(i);
            if (anim != null) anim.cancel();
            // the app's own timing, and none at all when the phone asks for less motion: the lens is a mark of what is
            // chosen, so it has to be in the right place even when it is not allowed to travel there
            if (!MotionFx.on(getContext())) { lensX = to; invalidate(); cb.pick(i); return; }
            anim = ValueAnimator.ofFloat(0f, 1f);
            anim.setDuration(MotionFx.NORMAL); anim.setInterpolator(MotionFx.EASE_OUT);
            anim.addUpdateListener(a -> { lensX = from + (to - from) * (Float) a.getAnimatedValue(); invalidate(); });
            anim.start();
            cb.pick(i);
        }
        /** New labels in place, for a language switch that must not restart the app. */
        void setLabels(String[] l) {
            for (int i = 0; i < labels.length && i < l.length; i++) labels[i] = l[i];
            invalidate();
        }
        float tabW() { return getWidth() / (float) n; }
        /** The same rule as the tab bar: the first choice sits where the reader starts. */
        float cx(int i) { return UiKit.RTL ? getWidth() - (i + 0.5f) * tabW() : (i + 0.5f) * tabW(); }
        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            lens = segLens(sel);
            lens.setBounds((int) (-(tabW() - dp(6)) / 2), (int) (-(h - dp(6)) / 2f), (int) ((tabW() - dp(6)) / 2), (int) ((h - dp(6)) / 2f));
            lensX = cx(sel);
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                choose(Math.max(0, Math.min(n - 1, (int) ((UiKit.RTL ? getWidth() - e.getX() : e.getX()) / tabW()))));
            }
            return true;
        }
        @Override public boolean performClick() { return super.performClick(); }
        /** The chosen cell: a solid block of its colour on a flat direction, a glass lens on the others. */
        Drawable segLens(int i) {
            if (Ctrl.on()) return Ctrl.segLens(colors[i]);
            return sk().m.flat ? solidBox(Math.min(19, sk().m.radius), UiKit.solid(colors[i]), 0, 0)
                    : accent(19, UiKit.solid(colors[i]));
        }
        @Override protected void onDraw(Canvas c) {
            if (getWidth() == 0 || lens == null) return;
            if (square()) {
                // the sheet's two cells: the chosen one is a solid block of its colour, a hairline divides them
                float tw = tabW();
                fp.setStyle(Paint.Style.FILL);
                fp.setColor(UiKit.solid(colors[sel]));
                // the block sits on the same centre the lens uses, so it lands under the chosen label in either
                // reading direction
                c.drawRect(lensX - tw / 2, 0, lensX + tw / 2, getHeight(), fp);
                fp.setColor(sk().line);
                for (int i = 1; i < n; i++) { float x = getWidth() - i * tw; c.drawRect(x, 0, x + dp(1), getHeight(), fp); }
            } else { c.save(); c.translate(lensX, getHeight() / 2f); lens.draw(c); c.restore(); }
            for (int i = 0; i < n; i++) {
                boolean on = i == sel;
                tp.setColor(Ctrl.on() ? Ctrl.segInk(colors[i], on)
                        : on ? UiKit.inkOnSolid(UiKit.solid(colors[i])) : sk().muted);
                c.drawText(labels[i], cx(i), getHeight() / 2f + tp.getTextSize() * 0.35f, tp);
            }
        }
    }

    // ---------- progress ring ----------
    static class Ring extends View {
        double done, planned; int tg; boolean req; String label, sub; float prog = 1f;
        /** Arc colour when the caller wants a plain one instead of the theme sweep. 0 keeps the sweep. */
        int arcColor = 0;
        /** Ink and track for a ring drawn inside another palette's card, as the preset picker does. 0 keeps the skin's. */
        int inkColor = 0, trackColor = 0;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), t = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        SweepGradient sweep; int sweepFor = 0; float sweepSize = 0;
        Ring(Context c, double done, double planned, int tg, boolean req, String label, String sub) {
            super(c);
            this.done = done; this.planned = planned; this.tg = tg; this.req = req; this.label = label; this.sub = sub;
            // a flat end on the arc: the round cap made a half-drawn ring read as a full one at its head
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.BUTT);
            t.setTextAlign(Paint.Align.CENTER);
        }
        // no endless animator: the ring used to run one for a pulse nothing in its drawing ever read, which redrew it
        // sixty times a second for the whole time it was on screen (the sealed plan's Ring item). The one animation it
        // keeps is sweepIn, which draws the arc once.
        void sweepIn(long delay) {
            if (!MotionFx.on(getContext())) { prog = 1f; invalidate(); return; }
            prog = 0f;
            ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
            // half a second: a ring still filling after that is a number he has to wait for
            va.setDuration(500); va.setStartDelay(Math.min(MotionFx.MAX_STAGGER, delay)); va.setInterpolator(new DecelerateInterpolator(2.2f));
            va.addUpdateListener(a -> { prog = (Float) a.getAnimatedValue(); invalidate(); });
            va.start();
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), sw = w * 0.115f, pad = sw * 1.2f;
            r.set(pad, pad, w - pad, h - pad);
            int main = req ? sk().mag : sk().green, alt = req ? sk().aur3 : sk().cyan;
            p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw);
            p.setColor(trackColor != 0 ? trackColor
                    : al(UiKit.LIGHT ? 0x18 : 0x1F, UiKit.LIGHT ? 0x000000 : 0xFFFFFF));
            cv.drawArc(r, 0, 360, false, p);
            float tt = Math.max(1, tg);
            float pa = (float) Math.min(1.0, planned / tt) * 360f * prog, da = (float) Math.min(1.0, (req ? planned : done) / tt) * 360f * prog;
            if (!req && pa > 0) { p.setColor(al(0x55, alt)); cv.drawArc(r, -90, pa, false, p); }
            if (da > 0 && arcColor != 0) {
                p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(sw); p.setColor(arcColor);
                cv.drawArc(r, -90, da, false, p);
            } else if (da > 0) {
                if (sweep == null || sweepFor != main || sweepSize != w) {
                    sweep = new SweepGradient(w / 2f, h / 2f, new int[]{alt, main, mixWhite(main, 0.35f)}, new float[]{0f, 0.6f, 1f});
                    sweepFor = main; sweepSize = w;
                }
                cv.save();
                cv.rotate(-90, w / 2f, h / 2f);
                p.setShader(null);
                p.setShader(sweep); p.setStrokeWidth(sw);
                cv.drawArc(r, 0, da, false, p);
                cv.restore();
                p.setShader(null);
                // bright head dot
                double ang = Math.toRadians(-90 + da);
                float hx = (float) (w / 2f + r.width() / 2f * Math.cos(ang)), hy = (float) (h / 2f + r.height() / 2f * Math.sin(ang));
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF); cv.drawCircle(hx, hy, sw * 0.32f, p);
            }
            t.setColor(inkColor != 0 ? inkColor : sk().txt); t.setTypeface(Fonts.title());
            // the figure inside the ring is on the app's scale like every other figure: the numeral step, and never
            // more than the ring's own width allows. A small ring keeps the micro step it already drew at; the big
            // one-hospital ring used to draw its number a fifth of its own width, which came out larger than the
            // numeral step beside it
            t.setTextSize(dp(UiKit.T_NUM) <= w * 0.21f ? dp(UiKit.T_NUM) : dp(UiKit.T_MICRO));
            // the figure sits on the ring's own centre line, and only drops when there is really a line under it: an
            // empty subtitle is not a subtitle
            boolean hasSub = sub != null && sub.length() > 0;
            cv.drawText(label, w / 2f, h / 2f + w * (hasSub ? 0.03f : 0.07f), t);
            if (hasSub) { t.setTypeface(Typeface.DEFAULT); t.setColor(sk().muted); t.setTextSize(Math.max(dp(UiKit.T_MICRO), w * 0.095f)); cv.drawText(sub, w / 2f, h / 2f + w * 0.17f, t); }
        }
    }

    // ---------- bars ----------
    static class Bars extends View {
        final double[] v; final String[] lab; final int color; double max; float prog = 1f;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), t = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        Bars(Context c, double[] v, String[] lab, int color) {
            super(c);
            this.v = v; this.lab = lab; this.color = color;
            for (double x : v) max = Math.max(max, x);
            if (max <= 0) max = 1;
            t.setTextAlign(Paint.Align.CENTER);
        }
        void growIn(long delay) {
            if (!MotionFx.on(getContext())) { prog = 1f; invalidate(); return; }
            prog = 0f;
            ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
            // the app's own ease-out: a bar that grows with a spring overshoots its value and reads as more than it is
            va.setDuration(450); va.setStartDelay(Math.min(MotionFx.MAX_STAGGER, delay)); va.setInterpolator(MotionFx.EASE_OUT);
            va.addUpdateListener(a -> { prog = (Float) a.getAnimatedValue(); invalidate(); });
            va.start();
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            int n = v.length;
            if (n == 0 || w == 0) return;
            float slot = w / n, bw = slot * 0.56f, top = dp(18), bottom = h - dp(18);
            for (int i = 0; i < n; i++) {
                // the axis follows the reading direction: the first week on the right in Arabic, on the left in
                // English, where a time axis that ran right to left read backwards
                float cx = UiKit.RTL ? w - (i + 0.5f) * slot : (i + 0.5f) * slot;
                float bh = (float) (v[i] / max) * (bottom - top) * Math.max(0f, prog);
                bh = Math.max(bh, v[i] > 0 ? dp(6) * Math.min(1f, Math.max(0f, prog)) : 0);
                r.set(cx - bw / 2, bottom - bh, cx + bw / 2, bottom);
                // a flat bar in every look: a gradient built inside onDraw is a shader allocated on every frame, and
                // the sealed plan's flat pass takes the gloss off the bars as it takes it off every other surface
                p.setShader(null); p.setColor(color);
                // the bar's end is the look's own corner, capped so a bar stays a bar: the old test asked whether
                // the app's corner was zero through a floored helper, so every look drew the same rounded end
                float br = Math.min(bw * 0.3f, dp(sk().m.radius)); c.drawRoundRect(r, br, br, p);
                p.setShader(null);
                if (v[i] > 0) {
                    t.setColor(sk().txt); t.setTextSize(dp(11)); t.setTypeface(Fonts.ui(true));
                    c.drawText(UiKit.hrs(v[i]), cx, Math.max(dp(12), bottom - bh - dp(5)), t);
                }
                t.setColor(sk().muted); t.setTextSize(dp(10)); t.setTypeface(Fonts.ui(false));
                c.drawText(lab[i], cx, h - dp(3), t);
            }
        }
    }
}
