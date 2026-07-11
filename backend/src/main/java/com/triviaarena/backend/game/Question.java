package com.triviaarena.backend.game;

import java.util.List;

public record Question(String id, String text, List<String> options, int correctOptionIndex) {}
