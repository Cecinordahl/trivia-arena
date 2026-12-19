package com.triviaarena.backend.game;

import java.util.List;

public record BoardMessage(
        List<String> categories,
        List<Integer> pointValues,
        List<BoardCell> usedCells,
        String pickingTeam,
        List<TeamScore> scoreboard,
        boolean gameOver,
        boolean paused,
        boolean bonusNext) {}
