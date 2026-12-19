package com.triviaarena.backend.game;

import java.util.List;

/** Who has answered the bonus question so far, but not what or whether it was right. */
public record AnsweredMessage(List<String> teamNames) {}
