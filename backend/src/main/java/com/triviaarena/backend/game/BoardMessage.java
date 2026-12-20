package com.triviaarena.backend.game;

import java.util.List;

/** The game id lets players save the result of each game once, even if they see it again. */
public record BoardMessage(
        String gameId,
        List<String> categories,
        List<Integer> pointValues,
        List<BoardCell> usedCells,
        String pickingTeam,
        List<TeamScore> scoreboard,
        boolean gameOver,
        boolean paused,
        boolean bonusNext) {}
