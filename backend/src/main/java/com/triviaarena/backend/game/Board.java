package com.triviaarena.backend.game;

/** A set of categories to play with. A game uses categories from one board only. */
public enum Board {
    CLASSIC("/questions/classic.json", "/questions/bonus-classic.json"),
    CHRISTMAS("/questions/christmas.json", "/questions/bonus-christmas.json");

    private final String file;
    private final String bonusFile;

    Board(String file, String bonusFile) {
        this.file = file;
        this.bonusFile = bonusFile;
    }

    String file() {
        return file;
    }

    /** Questions that don't belong to a square; one of them ends the game. */
    String bonusFile() {
        return bonusFile;
    }
}
