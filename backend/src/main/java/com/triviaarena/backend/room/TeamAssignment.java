package com.triviaarena.backend.room;

public enum TeamAssignment {
    /** Shuffled by the server once the host confirms everyone has joined, so join order can't pick a team. */
    RANDOM,
    /** The host puts each player on a team. */
    MANUAL
}
