package com.triviaarena.backend.room;

/** The player key is a secret kept by the player's browser, which proves it is the same player coming back. */
public record JoinRequest(String nickname, String playerKey) {}
