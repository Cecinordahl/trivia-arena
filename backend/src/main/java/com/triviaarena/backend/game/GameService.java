package com.triviaarena.backend.game;

import com.triviaarena.backend.room.GameMode;
import com.triviaarena.backend.room.LobbyStage;
import com.triviaarena.backend.room.Player;
import com.triviaarena.backend.room.Room;
import com.triviaarena.backend.room.RoomService;
import com.triviaarena.backend.room.RoomSettings;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class GameService {

    private final RoomService roomService;
    private final QuestionBank questionBank;
    private final SimpMessagingTemplate messagingTemplate;
    private final Map<String, Game> games = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public GameService(RoomService roomService, QuestionBank questionBank, SimpMessagingTemplate messagingTemplate) {
        this.roomService = roomService;
        this.questionBank = questionBank;
        this.messagingTemplate = messagingTemplate;
    }

    /** Returns true if the game started. */
    public boolean startGame(String code, String requestingPlayerId) {
        Room room = roomService.getRoom(code).orElse(null);
        if (room == null) {
            return false;
        }
        Game game;
        synchronized (room) {
            if (!requestingPlayerId.equals(room.getHostPlayerId()) || games.containsKey(code) || !room.isReadyToStart()) {
                return false;
            }
            game = newGame(code, room);
        }
        broadcastBoard(code, game);
        return true;
    }

    /**
     * Host only, once the game is over: start over with the same players, teams and settings, but with other questions
     * where there are any.
     */
    public boolean playAgain(String code, String requestingPlayerId) {
        Room room = roomService.getRoom(code).orElse(null);
        if (room == null) {
            return false;
        }
        Game game;
        synchronized (room) {
            if (!requestingPlayerId.equals(room.getHostPlayerId()) || room.getStage() != LobbyStage.FINISHED) {
                return false;
            }
            game = newGame(code, room);
        }
        broadcastBoard(code, game);
        return true;
    }

    /** Must be called while holding the room's monitor. */
    private Game newGame(String code, Room room) {
        RoomSettings settings = room.getSettings();
        Game previous = games.get(code);
        Collection<Question> alreadyPlayed =
                previous == null ? List.of() : previous.getQuestions().values();
        Game game = new Game(
                code,
                new ArrayList<>(room.competitorNames()),
                settings.answerSeconds(),
                settings.categories(),
                questionBank.deal(settings.categories(), alreadyPlayed));
        if (!room.isConnected(game.getPickingTeam())) {
            game.setPickingTeam(nextTeam(room, game));
        }
        games.put(code, game);
        room.setStage(LobbyStage.STARTED);
        return game;
    }

    /** Empty if the game hasn't started. */
    public Optional<GameSnapshot> snapshot(String code) {
        Game game = games.get(code);
        if (game == null) {
            return Optional.empty();
        }
        synchronized (game) {
            if (game.getPhase() != GamePhase.QUESTION) {
                return Optional.of(new GameSnapshot(boardMessage(game), null, List.of()));
            }
            return Optional.of(new GameSnapshot(
                    boardMessage(game), questionMessage(game), List.copyOf(game.getAttemptedTeams())));
        }
    }

    /** Host only: stops the game, including the countdown, until the host continues it. */
    public void setPaused(String code, String requestingPlayerId, boolean paused) {
        Game game = gameHostedBy(code, requestingPlayerId);
        if (game == null) {
            return;
        }
        synchronized (game) {
            if (game.isPaused() == paused || game.getPhase() == GamePhase.FINISHED) {
                return;
            }
            boolean questionOpen = game.getPhase() == GamePhase.QUESTION;
            if (paused) {
                if (questionOpen) {
                    cancelTimeout(game);
                    game.setTimeLeftWhenPaused(timeLeft(game));
                }
                game.setPaused(true);
            } else {
                game.setPaused(false);
                if (questionOpen) {
                    startTimer(code, game, game.getTimeLeftWhenPaused());
                }
            }
            if (questionOpen) {
                broadcastQuestion(code, game);
            } else {
                broadcastBoard(code, game);
            }
        }
    }

    /** Host only: ends the question without points and shows the answer. */
    public void skipQuestion(String code, String requestingPlayerId) {
        Game game = gameHostedBy(code, requestingPlayerId);
        if (game == null) {
            return;
        }
        synchronized (game) {
            if (game.getPhase() != GamePhase.QUESTION || game.isPaused()) {
                return;
            }
            cancelTimeout(game);
            endRound(code, roomService.getRoom(code).orElseThrow(), game, null, true);
        }
    }

    /** Host only: lets the next team pick instead. Does nothing if it is no longer the given team's turn. */
    public void skipTurn(String code, String requestingPlayerId, String team) {
        Game game = gameHostedBy(code, requestingPlayerId);
        if (game == null) {
            return;
        }
        synchronized (game) {
            if (game.getPhase() != GamePhase.SELECTION || game.isPaused() || !game.getPickingTeam().equals(team)) {
                return;
            }
            game.setPickingTeam(nextTeam(roomService.getRoom(code).orElseThrow(), game));
            broadcastBoard(code, game);
        }
    }

    /** Host only, at any stage. A running game moves on if it was waiting for the removed player. */
    public Optional<Player> removePlayer(String code, String requestingPlayerId, String playerId) {
        Optional<Player> removed = roomService.removePlayer(code, requestingPlayerId, playerId);
        Game game = games.get(code);
        if (removed.isPresent() && game != null) {
            Room room = roomService.getRoom(code).orElseThrow();
            synchronized (game) {
                moveOnWithout(code, room, game, room.teamNameOf(removed.get()));
            }
        }
        return removed;
    }

    /** Must be called while holding the {@code game} monitor. */
    private void moveOnWithout(String code, Room room, Game game, String team) {
        if (game.getPhase() == GamePhase.FINISHED) {
            return;
        }
        if (room.getSettings().mode() == GameMode.SINGLE) {
            game.getWithdrawnTeams().add(team);
        }
        boolean teamIsGone = !room.isConnected(team);
        if (game.getPhase() == GamePhase.SELECTION) {
            if (teamIsGone && team.equals(game.getPickingTeam())) {
                game.setPickingTeam(nextTeam(room, game));
            }
            broadcastBoard(code, game);
        } else if (teamIsGone && (game.isStealOpen() || team.equals(game.getPrimaryTeam()))) {
            handleWrongAttempt(code, room, game);
        }
    }

    /** Null if there is no such game, or the player isn't its host. */
    private Game gameHostedBy(String code, String playerId) {
        return roomService
                .getRoom(code)
                .filter(room -> playerId.equals(room.getHostPlayerId()))
                .map(room -> games.get(code))
                .orElse(null);
    }

    public void selectQuestion(String code, String playerId, String category, int points) {
        Game game = games.get(code);
        Room room = roomService.getRoom(code).orElse(null);
        if (game == null || room == null) {
            return;
        }
        Player player = room.getPlayers().get(playerId);
        String team = player == null ? null : room.teamNameOf(player);
        if (team == null) {
            return;
        }
        synchronized (game) {
            if (game.getPhase() != GamePhase.SELECTION || game.isPaused() || !team.equals(game.getPickingTeam())) {
                return;
            }
            BoardCell cell = new BoardCell(category, points);
            if (!game.getCategories().contains(category) || game.getUsedCells().contains(cell)) {
                return;
            }
            Question question = game.getQuestions().get(cell);
            if (question == null) {
                return;
            }
            game.getUsedCells().add(cell);
            game.setCurrentQuestion(question);
            game.setPrimaryTeam(team);
            game.getAttemptedTeams().clear();
            game.setStealOpen(false);
            game.setPhase(GamePhase.QUESTION);
            openAnswerWindow(code, game);
        }
    }

    public void submitAnswer(String code, String playerId, int optionIndex) {
        Game game = games.get(code);
        Room room = roomService.getRoom(code).orElse(null);
        if (game == null || room == null) {
            return;
        }
        Player player = room.getPlayers().get(playerId);
        String team = player == null ? null : room.teamNameOf(player);
        if (team == null) {
            return;
        }
        synchronized (game) {
            if (game.getPhase() != GamePhase.QUESTION
                    || game.isPaused()
                    || game.getAttemptedTeams().contains(team)) {
                return;
            }
            boolean isPrimaryTeam = team.equals(game.getPrimaryTeam());
            if (game.isStealOpen() == isPrimaryTeam) {
                // Primary window: only the primary team may answer. Steal window: the primary team may not.
                return;
            }
            game.getAttemptedTeams().add(team);
            if (optionIndex == game.getCurrentQuestion().correctOptionIndex()) {
                cancelTimeout(game);
                resolveRound(code, room, game, team);
            } else {
                messagingTemplate.convertAndSend("/topic/rooms/" + code + "/wrong", new WrongAnswerMessage(team));
                handleWrongAttempt(code, room, game);
            }
        }
    }

    /** Package-private so tests can simulate a window timing out without waiting on the real scheduler. */
    void endQuestion(String code) {
        Game game = games.get(code);
        Room room = roomService.getRoom(code).orElse(null);
        if (game == null || room == null) {
            return;
        }
        synchronized (game) {
            if (game.getPhase() != GamePhase.QUESTION || game.isPaused()) {
                return;
            }
            if (!game.isStealOpen()) {
                handleWrongAttempt(code, room, game);
            } else {
                resolveRound(code, room, game, null);
            }
        }
    }

    /**
     * Opens the steal window, or ends the round at once if nobody is left to answer. Must be called while holding the
     * {@code game} monitor.
     */
    private void handleWrongAttempt(String code, Room room, Game game) {
        // Teams with nobody connected don't count, so the others don't sit through the timer for someone who left.
        boolean someoneCanStillAnswer = game.getTeamOrder().stream()
                .anyMatch(team -> !team.equals(game.getPrimaryTeam())
                        && !game.getAttemptedTeams().contains(team)
                        && room.isConnected(team));
        if (!someoneCanStillAnswer) {
            cancelTimeout(game);
            resolveRound(code, room, game, null);
        } else if (!game.isStealOpen()) {
            cancelTimeout(game);
            game.setStealOpen(true);
            openAnswerWindow(code, game);
        }
    }

    /** Must be called while holding the {@code game} monitor. */
    private void resolveRound(String code, Room room, Game game, String winningTeam) {
        endRound(code, room, game, winningTeam, false);
    }

    /** Must be called while holding the {@code game} monitor. */
    private void endRound(String code, Room room, Game game, String winningTeam, boolean skipped) {
        if (winningTeam != null) {
            game.getTeamScores().merge(winningTeam, game.getCurrentQuestion().points(), Integer::sum);
        }
        game.setPickingTeam(nextTeam(room, game));
        int totalCells = game.getCategories().size() * questionBank.pointValues().size();
        boolean finished = game.getUsedCells().size() >= totalCells;
        broadcastResults(code, game, winningTeam, skipped, finished);
        game.setPhase(finished ? GamePhase.FINISHED : GamePhase.SELECTION);
        if (finished) {
            room.setStage(LobbyStage.FINISHED);
        }
        broadcastBoard(code, game);
    }

    /**
     * Turns go round in a fixed order, whoever won the question. Teams with nobody connected are skipped, so the game
     * doesn't wait for someone who left.
     */
    private String nextTeam(Room room, Game game) {
        List<String> order = game.getTeamOrder();
        int current = order.indexOf(game.getPickingTeam());
        for (int step = 1; step < order.size(); step++) {
            String candidate = order.get((current + step) % order.size());
            if (room.isConnected(candidate)) {
                return candidate;
            }
        }
        return game.getPickingTeam();
    }

    /** Must be called while holding the {@code game} monitor. */
    private void openAnswerWindow(String code, Game game) {
        Duration window = Duration.ofSeconds(game.getAnswerDurationSeconds());
        if (game.isPaused()) {
            // Removing a player can open the steal window while paused. The clock starts when the host continues.
            game.setTimeLeftWhenPaused(window);
        } else {
            startTimer(code, game, window);
        }
        broadcastQuestion(code, game);
    }

    /** Must be called while holding the {@code game} monitor. */
    private void startTimer(String code, Game game, Duration window) {
        game.setAnswerDeadline(Instant.now().plus(window));
        game.setTimeoutFuture(
                scheduler.schedule(() -> endQuestion(code), window.toMillis(), TimeUnit.MILLISECONDS));
    }

    private static Duration timeLeft(Game game) {
        if (game.isPaused()) {
            return game.getTimeLeftWhenPaused();
        }
        Duration left = Duration.between(Instant.now(), game.getAnswerDeadline());
        return left.isNegative() ? Duration.ZERO : left;
    }

    private void broadcastQuestion(String code, Game game) {
        messagingTemplate.convertAndSend("/topic/rooms/" + code + "/question", questionMessage(game));
    }

    private QuestionMessage questionMessage(Game game) {
        Question question = game.getCurrentQuestion();
        return new QuestionMessage(
                question.category(),
                question.points(),
                question.en(),
                question.no(),
                (int) Math.ceilDiv(timeLeft(game).toMillis(), 1000),
                game.isStealOpen(),
                game.getPrimaryTeam(),
                game.isPaused());
    }

    private void broadcastResults(
            String code, Game game, String winningTeam, boolean skipped, boolean finished) {
        Question question = game.getCurrentQuestion();
        messagingTemplate.convertAndSend(
                "/topic/rooms/" + code + "/results",
                new ResultsMessage(
                        question.category(),
                        question.points(),
                        question.correctOptionIndex(),
                        winningTeam,
                        skipped,
                        scoreboard(game),
                        finished));
    }

    private void broadcastBoard(String code, Game game) {
        messagingTemplate.convertAndSend("/topic/rooms/" + code + "/board", boardMessage(game));
    }

    private BoardMessage boardMessage(Game game) {
        return new BoardMessage(
                game.getCategories(),
                questionBank.pointValues(),
                List.copyOf(game.getUsedCells()),
                game.getPickingTeam(),
                scoreboard(game),
                game.getPhase() == GamePhase.FINISHED,
                game.isPaused());
    }

    private List<TeamScore> scoreboard(Game game) {
        return game.getTeamOrder().stream()
                .filter(team -> !game.getWithdrawnTeams().contains(team))
                .map(team -> new TeamScore(team, game.getTeamScores().getOrDefault(team, 0)))
                .sorted(Comparator.comparingInt(TeamScore::score).reversed())
                .toList();
    }

    private void cancelTimeout(Game game) {
        if (game.getTimeoutFuture() != null) {
            game.getTimeoutFuture().cancel(false);
        }
    }
}
