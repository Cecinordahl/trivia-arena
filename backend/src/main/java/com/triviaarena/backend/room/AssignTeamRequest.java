package com.triviaarena.backend.room;

/** {@code teamNumber} null means unassigned. */
public record AssignTeamRequest(String playerId, Integer teamNumber) {}
