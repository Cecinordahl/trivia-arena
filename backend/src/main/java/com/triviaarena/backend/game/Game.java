package com.triviaarena.backend.game;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ScheduledFuture;

public class Game {

    private final String id = UUID.randomUUID().toString();
    private final String roomCode;
    private final int answerDurationSeconds;
    private final List<String> categories;
    private final Map<BoardCell, Question> questions;
    private final Set<BoardCell> doubleSquares;
    private GamePhase phase = GamePhase.SELECTION;
    private final List<String> teamOrder;
    private final Map<String, Integer> teamScores = new HashMap<>();
    private final Set<BoardCell> usedCells = new HashSet<>();
    private String pickingTeam;
    private Question currentQuestion;
    private String primaryTeam;
    private boolean stealOpen;
    private final Set<String> attemptedTeams = new HashSet<>();
    private Instant answerDeadline;
    private volatile ScheduledFuture<?> timeoutFuture;
    private boolean paused;
    private Duration timeLeftWhenPaused = Duration.ZERO;
    private final List<Question> playedQuestions;
    private final List<Question> bonusQuestions;
    private final Map<String, Integer> bonusAnswers = new LinkedHashMap<>();
    private final Set<String> withdrawnTeams = new HashSet<>();

    public Game(
            String roomCode,
            List<String> teamOrder,
            int answerDurationSeconds,
            List<String> categories,
            Map<BoardCell, Question> questions,
            Set<BoardCell> doubleSquares,
            List<Question> playedQuestions,
            List<Question> bonusQuestions) {
        this.roomCode = roomCode;
        this.teamOrder = teamOrder;
        this.answerDurationSeconds = answerDurationSeconds;
        this.categories = categories;
        this.questions = questions;
        this.doubleSquares = doubleSquares;
        this.playedQuestions = playedQuestions;
        this.bonusQuestions = bonusQuestions;
        this.pickingTeam = teamOrder.isEmpty() ? null : teamOrder.get(0);
        teamOrder.forEach(team -> teamScores.put(team, 0));
    }

    /** Tells this game apart from the others played in the same room. */
    public String getId() {
        return id;
    }

    public String getRoomCode() {
        return roomCode;
    }

    public int getAnswerDurationSeconds() {
        return answerDurationSeconds;
    }

    /** The categories on this game's board, in column order. */
    public List<String> getCategories() {
        return categories;
    }

    /** The question behind each square. */
    public Map<BoardCell, Question> getQuestions() {
        return questions;
    }

    /** The squares worth double to whoever picks them. Kept secret from the clients until then. */
    public Set<BoardCell> getDoubleSquares() {
        return doubleSquares;
    }

    /** The questions on the boards of this room's games so far, this one's included, oldest first. */
    public List<Question> getPlayedQuestions() {
        return playedQuestions;
    }

    /** The bonus questions of this room's games so far. The last one is this game's. */
    public List<Question> getBonusQuestions() {
        return bonusQuestions;
    }

    /** The option each team has chosen for the bonus question, in the order they answered. */
    public Map<String, Integer> getBonusAnswers() {
        return bonusAnswers;
    }

    public GamePhase getPhase() {
        return phase;
    }

    public void setPhase(GamePhase phase) {
        this.phase = phase;
    }

    public List<String> getTeamOrder() {
        return teamOrder;
    }

    public Map<String, Integer> getTeamScores() {
        return teamScores;
    }

    public Set<BoardCell> getUsedCells() {
        return usedCells;
    }

    public String getPickingTeam() {
        return pickingTeam;
    }

    public void setPickingTeam(String pickingTeam) {
        this.pickingTeam = pickingTeam;
    }

    public Question getCurrentQuestion() {
        return currentQuestion;
    }

    public void setCurrentQuestion(Question currentQuestion) {
        this.currentQuestion = currentQuestion;
    }

    public String getPrimaryTeam() {
        return primaryTeam;
    }

    public void setPrimaryTeam(String primaryTeam) {
        this.primaryTeam = primaryTeam;
    }

    public boolean isStealOpen() {
        return stealOpen;
    }

    public void setStealOpen(boolean stealOpen) {
        this.stealOpen = stealOpen;
    }

    /** Teams that have answered the current question; while it is still open, that means they answered wrong. */
    public Set<String> getAttemptedTeams() {
        return attemptedTeams;
    }

    /** When the current answering window closes. */
    public Instant getAnswerDeadline() {
        return answerDeadline;
    }

    public void setAnswerDeadline(Instant answerDeadline) {
        this.answerDeadline = answerDeadline;
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    /** What was left of the answering window when the game was paused. */
    public Duration getTimeLeftWhenPaused() {
        return timeLeftWhenPaused;
    }

    public void setTimeLeftWhenPaused(Duration timeLeftWhenPaused) {
        this.timeLeftWhenPaused = timeLeftWhenPaused;
    }

    /** Single players the host has removed. They keep their place in the order, but not on the scoreboard. */
    public Set<String> getWithdrawnTeams() {
        return withdrawnTeams;
    }

    public ScheduledFuture<?> getTimeoutFuture() {
        return timeoutFuture;
    }

    public void setTimeoutFuture(ScheduledFuture<?> timeoutFuture) {
        this.timeoutFuture = timeoutFuture;
    }
}
