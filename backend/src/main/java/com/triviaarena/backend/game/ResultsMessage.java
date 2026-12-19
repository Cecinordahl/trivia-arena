package com.triviaarena.backend.game;

import java.util.List;

public record ResultsMessage(
        String category,
        int points,
        int correctOptionIndex,
        String winningTeam,
        boolean skipped,
        List<TeamScore> scoreboard,
        boolean gameOver) {}
