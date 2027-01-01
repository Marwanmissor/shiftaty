package com.marwan.shifts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * The third review, held by the line that fixes each item: one count for the meter and the ring, a card edge wherever
 * the separation guard asks for one, and a hero step that comes from the look instead of a literal.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xxhdpi")
public class ThirdReviewTest {

    private static String src(String name) throws Exception {
        return new String(java.nio.file.Files.readAllBytes(
                new java.io.File("src/main/java/com/marwan/shifts/" + name).toPath()), "UTF-8");
    }

    @Test public void theMeterAndTheRingCountTheSameShifts() throws Exception {
        String s = src("TodayScreen.java");
        assertTrue("the bar counts what the ring counts",
                s.contains("new HospitalMeter.Bar(a, at.roster > 0 ? at.counted() / at.roster : 0"));
        assertTrue("and the strip",
                s.contains("new HospitalMeter.Strip(a, (int) Math.round(at.counted())"));
        assertTrue("and the gauge",
                s.contains("new HospitalMeter.Gauge(a, at.roster > 0 ? at.counted() / at.roster : 0"));
        assertTrue("and the words it says out loud",
                s.contains("DataLayer.numLoc(at.counted()) + \" / \" + DataLayer.numLoc(at.roster)"));
        assertFalse("no meter reads attended while the ring counts the leave",
                s.contains("at.attended / at.roster"));
    }

    @Test public void cardsKeepTheirEdgeWhereTheGuardAsksForOne() throws Exception {
        String t = src("TodayScreen.java");
        assertTrue("a stacked card takes the look's line when the guard asks for one",
                t.contains("a.box(sk().card, UiKit.guardBorderDp() > 0 ? sk().line : 0, sk().m.radius)"));
        assertTrue("and the panel takes the look's corner, line and guard",
                t.contains("Glass.solidBox(sk().m.radius, UiKit.al(0x0C, sk().txt), "
                        + "UiKit.guardBorderDp() > 0 ? sk().line : 0, UiKit.guardBorderDp())"));
        String u = src("UiKit.java");
        assertFalse("a card's edge no longer follows the look's bordered flag",
                u.contains("(M.bordered ? skin().line : 0)"));
        assertTrue("it follows the separation guard",
                u.contains("stroke != 0 ? stroke : (guardBorderDp() > 0 ? skin().line : 0)"));
    }

    @Test public void theHeroStepComesFromTheLook() throws Exception {
        assertTrue("applyTheme sets the hero from the layout with the rest of the scale",
                src("UiKit.java").contains("T_HERO = lay.display;"));
    }

    @Test public void aLeaveCarriesNoCountdown() throws Exception {
        String s = src("TodayScreen.java");
        assertTrue("the countdown is drawn only for a shift he works",
                s.contains("if (!ShiftStore.noWork(sh.length > 2 ? sh[2] : 0)) {"));
        assertTrue("and the countdown sits inside that guard",
                s.indexOf("live(head, () -> countdown(sh, day)") > s.indexOf("if (!ShiftStore.noWork("));
        assertTrue("with the guard closing right under it",
                s.contains("nowAt <= endAt2 ? endAt2 : 0L);\n        }"));
    }

    @Test public void theCountdownReadsTheOneClock() throws Exception {
        assertTrue("countdown takes its now from PeriodAgg, not from a second clock",
                src("TodayScreen.java").contains(
                        "Calendar now = Calendar.getInstance();\n        now.setTimeInMillis(PeriodAgg.now());"));
    }

    @Test public void theBadgeInkIsReadAgainstItsOwnFill() throws Exception {
        String s = src("TodayScreen.java");
        assertTrue("the badge's word is inked on the colour the badge is filled with",
                s.contains("f(word, UiKit.T_MICRO, UiKit.inkOnSolid(badgeBg), true)"));
        assertFalse("and not with the theme's ground, which was dark on a dark fill",
                s.contains("f(word, UiKit.T_MICRO, sk().bg, true)"));
    }

