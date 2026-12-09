package com.lattecosmos.brb.dates;

public class DateNotFoundException extends RuntimeException {
    public DateNotFoundException() {
        super("That date plan doesn't exist (maybe it was already cancelled)");
    }
}
