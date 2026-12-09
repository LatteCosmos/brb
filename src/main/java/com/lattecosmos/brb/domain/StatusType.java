package com.lattecosmos.brb.domain;

public enum StatusType {
    /** Set by me, always has an end time. */
    MANUAL,
    /** Set automatically by the iPhone "Driving" focus; open until the automation stops it. */
    DRIVING
}
