package com.triviaarena.backend.room;

public record CreateRoomRequest(
        String gameName,
        GameMode mode,
        Boolean hostPlays,
        Integer expectedPlayers,
        Integer teamCount,
        TeamAssignment assignment) {

    RoomSettings toSettings() {
        return new RoomSettings(
                gameName,
                mode,
                hostPlays == null || hostPlays,
                expectedPlayers == null ? 0 : expectedPlayers,
                teamCount == null ? 0 : teamCount,
                assignment);
    }
}
