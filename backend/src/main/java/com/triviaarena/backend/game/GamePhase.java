package com.triviaarena.backend.game;

public enum GamePhase {
    SELECTION,
    QUESTION,
    /** The board is empty, and the bonus question is about to open. */
    BONUS_INTRO,
    BONUS_QUESTION,
    FINISHED
}
