package com.triviaarena.backend.room;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class RoomService {

    static final int MAX_NICKNAME_LENGTH = 20;
    static final int MAX_TEAM_NAME_LENGTH = 24;

    // Excludes visually ambiguous characters (0/O, 1/I).
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 4;

    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public Room createRoom(RoomSettings settings) {
        String code;
        Room room;
        do {
            code = generateCode();
            room = new Room(code, settings);
        } while (rooms.putIfAbsent(code, room) != null);
        return room;
    }

    public boolean roomExists(String code) {
        return rooms.containsKey(code);
    }

    public Optional<Room> getRoom(String code) {
        return Optional.ofNullable(rooms.get(code));
    }

    public JoinCheck checkJoin(String code, String nickname, String playerKey) {
        Room room = rooms.get(code);
        if (room == null) {
            return JoinCheck.NOT_FOUND;
        }
        synchronized (room) {
            return check(room, normalize(nickname), playerKey);
        }
    }

    /**
     * The first player becomes the host. A player whose connection dropped can come back under the same name, even
     * after joining has closed. With the same player key they can do so before the server has noticed the drop.
     */
    public Optional<Player> joinRoom(String code, String nickname, String sessionId, String playerKey) {
        Room room = rooms.get(code);
        if (room == null) {
            return Optional.empty();
        }
        String name = normalize(nickname);
        synchronized (room) {
            if (check(room, name, playerKey) != JoinCheck.OK) {
                return Optional.empty();
            }
            Optional<Player> returning = findByName(room, name);
            if (returning.isPresent()) {
                returning.get().reconnect(sessionId, playerKey);
                return returning;
            }
            boolean isHost = room.getHostPlayerId() == null;
            boolean playing = !isHost || room.getSettings().hostPlays();
            Player player = new Player(
                    UUID.randomUUID().toString(), name, sessionId, playerKey, playing, room.nextSequence());
            room.getPlayers().put(player.getId(), player);
            if (isHost) {
                room.setHostPlayerId(player.getId());
            }
            return Optional.of(player);
        }
    }

    /** Shows the game on a shared screen, at any stage. Returns false if there is no such game. */
    public boolean watchRoom(String code, String sessionId) {
        Room room = rooms.get(code);
        if (room == null) {
            return false;
        }
        room.addScreen(sessionId);
        return true;
    }

    /** Host only, while players are joining in teams mode. */
    public boolean setExpectedPlayers(String code, String hostId, int count) {
        return withTeamsRoom(code, hostId, LobbyStage.WAITING, room -> {
            if (count < room.getSettings().teamCount() || count > RoomSettings.MAX_PLAYERS) {
                return false;
            }
            room.setExpectedPlayers(count);
            return true;
        });
    }

    /**
     * Host confirms that everyone has joined. Closes joining and moves on to teams; with random assignment the
     * players are shuffled onto teams now, so the order people joined in decides nothing.
     */
    public boolean confirmPlayers(String code, String hostId) {
        return withTeamsRoom(code, hostId, LobbyStage.WAITING, room -> {
            int playing = room.playingPlayers().size();
            if (playing < room.getExpectedPlayers() || playing < room.getSettings().teamCount()) {
                return false;
            }
            room.setStage(LobbyStage.TEAMS);
            if (room.getSettings().assignment() == TeamAssignment.RANDOM) {
                shuffle(room);
            }
            return true;
        });
    }

    /** Host only, random assignment: deal the players onto teams again. */
    public boolean shuffleTeams(String code, String hostId) {
        return withTeamsRoom(code, hostId, LobbyStage.TEAMS, room -> {
            if (room.getSettings().assignment() != TeamAssignment.RANDOM) {
                return false;
            }
            shuffle(room);
            return true;
        });
    }

    /** Host only, manual assignment. A null team number takes the player off their team. */
    public boolean assignPlayer(String code, String hostId, String playerId, Integer teamNumber) {
        return withTeamsRoom(code, hostId, LobbyStage.TEAMS, room -> {
            Player player = room.getPlayers().get(playerId);
            if (room.getSettings().assignment() != TeamAssignment.MANUAL
                    || player == null
                    || !player.isPlaying()
                    || (teamNumber != null && room.team(teamNumber).isEmpty())) {
                return false;
            }
            assign(room, player, teamNumber);
            return true;
        });
    }

    /** Only a team's captain may rename it, and only before the game starts. Names must be unique. */
    public boolean renameTeam(String code, String playerId, int teamNumber, String name) {
        Room room = rooms.get(code);
        if (room == null) {
            return false;
        }
        String trimmed = normalize(name);
        synchronized (room) {
            Team team = room.team(teamNumber).orElse(null);
            if (room.getStage() != LobbyStage.TEAMS
                    || team == null
                    || !playerId.equals(team.getCaptainPlayerId())
                    || trimmed.isEmpty()
                    || trimmed.length() > MAX_TEAM_NAME_LENGTH
                    || room.getTeams().stream()
                            .anyMatch(t -> t != team && t.getName().equalsIgnoreCase(trimmed))) {
                return false;
            }
            team.setName(trimmed);
            return true;
        }
    }

    /**
     * Host only, at any stage, but never the host. While joining is open the player can come back; after that they
     * can't. Refused if it would leave too few players to fill the teams, or nobody to play.
     */
    public Optional<Player> removePlayer(String code, String hostId, String playerId) {
        Room room = rooms.get(code);
        if (room == null || !hostId.equals(room.getHostPlayerId()) || hostId.equals(playerId)) {
            return Optional.empty();
        }
        synchronized (room) {
            int needed =
                    switch (room.getStage()) {
                        case WAITING -> 0;
                        case TEAMS -> room.getTeams().size();
                        case STARTED, FINISHED -> 1;
                    };
            if (room.playingPlayers().size() <= needed) {
                return Optional.empty();
            }
            Player player = room.getPlayers().remove(playerId);
            if (player != null && player.getTeamNumber() != null) {
                passOnCaptaincy(room, player, player.getTeamNumber());
            }
            return Optional.ofNullable(player);
        }
    }

    public Optional<Player> findBySessionId(String sessionId) {
        return rooms.values().stream()
                .flatMap(room -> room.getPlayers().values().stream())
                .filter(player -> sessionId.equals(player.getSessionId()))
                .findFirst();
    }

    /**
     * While players are joining, someone who leaves is removed. The host, and anyone once joining has closed, is
     * only marked as disconnected so they can come back under the same name. A shared screen is simply forgotten.
     */
    public Optional<Room> handleDisconnect(String sessionId) {
        for (Room room : rooms.values()) {
            if (room.removeScreen(sessionId)) {
                return Optional.of(room);
            }
            synchronized (room) {
                for (Player player : room.getPlayers().values()) {
                    if (!sessionId.equals(player.getSessionId())) {
                        continue;
                    }
                    if (room.getStage() == LobbyStage.WAITING && !player.getId().equals(room.getHostPlayerId())) {
                        room.getPlayers().remove(player.getId());
                    } else {
                        player.markDisconnected();
                    }
                    return Optional.of(room);
                }
            }
        }
        return Optional.empty();
    }

    private JoinCheck check(Room room, String name, String playerKey) {
        if (name.isEmpty() || name.length() > MAX_NICKNAME_LENGTH) {
            return JoinCheck.INVALID_NAME;
        }
        Optional<Player> existing = findByName(room, name);
        if (existing.isPresent()) {
            Player player = existing.get();
            return player.isConnected() && !player.hasKey(playerKey) ? JoinCheck.NAME_TAKEN : JoinCheck.OK;
        }
        return room.getStage() == LobbyStage.WAITING ? JoinCheck.OK : JoinCheck.LOCKED;
    }

    public boolean isHost(Room room, String nickname) {
        return findByName(room, normalize(nickname))
                .filter(player -> player.getId().equals(room.getHostPlayerId()))
                .isPresent();
    }

    private Optional<Player> findByName(Room room, String name) {
        return room.getPlayers().values().stream()
                .filter(p -> p.getNickname().equalsIgnoreCase(name))
                .findFirst();
    }

    private boolean withTeamsRoom(
            String code, String hostId, LobbyStage stage, java.util.function.Predicate<Room> action) {
        Room room = rooms.get(code);
        if (room == null) {
            return false;
        }
        synchronized (room) {
            if (room.getSettings().mode() != GameMode.TEAMS
                    || room.getStage() != stage
                    || !hostId.equals(room.getHostPlayerId())) {
                return false;
            }
            return action.test(room);
        }
    }

    /** Must hold the room's monitor. The first player dealt onto each team becomes its captain. */
    private void shuffle(Room room) {
        List<Player> players = new ArrayList<>(room.playingPlayers());
        Collections.shuffle(players, random);
        room.getTeams().forEach(team -> team.setCaptainPlayerId(null));
        players.forEach(player -> player.assignTeam(null, 0));
        int teamCount = room.getTeams().size();
        for (int i = 0; i < players.size(); i++) {
            assign(room, players.get(i), (i % teamCount) + 1);
        }
    }

    /** Must hold the room's monitor. Keeps each team's captain as the earliest player put on it. */
    private void assign(Room room, Player player, Integer teamNumber) {
        Integer previous = player.getTeamNumber();
        player.assignTeam(teamNumber, room.nextSequence());
        if (previous != null && !previous.equals(teamNumber)) {
            passOnCaptaincy(room, player, previous);
        }
        if (teamNumber != null) {
            room.team(teamNumber).ifPresent(team -> {
                if (team.getCaptainPlayerId() == null) {
                    team.setCaptainPlayerId(player.getId());
                }
            });
        }
    }

    /** Must hold the room's monitor. Gives the team a new captain if it was the player who left it. */
    private void passOnCaptaincy(Room room, Player left, int teamNumber) {
        room.team(teamNumber).ifPresent(team -> {
            if (left.getId().equals(team.getCaptainPlayerId())) {
                List<Player> members = room.membersOf(teamNumber);
                team.setCaptainPlayerId(members.isEmpty() ? null : members.getFirst().getId());
            }
        });
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private String generateCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }
}
