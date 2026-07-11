package com.triviaarena.backend.game;

import com.triviaarena.backend.room.Room;
import com.triviaarena.backend.room.RoomService;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class GameService {

    static final int QUESTION_DURATION_SECONDS = 15;
    static final int POINTS_PER_CORRECT_ANSWER = 100;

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

    public void startOrAdvance(String code, String requestingPlayerId) {
        Room room = roomService.getRoom(code).orElse(null);
        if (room == null || !requestingPlayerId.equals(room.getHostPlayerId())) {
            return;
        }
        Game game = games.computeIfAbsent(code, Game::new);
        synchronized (game) {
            cancelTimeout(game);
            int nextIndex = game.getCurrentIndex() + 1;
            game.setCurrentIndex(nextIndex);
            if (nextIndex >= questionBank.size()) {
                game.setPhase(GamePhase.FINISHED);
                broadcastResults(code, room, game, true);
                return;
            }
            game.setPhase(GamePhase.QUESTION);
            game.getCurrentAnswers().clear();
            broadcastQuestion(code, game);
            game.setTimeoutFuture(
                    scheduler.schedule(() -> endQuestion(code), QUESTION_DURATION_SECONDS, TimeUnit.SECONDS));
        }
    }

    public void submitAnswer(String code, String playerId, int optionIndex) {
        Game game = games.get(code);
        Room room = roomService.getRoom(code).orElse(null);
        if (game == null || room == null) {
            return;
        }
        synchronized (game) {
            if (game.getPhase() != GamePhase.QUESTION || game.getCurrentAnswers().containsKey(playerId)) {
                return;
            }
            game.getCurrentAnswers().put(playerId, optionIndex);
            if (game.getCurrentAnswers().size() >= room.getPlayers().size()) {
                cancelTimeout(game);
                doEndQuestion(code, room, game);
            }
        }
    }

    /** Package-private so tests can simulate the question timeout firing without waiting on the real scheduler. */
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
            doEndQuestion(code, room, game);
        }
    }

    private void doEndQuestion(String code, Room room, Game game) {
        Question question = questionBank.get(game.getCurrentIndex());
        game.getCurrentAnswers().forEach((playerId, optionIndex) -> {
            if (optionIndex == question.correctOptionIndex()) {
                game.getScores().merge(playerId, POINTS_PER_CORRECT_ANSWER, Integer::sum);
            }
        });
        game.setPhase(GamePhase.RESULTS);
        broadcastResults(code, room, game, false);
    }

    private void broadcastQuestion(String code, Game game) {
        Question question = questionBank.get(game.getCurrentIndex());
        messagingTemplate.convertAndSend(
                "/topic/rooms/" + code + "/question",
                new QuestionMessage(
                        game.getCurrentIndex(),
                        questionBank.size(),
                        question.text(),
                        question.options(),
                        QUESTION_DURATION_SECONDS));
    }

    private void broadcastResults(String code, Room room, Game game, boolean gameOver) {
        Question question = gameOver ? null : questionBank.get(game.getCurrentIndex());
        List<ResultsMessage.ScoreEntry> scoreboard = room.getPlayers().values().stream()
                .map(player -> new ResultsMessage.ScoreEntry(
                        player.getId(),
                        player.getNickname(),
                        game.getScores().getOrDefault(player.getId(), 0),
                        question != null
                                && game.getCurrentAnswers().getOrDefault(player.getId(), -1)
                                        == question.correctOptionIndex()))
                .sorted(Comparator.comparingInt(ResultsMessage.ScoreEntry::score).reversed())
                .toList();
        messagingTemplate.convertAndSend(
                "/topic/rooms/" + code + "/results",
                new ResultsMessage(
                        game.getCurrentIndex(), question == null ? -1 : question.correctOptionIndex(), scoreboard, gameOver));
    }

    private void cancelTimeout(Game game) {
        if (game.getTimeoutFuture() != null) {
            game.getTimeoutFuture().cancel(false);
        }
    }
}
