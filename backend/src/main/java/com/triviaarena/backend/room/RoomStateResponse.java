package com.triviaarena.backend.room;

import java.util.Comparator;
import java.util.List;

/** Everything a client needs to draw the lobby. Sent to every client whenever the room changes. */
public record RoomStateResponse(
        long version,
        String roomCode,
        String gameName,
        GameMode mode,
        boolean hostPlays,
        int expectedPlayers,
        int teamCount,
        TeamAssignment assignment,
        LobbyStage stage,
        boolean readyToStart,
        boolean hasScreen,
        List<PlayerView> players,
        List<TeamView> teams) {

    public record PlayerView(
            String id, String nickname, boolean isHost, boolean playing, boolean connected, Integer teamNumber,
            String teamName) {}

    public record TeamView(int number, String name, String captainId) {}

    /** Takes a consistent snapshot; a higher {@code version} is always the newer state. */
    public static RoomStateResponse of(Room room) {
        synchronized (room) {
            return snapshot(room);
        }
    }

    private static RoomStateResponse snapshot(Room room) {
        RoomSettings settings = room.getSettings();
        List<PlayerView> players = room.getPlayers().values().stream()
                .sorted(Comparator.comparingLong(Player::getJoinOrder))
                .map(player -> new PlayerView(
                        player.getId(),
                        player.getNickname(),
                        player.getId().equals(room.getHostPlayerId()),
                        player.isPlaying(),
                        player.isConnected(),
                        player.getTeamNumber(),
                        room.teamNameOf(player)))
                .toList();
        List<TeamView> teams = room.getTeams().stream()
                .map(team -> new TeamView(team.getNumber(), team.getName(), team.getCaptainPlayerId()))
                .toList();
        return new RoomStateResponse(
                room.nextStateVersion(),
                room.getCode(),
                settings.gameName(),
                settings.mode(),
                settings.hostPlays(),
                room.getExpectedPlayers(),
                settings.teamCount(),
                settings.assignment(),
                room.getStage(),
                room.isReadyToStart(),
                room.hasScreen(),
                players,
                teams);
    }
}
