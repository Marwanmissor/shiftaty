package com.marwan.shifts;

/**
 * A yes or no answer handed back later: the switch reports what he set, and the update reports whether it opened
 * the installer. java.util.function.Consumer is API 24 and the app runs from 21 with no desugaring, so the places
 * it was used would have died with NoClassDefFoundError on Android 5 and 6. One method, no behaviour.
 */
interface BoolCb {
    void call(boolean v);
}
