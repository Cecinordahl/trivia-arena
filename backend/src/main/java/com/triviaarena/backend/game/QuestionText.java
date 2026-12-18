package com.triviaarena.backend.game;

import java.util.List;

/** A question as shown in one language. Options are in the same order in every language. */
public record QuestionText(String text, List<String> options) {}
