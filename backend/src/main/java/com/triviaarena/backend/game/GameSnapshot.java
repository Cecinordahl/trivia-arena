package com.triviaarena.backend.game;

import java.util.List;

/** Where a running game is right now, for a player who comes back to it. The question is null between questions. */
public record GameSnapshot(BoardMessage board, QuestionMessage question, List<String> wrongTeams) {}
