package com.triviaarena.backend.game;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;

public class Game {

    private final String roomCode;
    private int currentIndex = -1;
    // RESULTS (not QUESTION) so submitAnswer no-ops before the host has started the game.
    private GamePhase phase = GamePhase.RESULTS;
    private final Map<String, Integer> scores = new HashMap<>();
    private final Map<String, Integer> currentAnswers = new HashMap<>();
    private volatile ScheduledFuture<?> timeoutFuture;

    public Game(String roomCode) {
        this.roomCode = roomCode;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public int getCurrentIndex() {
        return currentIndex;
    }

    public void setCurrentIndex(int currentIndex) {
        this.currentIndex = currentIndex;
    }

    public GamePhase getPhase() {
        return phase;
    }

    public void setPhase(GamePhase phase) {
        this.phase = phase;
    }

    public Map<String, Integer> getScores() {
        return scores;
    }

    public Map<String, Integer> getCurrentAnswers() {
        return currentAnswers;
    }

    public ScheduledFuture<?> getTimeoutFuture() {
        return timeoutFuture;
    }

    public void setTimeoutFuture(ScheduledFuture<?> timeoutFuture) {
        this.timeoutFuture = timeoutFuture;
    }
}
