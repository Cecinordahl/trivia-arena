package com.triviaarena.backend.game;

import java.util.List;

/**
 * Where a running game is right now, for a player who comes back to it. The question is null between
 * questions, and the answered teams are for the bonus question only.
 */
public record GameSnapshot(BoardMessage board, QuestionMessage question, List<String> wrongTeams, List<String> answeredTeams) {}
