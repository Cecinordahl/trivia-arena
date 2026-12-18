package com.triviaarena.backend.room;

public class Player {

    private final String id;
    private final String nickname;
    private final boolean playing;
    private final long joinOrder;
    private volatile String sessionId;
    private volatile String playerKey;
    private volatile boolean connected = true;
    private volatile Integer teamNumber;
    private volatile long assignedOrder;

    public Player(String id, String nickname, String sessionId, String playerKey, boolean playing, long joinOrder) {
        this.id = id;
        this.nickname = nickname;
        this.sessionId = sessionId;
        this.playerKey = playerKey;
        this.playing = playing;
        this.joinOrder = joinOrder;
    }

    public String getId() {
        return id;
    }

    public String getNickname() {
        return nickname;
    }

    /** False for a host who only hosts: they never join a team or answer. */
    public boolean isPlaying() {
        return playing;
    }

    public long getJoinOrder() {
        return joinOrder;
    }

    public String getSessionId() {
        return sessionId;
    }

    boolean hasKey(String key) {
        return playerKey != null && playerKey.equals(key);
    }

    void reconnect(String sessionId, String playerKey) {
        this.sessionId = sessionId;
        this.playerKey = playerKey;
        this.connected = true;
    }

    public boolean isConnected() {
        return connected;
    }

    void markDisconnected() {
        this.connected = false;
    }

    public Integer getTeamNumber() {
        return teamNumber;
    }

    long getAssignedOrder() {
        return assignedOrder;
    }

    void assignTeam(Integer teamNumber, long assignedOrder) {
        this.teamNumber = teamNumber;
        this.assignedOrder = assignedOrder;
    }
}
