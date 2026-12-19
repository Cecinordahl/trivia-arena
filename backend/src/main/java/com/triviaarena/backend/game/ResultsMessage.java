package com.triviaarena.backend.game;

import java.util.List;
import java.util.Map;

/** The points are what the winner got. The answers are for the bonus question only: the option each team chose. */
public record ResultsMessage(
        String category,
        int points,
        int correctOptionIndex,
        Fact fact,
        String winningTeam,
        boolean skipped,
        List<TeamScore> scoreboard,
        boolean gameOver,
        boolean bonus,
        Map<String, Integer> answers) {}
