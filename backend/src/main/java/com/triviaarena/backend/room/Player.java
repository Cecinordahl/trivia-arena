package com.triviaarena.backend.room;

public class Player {

    private final String id;
    private final String nickname;
    private final String sessionId;
    private volatile String teamName;

    public Player(String id, String nickname, String sessionId) {
        this.id = id;
        this.nickname = nickname;
        this.sessionId = sessionId;
    }

    public String getId() {
        return id;
    }

    public String getNickname() {
        return nickname;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getTeamName() {
        return teamName;
    }

    public void setTeamName(String teamName) {
        this.teamName = teamName;
    }
}
