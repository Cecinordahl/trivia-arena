package com.triviaarena.backend.room;

public enum JoinCheck {
    OK("ok"),
    NOT_FOUND("No game with that code"),
    INVALID_NAME("Name must be 1-" + RoomService.MAX_NICKNAME_LENGTH + " characters"),
    NAME_TAKEN("Someone in this game already has that name"),
    LOCKED("This game has already started");

    private final String message;

    JoinCheck(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
