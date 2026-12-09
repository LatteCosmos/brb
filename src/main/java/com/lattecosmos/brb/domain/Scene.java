package com.lattecosmos.brb.domain;

/** Which animation the pixel avatar plays on his page. */
public enum Scene {
    CODING, LEETCODE, STUDY, WORK, EATING, SLEEP,
    DRIVING,
    /** privacy = VAGUE: headphones on, no details */
    FOCUS,
    /** privacy = TIME_ONLY: only the countdown is shown */
    HIDDEN,
    /** a session ended a few minutes ago: "replying soon" */
    JUST_DONE,
    /** nothing set */
    IDLE;

    public static Scene of(Activity activity) {
        return Scene.valueOf(activity.name());
    }
}
