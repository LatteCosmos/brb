package com.lattecosmos.brb.domain;

/** How much of a manual status he gets to see. I choose this every time I set a status. */
public enum Privacy {
    /** "Doing LeetCode 🧩 · back in 30 min" (+ my note) */
    DETAILED,
    /** "In focus mode 🎧 · back in 30 min" */
    VAGUE,
    /** "Busy for a bit ⏳ · back in 30 min" */
    TIME_ONLY
}
