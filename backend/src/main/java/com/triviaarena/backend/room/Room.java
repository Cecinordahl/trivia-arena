package com.triviaarena.backend.room;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class Room {

    private final String code;
    private final Instant createdAt = Instant.now();
    private final Map<String, Player> players = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<String> teamOrder = new CopyOnWriteArrayList<>();
    private volatile String hostPlayerId;

    public Room(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Map<String, Player> getPlayers() {
        return players;
    }

    public CopyOnWriteArrayList<String> getTeamOrder() {
        return teamOrder;
    }

    public String getHostPlayerId() {
        return hostPlayerId;
    }

    public void setHostPlayerId(String hostPlayerId) {
        this.hostPlayerId = hostPlayerId;
    }
}
