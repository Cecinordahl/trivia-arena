package com.triviaarena.backend.game;

import java.util.List;

public record QuestionMessage(
        int questionIndex, int totalQuestions, String text, List<String> options, int durationSeconds) {}
