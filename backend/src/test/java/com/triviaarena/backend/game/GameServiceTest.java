package com.triviaarena.backend.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.triviaarena.backend.room.GameMode;
import com.triviaarena.backend.room.LobbyStage;
import com.triviaarena.backend.room.Player;
import com.triviaarena.backend.room.Room;
import com.triviaarena.backend.room.RoomService;
import com.triviaarena.backend.room.RoomSettings;
import com.triviaarena.backend.room.TeamAssignment;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessagingTemplate;

class GameServiceTest {

    private final RoomService roomService = new RoomService();
    /** None unless a test asks for them, so that scores don't depend on luck. */
    private Set<BoardCell> doubleSquares = Set.of();

    private final QuestionBank questionBank = new QuestionBank() {
        @Override
        public Set<BoardCell> dealDoubles(List<String> categories) {
            return doubleSquares;
        }
    };
    private final SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    private final GameService gameService = new GameService(roomService, questionBank, messagingTemplate);

    private Room room;
    private Player host;
    private Player other;

    @BeforeEach
    void setUp() {
        room = roomService.createRoom(
                new RoomSettings("Quiz night", GameMode.TEAMS, true, 2, 2, TeamAssignment.MANUAL, 30, Board.CLASSIC, questionBank.categories(Board.CLASSIC)));
        host = roomService.joinRoom(room.getCode(), "alice", "session-1", "a-key").orElseThrow();
        other = roomService.joinRoom(room.getCode(), "bob", "session-2", "a-key").orElseThrow();
        roomService.confirmPlayers(room.getCode(), host.getId());
        roomService.assignPlayer(room.getCode(), host.getId(), host.getId(), 1);
        roomService.assignPlayer(room.getCode(), host.getId(), other.getId(), 2);
        roomService.renameTeam(room.getCode(), host.getId(), 1, "Red");
        roomService.renameTeam(room.getCode(), other.getId(), 2, "Blue");
    }

