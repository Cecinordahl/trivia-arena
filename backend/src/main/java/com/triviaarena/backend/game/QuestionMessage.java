package com.triviaarena.backend.game;

import java.util.List;

public record QuestionMessage(
        String category,
        int points,
        String text,
        List<String> options,
        int durationSeconds,
        boolean stealPhase,
        String primaryTeam) {}
