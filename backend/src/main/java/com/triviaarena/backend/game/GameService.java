package com.triviaarena.backend.game;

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
            long millisLeft = Duration.between(Instant.now(), game.getAnswerDeadline()).toMillis();
            int secondsLeft = (int) Math.max(0, Math.ceilDiv(millisLeft, 1000));
            return Optional.of(new GameSnapshot(
                    boardMessage(game), questionMessage(game, secondsLeft), List.copyOf(game.getAttemptedTeams())));
        }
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
            if (game.getPhase() != GamePhase.SELECTION || !team.equals(game.getPickingTeam())) {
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
            if (game.getPhase() != GamePhase.QUESTION || game.getAttemptedTeams().contains(team)) {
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
            if (game.getPhase() != GamePhase.QUESTION) {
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
        if (winningTeam != null) {
            game.getTeamScores().merge(winningTeam, game.getCurrentQuestion().points(), Integer::sum);
        }
        game.setPickingTeam(nextTeam(room, game));
        int totalCells = game.getCategories().size() * questionBank.pointValues().size();
        boolean finished = game.getUsedCells().size() >= totalCells;
        broadcastResults(code, game, winningTeam, finished);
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
        int seconds = game.getAnswerDurationSeconds();
        game.setAnswerDeadline(Instant.now().plusSeconds(seconds));
        messagingTemplate.convertAndSend("/topic/rooms/" + code + "/question", questionMessage(game, seconds));
        game.setTimeoutFuture(scheduler.schedule(() -> endQuestion(code), seconds, TimeUnit.SECONDS));
    }

    private QuestionMessage questionMessage(Game game, int secondsLeft) {
        Question question = game.getCurrentQuestion();
        return new QuestionMessage(
                question.category(),
                question.points(),
                question.en(),
                question.no(),
                secondsLeft,
                game.isStealOpen(),
                game.getPrimaryTeam());
    }

    private void broadcastResults(String code, Game game, String winningTeam, boolean finished) {
        Question question = game.getCurrentQuestion();
        messagingTemplate.convertAndSend(
                "/topic/rooms/" + code + "/results",
                new ResultsMessage(
                        question.category(),
                        question.points(),
                        question.correctOptionIndex(),
                        winningTeam,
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
                game.getPhase() == GamePhase.FINISHED);
    }

    private List<TeamScore> scoreboard(Game game) {
        return game.getTeamOrder().stream()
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