    private BoardMessage lastBoard() {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate, org.mockito.Mockito.atLeastOnce())
                .convertAndSend(eq("/topic/rooms/" + room.getCode() + "/board"), captor.capture());
        return (BoardMessage) captor.getAllValues().get(captor.getAllValues().size() - 1);
    }

    private ResultsMessage lastResults() {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate, org.mockito.Mockito.atLeastOnce())
                .convertAndSend(eq("/topic/rooms/" + room.getCode() + "/results"), captor.capture());
        return (ResultsMessage) captor.getAllValues().get(captor.getAllValues().size() - 1);
    }

    @Test
    void hostStartingGameBroadcastsInitialBoard() {
        gameService.startGame(room.getCode(), host.getId());

        BoardMessage board = lastBoard();
        assertThat(board.categories()).isEqualTo(questionBank.categories(Board.CLASSIC));
        assertThat(board.pointValues()).isEqualTo(questionBank.pointValues());
        assertThat(board.usedCells()).isEmpty();
        assertThat(board.pickingTeam()).isEqualTo("Red");
        assertThat(board.gameOver()).isFalse();
    }

    @Test
    void nonHostStartIsNoOp() {
        gameService.startGame(room.getCode(), other.getId());

        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void onlyPickingTeamMaySelectACell() {
        gameService.startGame(room.getCode(), host.getId());

        gameService.selectQuestion(room.getCode(), other.getId(), "Geography", 100);
        verify(messagingTemplate, org.mockito.Mockito.never())
                .convertAndSend(eq("/topic/rooms/" + room.getCode() + "/question"), any(Object.class));

        gameService.selectQuestion(room.getCode(), host.getId(), "Geography", 100);
        verify(messagingTemplate).convertAndSend(eq("/topic/rooms/" + room.getCode() + "/question"), any(Object.class));
    }

    @Test
    void onlyPrimaryTeamMayAnswerDuringPrimaryWindow() {
        gameService.startGame(room.getCode(), host.getId());
        gameService.selectQuestion(room.getCode(), host.getId(), "Geography", 100);
        Question question = askedIn(room.getCode());

        gameService.submitAnswer(room.getCode(), other.getId(), question.correctOptionIndex());
        verify(messagingTemplate, org.mockito.Mockito.never())
                .convertAndSend(eq("/topic/rooms/" + room.getCode() + "/results"), any(Object.class));

        gameService.submitAnswer(room.getCode(), host.getId(), question.correctOptionIndex());
        ResultsMessage results = lastResults();
        assertThat(results.winningTeam()).isEqualTo("Red");
        assertThat(results.fact()).isEqualTo(question.fact());
        assertThat(results.scoreboard())
                .filteredOn(entry -> entry.teamName().equals("Red"))
                .singleElement()
                .satisfies(entry -> assertThat(entry.score()).isEqualTo(100));
    }

    @Test
    void wrongPrimaryAnswerOpensStealWindowAndOtherTeamCanWin() {
        gameService.startGame(room.getCode(), host.getId());
        gameService.selectQuestion(room.getCode(), host.getId(), "Geography", 100);
        Question question = askedIn(room.getCode());
        int wrongIndex = (question.correctOptionIndex() + 1) % question.en().options().size();

        gameService.submitAnswer(room.getCode(), host.getId(), wrongIndex);
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate, times(2))
                .convertAndSend(eq("/topic/rooms/" + room.getCode() + "/question"), captor.capture());
        QuestionMessage stealMessage = (QuestionMessage) captor.getAllValues().get(1);
        assertThat(stealMessage.stealPhase()).isTrue();

        // The primary team can't steal from itself.
        gameService.submitAnswer(room.getCode(), host.getId(), question.correctOptionIndex());
        verify(messagingTemplate, org.mockito.Mockito.never())
                .convertAndSend(eq("/topic/rooms/" + room.getCode() + "/results"), any(Object.class));

        gameService.submitAnswer(room.getCode(), other.getId(), question.correctOptionIndex());
        ResultsMessage results = lastResults();
        assertThat(results.winningTeam()).isEqualTo("Blue");
        BoardMessage board = lastBoard();
        assertThat(board.pickingTeam()).isEqualTo("Blue");
    }

    @Test
    void nobodyAnsweringCorrectlyPassesTheTurnOn() {
        gameService.startGame(room.getCode(), host.getId());
        gameService.selectQuestion(room.getCode(), host.getId(), "Geography", 100);
        Question question = askedIn(room.getCode());
        int wrongIndex = (question.correctOptionIndex() + 1) % question.en().options().size();

        gameService.submitAnswer(room.getCode(), host.getId(), wrongIndex);
        gameService.submitAnswer(room.getCode(), other.getId(), wrongIndex);

        ResultsMessage results = lastResults();
        assertThat(results.winningTeam()).isNull();
        BoardMessage board = lastBoard();
        assertThat(board.pickingTeam()).isEqualTo("Blue");
        assertThat(board.usedCells()).containsExactly(new BoardCell("Geography", 100));
    }

    @Test
    void wrongAnswersAreAnnouncedButTimeoutsAreNot() {
        String topic = "/topic/rooms/" + room.getCode() + "/wrong";
        gameService.startGame(room.getCode(), host.getId());
        gameService.selectQuestion(room.getCode(), host.getId(), "Geography", 100);
        Question question = askedIn(room.getCode());
        int wrongIndex = (question.correctOptionIndex() + 1) % question.en().options().size();

        gameService.endQuestion(room.getCode());
        verify(messagingTemplate, org.mockito.Mockito.never()).convertAndSend(eq(topic), any(Object.class));

        gameService.submitAnswer(room.getCode(), other.getId(), wrongIndex);
        verify(messagingTemplate).convertAndSend(topic, (Object) new WrongAnswerMessage("Blue"));
    }

    @Test
    void timeoutDuringPrimaryWindowOpensStealWindow() {
        gameService.startGame(room.getCode(), host.getId());
        gameService.selectQuestion(room.getCode(), host.getId(), "Geography", 100);

        gameService.endQuestion(room.getCode());

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate, times(2))
                .convertAndSend(eq("/topic/rooms/" + room.getCode() + "/question"), captor.capture());
        assertThat(((QuestionMessage) captor.getAllValues().get(1)).stealPhase()).isTrue();
    }

    @Test
    void timeoutDuringStealWindowEndsRoundWithNoWinnerAndIsIdempotent() {
        gameService.startGame(room.getCode(), host.getId());
        gameService.selectQuestion(room.getCode(), host.getId(), "Geography", 100);
        Question question = askedIn(room.getCode());
        int wrongIndex = (question.correctOptionIndex() + 1) % question.en().options().size();
        gameService.submitAnswer(room.getCode(), host.getId(), wrongIndex);

        gameService.endQuestion(room.getCode());
        gameService.endQuestion(room.getCode());

        verify(messagingTemplate, times(1))
                .convertAndSend(eq("/topic/rooms/" + room.getCode() + "/results"), any(Object.class));
        assertThat(lastResults().winningTeam()).isNull();
    }

    @Test
    void exhaustingBoardFinishesGameWithCumulativeScore() {
        gameService.startGame(room.getCode(), host.getId());
        int redPoints = 0;
        int bluePoints = 0;
        boolean redsTurn = true;
        for (String category : questionBank.categories(Board.CLASSIC)) {
            for (int points : questionBank.pointValues()) {
                String picker = (redsTurn ? host : other).getId();
                gameService.selectQuestion(room.getCode(), picker, category, points);
                Question question = askedIn(room.getCode());
                gameService.submitAnswer(room.getCode(), picker, question.correctOptionIndex());
                if (redsTurn) {
                    redPoints += points;
                } else {
                    bluePoints += points;
                }
                redsTurn = !redsTurn;
            }
        }

        assertThat(lastBoard().gameOver()).isFalse();
        assertThat(lastBoard().bonusNext()).isTrue();
        gameService.endQuestion(room.getCode());
        Question bonus = askedIn(room.getCode());
        gameService.submitAnswer(room.getCode(), other.getId(), bonus.correctOptionIndex());
        bluePoints += 300;
        gameService.submitAnswer(room.getCode(), host.getId(), (bonus.correctOptionIndex() + 1) % 4);

        BoardMessage board = lastBoard();
        assertThat(board.gameOver()).isTrue();
        assertThat(room.getStage()).isEqualTo(LobbyStage.FINISHED);
        assertThat(board.usedCells()).hasSize(questionBank.categories(Board.CLASSIC).size() * questionBank.pointValues().size());
        assertThat(board.scoreboard())
                .containsExactlyInAnyOrder(new TeamScore("Red", redPoints), new TeamScore("Blue", bluePoints));
    }

    @Test
    void selectingAlreadyUsedCellIsNoOp() {
        gameService.startGame(room.getCode(), host.getId());
        gameService.selectQuestion(room.getCode(), host.getId(), "Geography", 100);
        Question question = askedIn(room.getCode());
        gameService.submitAnswer(room.getCode(), host.getId(), question.correctOptionIndex());

        gameService.selectQuestion(room.getCode(), other.getId(), "Geography", 100);

        verify(messagingTemplate, times(1))
                .convertAndSend(eq("/topic/rooms/" + room.getCode() + "/question"), any(Object.class));
    }

    @Test
    void gameUsesTheAnswerTimeAndCategoriesChosenAtCreation() {
        Room solo = roomService.createRoom(new RoomSettings(
                "Solo", GameMode.SINGLE, true, 0, 0, null, 75, Board.CLASSIC, List.of("Science", "Music")));
        Player soloHost = roomService.joinRoom(solo.getCode(), "host", "c-1", "a-key").orElseThrow();
        String topic = "/topic/rooms/" + solo.getCode();
        gameService.startGame(solo.getCode(), soloHost.getId());

        gameService.selectQuestion(solo.getCode(), soloHost.getId(), "Geography", 100);
        verify(messagingTemplate, org.mockito.Mockito.never())
                .convertAndSend(eq(topic + "/question"), any(Object.class));

        for (String category : List.of("Science", "Music")) {
            for (int points : questionBank.pointValues()) {
                gameService.selectQuestion(solo.getCode(), soloHost.getId(), category, points);
                Question question = askedIn(solo.getCode());
                gameService.submitAnswer(solo.getCode(), soloHost.getId(), question.correctOptionIndex());
            }
        }

        ArgumentCaptor<Object> questions = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate, times(10)).convertAndSend(eq(topic + "/question"), questions.capture());
        assertThat(((QuestionMessage) questions.getValue()).durationSeconds()).isEqualTo(75);
        ArgumentCaptor<Object> boards = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate, times(11)).convertAndSend(eq(topic + "/board"), boards.capture());
        BoardMessage last = (BoardMessage) boards.getValue();
        assertThat(last.categories()).containsExactly("Science", "Music");
        assertThat(last.bonusNext()).isTrue();
        assertThat(((BoardMessage) boards.getAllValues().get(9)).bonusNext()).isFalse();
    }

    @Test
    void singleModeUsesPlayerNamesAndSkipsHostWhoOnlyHosts() {
        Room solo = roomService.createRoom(new RoomSettings(
                "Solo", GameMode.SINGLE, false, 0, 0, null, 30, Board.CLASSIC, questionBank.categories(Board.CLASSIC)));
        Player soloHost = roomService.joinRoom(solo.getCode(), "host", "s-1", "a-key").orElseThrow();
        roomService.joinRoom(solo.getCode(), "carol", "s-2", "a-key").orElseThrow();
        roomService.joinRoom(solo.getCode(), "dave", "s-3", "a-key").orElseThrow();

        assertThat(gameService.startGame(solo.getCode(), soloHost.getId())).isTrue();

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/rooms/" + solo.getCode() + "/board"), captor.capture());
        BoardMessage board = (BoardMessage) captor.getValue();
        assertThat(board.scoreboard()).extracting(TeamScore::teamName).containsExactlyInAnyOrder("carol", "dave");
        assertThat(board.pickingTeam()).isEqualTo("carol");
        assertThat(roomService.joinRoom(solo.getCode(), "erin", "s-4", "a-key")).isEmpty();
    }

    @Test
    void turnsGoRoundInOrderWhoeverWinsAndSkipPlayersWhoLeft() {
        Room solo = roomService.createRoom(new RoomSettings(
                "Solo", GameMode.SINGLE, true, 0, 0, null, 30, Board.CLASSIC, questionBank.categories(Board.CLASSIC)));
        String code = solo.getCode();
        Player ann = roomService.joinRoom(code, "ann", "t-1", "a-key").orElseThrow();
        Player ben = roomService.joinRoom(code, "ben", "t-2", "a-key").orElseThrow();
        Player cat = roomService.joinRoom(code, "cat", "t-3", "a-key").orElseThrow();
        gameService.startGame(code, ann.getId());

        // A correct answer doesn't keep the turn.
        playRound(code, ann, ann, 100);
        assertThat(lastPicker(code)).isEqualTo("ben");
        // A steal doesn't take it: ann wins ben's question, but cat is next.
        playRound(code, ben, ann, 200);
        assertThat(lastPicker(code)).isEqualTo("cat");
        playRound(code, cat, cat, 300);
        assertThat(lastPicker(code)).isEqualTo("ann");

        roomService.handleDisconnect("t-2");
        playRound(code, ann, ann, 400);
        assertThat(lastPicker(code)).isEqualTo("cat");
    }

    @Test
    void roundEndsWhenEveryoneStillConnectedHasAnsweredWrong() {
        Room solo = roomService.createRoom(new RoomSettings(
                "Solo", GameMode.SINGLE, true, 0, 0, null, 30, Board.CLASSIC, questionBank.categories(Board.CLASSIC)));
        String code = solo.getCode();
        Player ann = roomService.joinRoom(code, "ann", "w-1", "a-key").orElseThrow();
        Player ben = roomService.joinRoom(code, "ben", "w-2", "a-key").orElseThrow();
        Player cat = roomService.joinRoom(code, "cat", "w-3", "a-key").orElseThrow();
        gameService.startGame(code, ann.getId());

        answerWrong(code, ann, ann, 100);
        answerWrong(code, null, ben, 100);
        assertThat(gameService.snapshot(code).orElseThrow().question()).isNotNull();
        answerWrong(code, null, cat, 100);
        assertThat(gameService.snapshot(code).orElseThrow().question()).isNull();

        // Cat has left, so nobody is left to answer after ben and ann.
        roomService.handleDisconnect("w-3");
        answerWrong(code, ben, ben, 200);
        assertThat(gameService.snapshot(code).orElseThrow().question()).isNotNull();
        answerWrong(code, null, ann, 200);
        assertThat(gameService.snapshot(code).orElseThrow().question()).isNull();

        // Only ann is here: there is nobody to steal.
        roomService.handleDisconnect("w-2");
        answerWrong(code, ann, ann, 300);
        assertThat(gameService.snapshot(code).orElseThrow().question()).isNull();
    }

    private void answerWrong(String code, Player picker, Player answering, int points) {
        if (picker != null) {
            gameService.selectQuestion(code, picker.getId(), "Geography", points);
        }
        Question question = askedIn(code);
        int wrongIndex = (question.correctOptionIndex() + 1) % question.en().options().size();
        gameService.submitAnswer(code, answering.getId(), wrongIndex);
    }

    @Test
    void onlyTheHostCanPlayAgainAndOnlyWhenTheGameIsOver() {
        Room solo = roomService.createRoom(new RoomSettings(
                "Solo", GameMode.SINGLE, true, 0, 0, null, 30, Board.CLASSIC, List.of("Geography")));
        String code = solo.getCode();
        Player ann = roomService.joinRoom(code, "ann", "p-1", "a-key").orElseThrow();
        Player ben = roomService.joinRoom(code, "ben", "p-2", "a-key").orElseThrow();
        gameService.startGame(code, ann.getId());
        assertThat(gameService.playAgain(code, ann.getId())).isFalse();

        Player picker = ann;
        for (int points : questionBank.pointValues()) {
            playRound(code, picker, ben, points);
            picker = picker == ann ? ben : ann;
        }
        assertThat(gameService.playAgain(code, ann.getId())).isFalse();
        gameService.skipQuestion(code, ann.getId());
        assertThat(solo.getStage()).isEqualTo(LobbyStage.FINISHED);
        assertThat(gameService.playAgain(code, ben.getId())).isFalse();
        String finishedId = gameService.snapshot(code).orElseThrow().board().gameId();
        assertThat(gameService.snapshot(code).orElseThrow().board().gameId()).isEqualTo(finishedId);

        // Ann would normally start, but a player who isn't there can't be given the turn.
        roomService.handleDisconnect("p-1");
        assertThat(gameService.playAgain(code, ann.getId())).isTrue();
        BoardMessage board = gameService.snapshot(code).orElseThrow().board();
        assertThat(board.gameOver()).isFalse();
        assertThat(board.gameId()).isNotEqualTo(finishedId);
        assertThat(board.usedCells()).isEmpty();
        assertThat(board.pickingTeam()).isEqualTo("ben");
        assertThat(board.scoreboard()).containsExactlyInAnyOrder(new TeamScore("ann", 0), new TeamScore("ben", 0));
        assertThat(solo.getStage()).isEqualTo(LobbyStage.STARTED);
    }

    /** The open question, including the answer that clients aren't told. */
    private Question askedIn(String code) {
        QuestionMessage asked = gameService.snapshot(code).orElseThrow().question();
        return Stream.concat(
                        questionBank.questions(asked.category(), asked.points()).stream(),
                        Stream.of(Board.values()).flatMap(board -> questionBank.bonusQuestions(board).stream()))
                .filter(question -> question.en().equals(asked.en()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void playingAgainAsksOtherQuestions() {
        Room solo = roomService.createRoom(new RoomSettings(
                "Solo", GameMode.SINGLE, true, 0, 0, null, 30, Board.CHRISTMAS, List.of("The Nativity")));
        String code = solo.getCode();
        Player ann = roomService.joinRoom(code, "ann", "q-1", "a-key").orElseThrow();
        gameService.startGame(code, ann.getId());
        List<Question> first = playWholeBoard(code, ann);
        gameService.endQuestion(code);
        Question firstBonus = askedIn(code);
        gameService.submitAnswer(code, ann.getId(), 0);

        gameService.playAgain(code, ann.getId());
        assertThat(playWholeBoard(code, ann)).hasSize(5).doesNotContainAnyElementsOf(first);
        gameService.endQuestion(code);
        assertThat(askedIn(code)).isNotEqualTo(firstBonus);
    }

    private List<Question> playWholeBoard(String code, Player player) {
        return questionBank.pointValues().stream()
                .map(points -> {
                    gameService.selectQuestion(code, player.getId(), "The Nativity", points);
                    Question question = askedIn(code);
                    gameService.submitAnswer(code, player.getId(), question.correctOptionIndex());
                    return question;
                })
                .toList();
    }

    /** The picker chooses a Geography question; if someone else is to win it, the picker answers wrong first. */
    private void playRound(String code, Player picker, Player winner, int points) {
        gameService.selectQuestion(code, picker.getId(), "Geography", points);
        Question question = askedIn(code);
        if (picker != winner) {
            int wrongIndex = (question.correctOptionIndex() + 1) % question.en().options().size();
            gameService.submitAnswer(code, picker.getId(), wrongIndex);
        }
        gameService.submitAnswer(code, winner.getId(), question.correctOptionIndex());
    }

    private String lastPicker(String code) {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate, org.mockito.Mockito.atLeastOnce())
                .convertAndSend(eq("/topic/rooms/" + code + "/board"), captor.capture());
        return ((BoardMessage) captor.getValue()).pickingTeam();
    }

    @Test
    void snapshotFollowsTheGameForPlayersWhoComeBack() {
        String code = room.getCode();
        assertThat(gameService.snapshot(code)).isEmpty();

        gameService.startGame(code, host.getId());
        assertThat(gameService.snapshot(code).orElseThrow())
                .isEqualTo(new GameSnapshot(lastBoard(), null, List.of(), List.of()));

        gameService.selectQuestion(code, host.getId(), "Geography", 100);
        Question question = askedIn(code);
        GameSnapshot answering = gameService.snapshot(code).orElseThrow();
        assertThat(answering.question().en()).isEqualTo(question.en());
        assertThat(answering.question().stealPhase()).isFalse();
        assertThat(answering.question().durationSeconds()).isBetween(25, 30);
        assertThat(answering.wrongTeams()).isEmpty();

        int wrongIndex = (question.correctOptionIndex() + 1) % question.en().options().size();
        gameService.submitAnswer(code, host.getId(), wrongIndex);
        GameSnapshot steal = gameService.snapshot(code).orElseThrow();
        assertThat(steal.question().stealPhase()).isTrue();
        assertThat(steal.wrongTeams()).containsExactly("Red");

        gameService.submitAnswer(code, other.getId(), question.correctOptionIndex());
        assertThat(gameService.snapshot(code).orElseThrow().question()).isNull();

        // Running out of time isn't a wrong answer.
        gameService.selectQuestion(code, other.getId(), "Geography", 200);
        gameService.endQuestion(code);
        assertThat(gameService.snapshot(code).orElseThrow().wrongTeams()).isEmpty();
    }

    @Test
    void teamsGameCannotStartBeforeTeamsAreSetUp() {
        Room fresh = roomService.createRoom(
                new RoomSettings("Fresh", GameMode.TEAMS, true, 2, 2, TeamAssignment.MANUAL, 30, Board.CLASSIC, questionBank.categories(Board.CLASSIC)));
        Player freshHost = roomService.joinRoom(fresh.getCode(), "host", "f-1", "a-key").orElseThrow();
        roomService.joinRoom(fresh.getCode(), "zed", "f-2", "a-key").orElseThrow();

        assertThat(gameService.startGame(fresh.getCode(), freshHost.getId())).isFalse();
        roomService.confirmPlayers(fresh.getCode(), freshHost.getId());
        assertThat(gameService.startGame(fresh.getCode(), freshHost.getId())).isFalse();
    }

    private QuestionMessage lastQuestion(String code) {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate, org.mockito.Mockito.atLeastOnce())
                .convertAndSend(eq("/topic/rooms/" + code + "/question"), captor.capture());
        return (QuestionMessage) captor.getAllValues().getLast();
    }

    @Test
    void hostSkipsATurnOnlyOncePerTeam() {
        String code = room.getCode();
        gameService.startGame(code, host.getId());

        gameService.skipTurn(code, other.getId(), "Red");
        assertThat(lastBoard().pickingTeam()).isEqualTo("Red");

        gameService.skipTurn(code, host.getId(), "Red");
        gameService.skipTurn(code, host.getId(), "Red");
        assertThat(lastBoard().pickingTeam()).isEqualTo("Blue");
    }

    @Test
    void hostSkipsAQuestionWithoutPoints() {
        String code = room.getCode();
        gameService.startGame(code, host.getId());
        gameService.selectQuestion(code, host.getId(), "Geography", 100);

        gameService.skipQuestion(code, other.getId());
        assertThat(gameService.snapshot(code).orElseThrow().question()).isNotNull();

        gameService.skipQuestion(code, host.getId());
        assertThat(lastResults().skipped()).isTrue();
        assertThat(lastResults().winningTeam()).isNull();
        assertThat(lastBoard().pickingTeam()).isEqualTo("Blue");
        assertThat(lastBoard().usedCells()).hasSize(1);
        assertThat(lastBoard().scoreboard()).allMatch(entry -> entry.score() == 0);
    }

    @Test
    void nothingHappensWhileTheGameIsPaused() throws InterruptedException {
        String code = room.getCode();
        gameService.startGame(code, host.getId());

        gameService.setPaused(code, other.getId(), true);
        assertThat(gameService.snapshot(code).orElseThrow().board().paused()).isFalse();
        gameService.setPaused(code, host.getId(), true);
        assertThat(lastBoard().paused()).isTrue();
        gameService.selectQuestion(code, host.getId(), "Geography", 100);
        assertThat(gameService.snapshot(code).orElseThrow().question()).isNull();

        gameService.setPaused(code, host.getId(), false);
        gameService.selectQuestion(code, host.getId(), "Geography", 100);
        gameService.setPaused(code, host.getId(), true);
        assertThat(lastQuestion(code).paused()).isTrue();
        Thread.sleep(1200);
        gameService.submitAnswer(code, host.getId(), askedIn(code).correctOptionIndex());
        gameService.endQuestion(code);
        assertThat(gameService.snapshot(code).orElseThrow().question().stealPhase()).isFalse();

        gameService.setPaused(code, host.getId(), false);
        assertThat(lastQuestion(code).paused()).isFalse();
        assertThat(lastQuestion(code).durationSeconds()).isEqualTo(30);
        gameService.submitAnswer(code, host.getId(), askedIn(code).correctOptionIndex());
        assertThat(lastResults().winningTeam()).isEqualTo("Red");
    }

    @Test
    void theGameMovesOnWithoutAPlayerTheHostRemoves() {
        Room single = roomService.createRoom(new RoomSettings(
                "Solo", GameMode.SINGLE, false, 0, 0, null, 30, Board.CLASSIC, List.of("Geography")));
        String code = single.getCode();
        Player quizmaster = roomService.joinRoom(code, "host", "s-0", "k-0").orElseThrow();
        Player ann = roomService.joinRoom(code, "ann", "s-1", "k-1").orElseThrow();
        Player ben = roomService.joinRoom(code, "ben", "s-2", "k-2").orElseThrow();
        Player cat = roomService.joinRoom(code, "cat", "s-3", "k-3").orElseThrow();
        gameService.startGame(code, quizmaster.getId());

        // On their turn to pick
        gameService.removePlayer(code, quizmaster.getId(), ann.getId());
        BoardMessage board = gameService.snapshot(code).orElseThrow().board();
        assertThat(board.pickingTeam()).isEqualTo("ben");
        assertThat(board.scoreboard()).extracting(TeamScore::teamName).containsExactly("ben", "cat");

        // While answering, with the game paused: the steal opens, but its clock waits
        gameService.selectQuestion(code, ben.getId(), "Geography", 100);
        gameService.setPaused(code, quizmaster.getId(), true);
        gameService.removePlayer(code, quizmaster.getId(), ben.getId());
        assertThat(lastQuestion(code).stealPhase()).isTrue();
        assertThat(lastQuestion(code).paused()).isTrue();
        gameService.setPaused(code, quizmaster.getId(), false);
        gameService.submitAnswer(code, cat.getId(), askedIn(code).correctOptionIndex());
        assertThat(gameService.snapshot(code).orElseThrow().board().scoreboard())
                .containsExactly(new TeamScore("cat", 100));

        // The last player has to stay
        assertThat(gameService.removePlayer(code, quizmaster.getId(), cat.getId())).isEmpty();
    }

    @Test
    void doublePointsAreOnlyForTheTeamThatFindsThem() {
        String code = room.getCode();
        doubleSquares = Set.of(new BoardCell("Geography", 400), new BoardCell("Geography", 300));
        gameService.startGame(code, host.getId());

        gameService.selectQuestion(code, host.getId(), "Geography", 400);
        assertThat(gameService.snapshot(code).orElseThrow().question().doublePoints()).isTrue();
        gameService.submitAnswer(code, host.getId(), askedIn(code).correctOptionIndex());
        assertThat(lastResults().points()).isEqualTo(800);

        gameService.selectQuestion(code, other.getId(), "Geography", 300);
        Question question = askedIn(code);
        gameService.submitAnswer(code, other.getId(), (question.correctOptionIndex() + 1) % 4);
        assertThat(gameService.snapshot(code).orElseThrow().question().doublePoints()).isFalse();
        gameService.submitAnswer(code, host.getId(), question.correctOptionIndex());
        assertThat(lastResults().points()).isEqualTo(300);

        gameService.selectQuestion(code, host.getId(), "Geography", 200);
        assertThat(gameService.snapshot(code).orElseThrow().question().doublePoints()).isFalse();
        assertThat(lastResults().scoreboard())
                .containsExactly(new TeamScore("Red", 1100), new TeamScore("Blue", 0));
    }

    @Test
    void everyoneAnswersTheBonusQuestionOnceAndKeepsItSecretUntilTheEnd() {
        Room single = roomService.createRoom(new RoomSettings(
                "Solo", GameMode.SINGLE, true, 0, 0, null, 30, Board.CLASSIC, List.of("Geography")));
        String code = single.getCode();
        Player ann = roomService.joinRoom(code, "ann", "b-1", "k-1").orElseThrow();
        Player ben = roomService.joinRoom(code, "ben", "b-2", "k-2").orElseThrow();
        Player cat = roomService.joinRoom(code, "cat", "b-3", "k-3").orElseThrow();
        gameService.startGame(code, ann.getId());
        questionBank.pointValues().forEach(points -> {
            String picker = gameService.snapshot(code).orElseThrow().board().pickingTeam();
            Player player = Stream.of(ann, ben, cat)
                    .filter(p -> p.getNickname().equals(picker))
                    .findFirst()
                    .orElseThrow();
            gameService.selectQuestion(code, player.getId(), "Geography", points);
            gameService.skipQuestion(code, ann.getId());
        });

        // The intro can be paused like everything else
        gameService.setPaused(code, ann.getId(), true);
        gameService.endQuestion(code);
        assertThat(gameService.snapshot(code).orElseThrow().question()).isNull();
        gameService.setPaused(code, ann.getId(), false);
        gameService.endQuestion(code);

        Question bonus = askedIn(code);
        int right = bonus.correctOptionIndex();
        int wrong = (right + 1) % 4;
        gameService.submitAnswer(code, cat.getId(), wrong);
        gameService.submitAnswer(code, cat.getId(), right);
        GameSnapshot waiting = gameService.snapshot(code).orElseThrow();
        assertThat(waiting.question().bonus()).isTrue();
        assertThat(waiting.question().points()).isEqualTo(300);
        assertThat(waiting.answeredTeams()).containsExactly("cat");
        assertThat(waiting.wrongTeams()).isEmpty();
        verify(messagingTemplate, org.mockito.Mockito.never())
                .convertAndSend(eq("/topic/rooms/" + code + "/wrong"), any(Object.class));

        gameService.submitAnswer(code, ann.getId(), right);
        // Nobody waits for someone who has left.
        roomService.handleDisconnect("b-3");
        gameService.submitAnswer(code, ben.getId(), right);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate, org.mockito.Mockito.atLeastOnce())
                .convertAndSend(eq("/topic/rooms/" + code + "/results"), captor.capture());
        ResultsMessage results = (ResultsMessage) captor.getValue();
        assertThat(results.bonus()).isTrue();
        assertThat(results.answers()).isEqualTo(Map.of("ann", right, "ben", right, "cat", wrong));
        BoardMessage board = gameService.snapshot(code).orElseThrow().board();
        assertThat(board.gameOver()).isTrue();
        assertThat(board.scoreboard())
                .containsExactly(new TeamScore("ann", 300), new TeamScore("ben", 300), new TeamScore("cat", 0));
    }
}
