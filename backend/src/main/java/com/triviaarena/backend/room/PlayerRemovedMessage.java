package com.triviaarena.backend.room;

/** Tells a player's own device that the host has removed them. */
public record PlayerRemovedMessage(String nickname) {}