    @Test public void theNextShiftIsLookedUpOnce() throws Exception {
        String s = src("TodayScreen.java");
        assertTrue("one lookup answers both the shift and its day",
                s.contains("ShiftRef nx = findNextShift(td);"));
        assertFalse("the same search is not run a second time for the day",
                s.contains("shiftBlock(nx, nextShiftDay(td), td)"));
    }

    @Test public void theNewRosterButtonIsInkedForItsOwnFill() throws Exception {
        String s = src("SetupScreen.java");
        assertTrue("the footer's button inks with btnInk of the fill it is drawn on",
                s.contains("a.tv(Loc.s(R.string.roster_start_shifts), UiKit.T_BODY, a.btnInk(goFill), true)"));
        assertTrue("and takes the app's filled button shape", s.contains("go.setBackground(a.btn(goFill));"));
        assertFalse("not the theme's on-accent ink on a solid fill",
                s.contains("Loc.s(R.string.roster_start_shifts), UiKit.T_BODY, sk().onAcc"));
    }

    @Test public void theHospitalStepScrollsOnASmallScreen() throws Exception {
        String s = src("SetupScreen.java");
        // the step scrolls in the activity's one scroll view: a ScrollView inside a ScrollView swallows or strangles
        // the scroll on Android, and this page is drawn inside a.sv
        assertFalse("no second scroll view is nested in the page",
                s.contains("android.widget.ScrollView sv = new android.widget.ScrollView(a);"));
        assertTrue("the body takes its own height", s.contains("page.addView(body, new LinearLayout.LayoutParams(-1, -2));"));
        assertTrue("and the page wraps it instead of being cut to a viewport",
                s.contains("root.addView(page, new LinearLayout.LayoutParams(-1, -2));"));
        assertFalse("and it is no longer cut to a fixed viewport",
                s.contains("Math.max(dp(320), viewport)"));
    }

    @Test public void theLeadChevronIsItsOwnRun() throws Exception {
        assertTrue("an arrow is drawn in its own direction, not the paragraph's",
                src("SetupScreen.java").contains("Loc.ltrRun(leadChev);"));
    }

    @Test public void anEmptyRosterSaysSoOnTheWidget() throws Exception {
        String s = src("ShiftWidget.java");
        assertTrue("the first row says the roster is empty instead of drawing a blank beside «النهاردة»",
                s.contains("word.length() == 0 && !anyWork && i == 0 ? Loc.s(R.string.widget_none) : word"));
    }

    @Test public void theWidgetsErrorRowTitlesItself() throws Exception {
        String s = src("ShiftWidget.java");
        int from = s.indexOf("if (d.dbError) {");
        String branch = s.substring(from, s.indexOf("return rv;", from));
        assertTrue("the unreadable-roster row names the app",
                branch.contains("rv.setTextViewText(R.id.w_title, Loc.s(R.string.app_name));"));
        assertTrue("and inks that name on its own card",
                branch.contains("rv.setTextColor(R.id.w_title, pal[5]);"));
    }

    @Test public void theWidgetsGlassFollowsTheSkin() throws Exception {
        String s = src("ShiftWidget.java");
        assertTrue("the surface is opaque where the skin says the ground is black",
                s.contains("float glassAlpha = skin.amoled ? 1f : 0.62f;"));
        assertTrue("and the ground is read from the same skin",
                s.contains("rv.setInt(R.id.w_bg, \"setColorFilter\", skin.amoled ? 0xFF000000 : bg);"));
        assertFalse("THEME_MERGE_NIGHT is amoled too, and the theme id missed it",
                s.contains("themeId == UiKit.THEME_AMOLED"));
    }

