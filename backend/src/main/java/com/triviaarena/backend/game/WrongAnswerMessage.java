package com.triviaarena.backend.game;

/** Sent when a team answers the current question incorrectly (not when it runs out of time). */
public record WrongAnswerMessage(String teamName) {}
