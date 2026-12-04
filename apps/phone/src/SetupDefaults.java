package org.ocp3.callpilot;

/** Recommendations only fill missing preferences; an explicit false always wins. */
final class SetupDefaults {
    static boolean recommended(Boolean stored){return stored==null||stored;}
    static boolean needsIntroduction(Boolean overlay,Boolean phoneKey){return overlay==null||phoneKey==null;}
}
