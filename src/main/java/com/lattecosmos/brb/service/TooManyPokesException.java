package com.lattecosmos.brb.service;

public class TooManyPokesException extends RuntimeException {
    public TooManyPokesException() {
        super("That's a lot of pokes! Give it a few minutes 💛");
    }
}
