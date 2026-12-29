package com.marwan.shifts;

/**
 * The application every test runs in, so the suite starts on one still date instead of the day it happens to run.
 *
 * CI shares one JVM across hundreds of classes, and a date that moves under them is the class that cost two red runs
 * and a red main: a test that counts a month, or asks whether a shift has begun, answered differently depending on
 * the order it ran in and the day it ran on. The date is pinned here, once, in the same seam the app already reads.
 *
 * A test that needs the real clock says so in its own setup, and says why: AttendanceTest and AttendanceSplitTest do.
 * Nothing in the app changes, and the app itself never pins this.
 */
public class TestApp extends android.app.Application {
    @Override public void onCreate() {
        super.onCreate();
        PeriodAgg.NOW = TestClock.MID_MONTH;
    }
}
