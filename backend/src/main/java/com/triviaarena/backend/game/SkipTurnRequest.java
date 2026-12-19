package com.triviaarena.backend.game;

/** Names whose turn to skip, so a double click doesn't skip the next one too. */
public record SkipTurnRequest(String team) {}
