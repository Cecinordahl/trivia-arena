package com.triviaarena.backend.game;

import java.util.List;

public record Question(
        String id, String category, int points, String text, List<String> options, int correctOptionIndex) {}
