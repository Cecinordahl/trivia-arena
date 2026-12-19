package com.triviaarena.backend.game;

/**
 * Carries every language, so each client can show its own. Everyone answers a bonus question at once, so it has no
 * primary team.
 */
public record QuestionMessage(
        String category,
        int points,
        QuestionText en,
        QuestionText no,
        int durationSeconds,
        boolean stealPhase,
        String primaryTeam,
        boolean paused,
        boolean bonus) {}
