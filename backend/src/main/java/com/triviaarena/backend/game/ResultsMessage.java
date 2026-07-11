package com.triviaarena.backend.game;

import java.util.List;

public record ResultsMessage(
        int questionIndex, int correctOptionIndex, List<ScoreEntry> scoreboard, boolean gameOver) {

    public record ScoreEntry(String playerId, String nickname, int score, boolean answeredCorrectly) {}
}
