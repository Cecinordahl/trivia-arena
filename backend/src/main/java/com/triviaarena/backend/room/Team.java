package com.triviaarena.backend.room;

public class Team {

    private final int number;
    private volatile String name;
    private volatile String captainPlayerId;

    public Team(int number) {
        this.number = number;
        this.name = "Team " + number;
    }

    public int getNumber() {
        return number;
    }

    public String getName() {
        return name;
    }

    void setName(String name) {
        this.name = name;
    }

    public String getCaptainPlayerId() {
        return captainPlayerId;
    }

    void setCaptainPlayerId(String captainPlayerId) {
        this.captainPlayerId = captainPlayerId;
    }
}