    @Test public void theAutoSizeRangeIsARange() throws Exception {
        String s = src("UiKit.java");
        assertTrue("autosizing only where the step is above the 9sp floor, which otherwise throws on Android 8 and up",
                s.contains("if (android.os.Build.VERSION.SDK_INT >= 26 && step > 9) {"));
        int guard = s.indexOf("if (android.os.Build.VERSION.SDK_INT >= 26 && step > 9) {");
        int call = s.indexOf("v.setAutoSizeTextTypeUniformWithConfiguration(9, step, 1", guard);
        assertTrue("and the name's own call sits inside that guard", call > guard);
    }

    @Test public void theParallaxIsOffWhereNothingIsDrawn() throws Exception {
        assertTrue("a tab change on a look that draws no aurora sets the shift instead of animating it",
                src("UiKit.java").contains("if (!MotionFx.on(getContext())) { shift = to; invalidate(); return; }"));
    }

    @Test public void theBadgeCountsWhatTheRingCounts() throws Exception {
        assertTrue("the badge beside the ring prints the counted figure",
                src("HospitalMeter.java").contains("DataLayer.countedOf(at)"));
        String d = src("DataLayer.java");
        assertTrue("through one function, on the same plain roster",
                d.contains("static String countedOf(Attendance at) {"));
        assertTrue("which prints at.counted(), not at.attended",
                d.contains("unitNum(at.counted()), unitNum(at.roster)"));
    }

    @Test public void theSheetAndTheZoomFollowTheMotionRule() throws Exception {
        String s = src("UiKit.java");
        assertTrue("the sheet goes at once where motion is off",
                s.contains("if (!MotionFx.on(UiKit.this)) { closing = true; try { super.dismiss(); } catch (Exception e) {} return; }"));
        assertTrue("and so does the zoom",
                s.split("if \\(!MotionFx.on\\(UiKit.this\\)\\) \\{ closing = true;", -1).length - 1 == 2);
        assertTrue("and the zoom does not spring in where motion is off",
                s.contains("if (!MotionFx.on(UiKit.this)) { dv.setAlpha(1f); dv.setScaleX(1f); dv.setScaleY(1f);"));
    }

    @Test public void theThemeCrossfadeIsOffWhereMotionIsOff() throws Exception {
        assertTrue("a theme switch takes no snapshot and runs no crossfade where motion is off",
                src("MainActivity.java").contains("if (bmp == null || !MotionFx.on(this)) {"));
    }

    @Test public void theFullScreenGroundIsTheThemes() throws Exception {
        String s = src("UiKit.java");
        assertTrue("the reader's window takes the theme's ground",
                s.contains("w.setBackgroundDrawable(new ColorDrawable(skin().bg));"));
        assertFalse("not a fixed black that flashes on every light theme",
                s.contains("w.setBackgroundDrawable(new ColorDrawable(0xFF000000));"));
    }

    @Test public void theTickBoxDoesNotAllocateOnEveryDraw() throws Exception {
        String s = src("UiKit.java");
        assertTrue("one paint for the box", s.contains("final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);"));
        assertTrue("and one path for the tick", s.contains("final Path tickPath = new Path();"));
        assertFalse("nothing is built inside onDraw", s.contains("            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);"));
    }

    @Test public void theDeadHelpersAreGone() throws Exception {
        String t = src("TodayScreen.java");
        assertFalse("nextShift has no caller since the card looks the shift up once", t.contains("int[] nextShift(Calendar td)"));
        assertFalse("and neither has nextShiftDay", t.contains("Calendar nextShiftDay(Calendar td)"));
        String u = src("UiKit.java");
        assertFalse("UiKit.fillForWhite", u.contains("static int fillForWhite(int color)"));
        assertFalse("UiKit.hi", u.contains("static int hi(int c, float f)"));
        assertFalse("UiKit.rad", u.contains("float[] rad(int tl, int tr, int br, int bl)"));
        assertFalse("UiKit.surf", u.contains("android.graphics.drawable.Drawable surf(int radiusDp, int colour, float alpha)"));
    }
}
