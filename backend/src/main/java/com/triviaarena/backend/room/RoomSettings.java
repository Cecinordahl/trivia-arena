package com.triviaarena.backend.room;

/** What the host chose when creating the game. Always valid: the constructor rejects anything else. */
public record RoomSettings(
        String gameName,
        GameMode mode,
        boolean hostPlays,
        int expectedPlayers,
        int teamCount,
        TeamAssignment assignment) {

    public static final int MAX_GAME_NAME_LENGTH = 40;
    public static final int MIN_TEAMS = 2;
    public static final int MAX_TEAMS = 10;
    public static final int MAX_PLAYERS = 50;

    public RoomSettings {
        gameName = gameName == null ? "" : gameName.trim();
        if (gameName.isEmpty() || gameName.length() > MAX_GAME_NAME_LENGTH) {
            throw new IllegalArgumentException("Game name must be 1-" + MAX_GAME_NAME_LENGTH + " characters");
        }
        if (mode == null) {
            throw new IllegalArgumentException("Choose single players or teams");
        }
        if (mode == GameMode.SINGLE) {
            expectedPlayers = 0;
            teamCount = 0;
            assignment = null;
        } else {
            if (teamCount < MIN_TEAMS || teamCount > MAX_TEAMS) {
                throw new IllegalArgumentException("Number of teams must be " + MIN_TEAMS + "-" + MAX_TEAMS);
            }
            if (expectedPlayers < teamCount || expectedPlayers > MAX_PLAYERS) {
                throw new IllegalArgumentException(
                        "Number of players must be at least the number of teams, and at most " + MAX_PLAYERS);
            }
            if (assignment == null) {
                throw new IllegalArgumentException("Choose random or manual team assignment");
            }
        }
    }
}
