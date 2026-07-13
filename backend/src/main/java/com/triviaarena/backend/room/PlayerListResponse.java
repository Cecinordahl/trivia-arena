package com.triviaarena.backend.room;

import java.util.List;

public record PlayerListResponse(String roomCode, List<PlayerView> players) {

    public record PlayerView(String id, String nickname, boolean isHost, String teamName) {}

    public static PlayerListResponse of(Room room) {
        List<PlayerView> views = room.getPlayers().values().stream()
                .map(player -> new PlayerView(
                        player.getId(),
                        player.getNickname(),
                        player.getId().equals(room.getHostPlayerId()),
                        player.getTeamName()))
                .toList();
        return new PlayerListResponse(room.getCode(), views);
    }
}
