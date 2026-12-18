package com.triviaarena.backend.room;

import com.triviaarena.backend.game.Board;
import java.util.List;

public record CreateRoomRequest(
        String gameName,
        GameMode mode,
        Boolean hostPlays,
        Integer expectedPlayers,
        Integer teamCount,
        TeamAssignment assignment,
        Integer answerSeconds,
        Board board,
        List<String> categories) {

    RoomSettings toSettings() {
        return new RoomSettings(
                gameName,
                mode,
                hostPlays == null || hostPlays,
                expectedPlayers == null ? 0 : expectedPlayers,
                teamCount == null ? 0 : teamCount,
                assignment,
                answerSeconds == null ? RoomSettings.DEFAULT_ANSWER_SECONDS : answerSeconds,
                board == null ? Board.CLASSIC : board,
                categories);
    }
}
