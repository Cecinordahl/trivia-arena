package com.triviaarena.backend.room;

import java.security.SecureRandom;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class RoomService {

    // Excludes visually ambiguous characters (0/O, 1/I).
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 4;

    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public Room createRoom() {
        String code;
        Room room;
        do {
            code = generateCode();
            room = new Room(code);
        } while (rooms.putIfAbsent(code, room) != null);
        return room;
    }

    public boolean roomExists(String code) {
        return rooms.containsKey(code);
    }

    public Optional<Room> getRoom(String code) {
        return Optional.ofNullable(rooms.get(code));
    }

    public Optional<Player> joinRoom(String code, String nickname, String sessionId) {
        Room room = rooms.get(code);
        if (room == null) {
            return Optional.empty();
        }
        Player player = new Player(UUID.randomUUID().toString(), nickname, sessionId);
        room.getPlayers().put(player.getId(), player);
        if (room.getHostPlayerId() == null) {
            room.setHostPlayerId(player.getId());
        }
        return Optional.of(player);
    }

    public Optional<Room> setTeam(String code, String playerId, String teamName) {
        Room room = rooms.get(code);
        if (room == null) {
            return Optional.empty();
        }
        Player player = room.getPlayers().get(playerId);
        String trimmed = teamName == null ? "" : teamName.trim();
        if (player == null || trimmed.isEmpty()) {
            return Optional.empty();
        }
        room.getTeamOrder().addIfAbsent(trimmed);
        player.setTeamName(trimmed);
        return Optional.of(room);
    }

    public Optional<Player> findBySessionId(String sessionId) {
        return rooms.values().stream()
                .flatMap(room -> room.getPlayers().values().stream())
                .filter(player -> player.getSessionId().equals(sessionId))
                .findFirst();
    }

    public Optional<Room> removeBySessionId(String sessionId) {
        for (Room room : rooms.values()) {
            Iterator<Map.Entry<String, Player>> it = room.getPlayers().entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, Player> entry = it.next();
                if (entry.getValue().getSessionId().equals(sessionId)) {
                    it.remove();
                    if (entry.getKey().equals(room.getHostPlayerId())) {
                        room.setHostPlayerId(
                                room.getPlayers().values().stream().findFirst().map(Player::getId).orElse(null));
                    }
                    return Optional.of(room);
                }
            }
        }
        return Optional.empty();
    }

    private String generateCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }
}
