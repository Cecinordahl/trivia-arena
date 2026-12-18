package com.triviaarena.backend.room;

public enum LobbyStage {
    /** Players are joining. */
    WAITING,
    /** Teams mode only: the host confirmed the players; teams are being assigned and named. Joining is closed. */
    TEAMS,
    /** The game is running. Joining is closed. */
    STARTED,
    /** The whole board has been played. */
    FINISHED
}
