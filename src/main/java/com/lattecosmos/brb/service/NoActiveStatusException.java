package com.lattecosmos.brb.service;

public class NoActiveStatusException extends RuntimeException {
    public NoActiveStatusException() {
        super("There is no running status to extend. Set a new one instead.");
    }
}
