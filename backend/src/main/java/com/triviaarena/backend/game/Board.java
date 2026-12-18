package com.triviaarena.backend.game;

/** A set of categories to play with. A game uses categories from one board only. */
public enum Board {
    CLASSIC("/questions/classic.json"),
    CHRISTMAS("/questions/christmas.json");

    private final String file;

    Board(String file) {
        this.file = file;
    }

    String file() {
        return file;
    }
}
