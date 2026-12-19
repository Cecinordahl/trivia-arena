package com.triviaarena.backend.game;

/** The category is an identifier; clients translate it for display. */
public record Question(
        String category, int points, int correctOptionIndex, QuestionText en, QuestionText no, Fact fact) {}
