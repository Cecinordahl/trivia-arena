package com.triviaarena.backend.game;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.triviaarena.backend.room.Player;
import com.triviaarena.backend.room.Room;
import com.triviaarena.backend.room.RoomService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessagingTemplate;

class GameServiceTest {

    private final RoomService roomService = new RoomService();
    private final QuestionBank questionBank = new QuestionBank();
    private final SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    private final GameService gameService = new GameService(roomService, questionBank, messagingTemplate);

    private Room room;
    private Player host;
    private Player other;

    @BeforeEach
    void setUp() {
        room = roomService.createRoom();
        host = roomService.joinRoom(room.getCode(), "alice", "session-1").orElseThrow();
        other = roomService.joinRoom(room.getCode(), "bob", "session-2").orElseThrow();
    }

    @Test
    void hostStartingGameBroadcastsFirstQuestion() {
        gameService.startOrAdvance(room.getCode(), host.getId());

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/rooms/" + room.getCode() + "/question"), captor.capture());
        QuestionMessage message = (QuestionMessage) captor.getValue();
        assertThat(message.questionIndex()).isEqualTo(0);
        assertThat(message.text()).isEqualTo(questionBank.get(0).text());
        assertThat(message.options()).isEqualTo(questionBank.get(0).options());
    }

    @Test
    void nonHostStartIsNoOp() {
        gameService.startOrAdvance(room.getCode(), other.getId());

        verifyNoInteractions(messagingTemplate);
    }

    @Test
    void allPlayersAnsweringEndsQuestionImmediatelyWithCorrectScores() {
        gameService.startOrAdvance(room.getCode(), host.getId());
        Question question = questionBank.get(0);
        int wrongIndex = (question.correctOptionIndex() + 1) % question.options().size();

        gameService.submitAnswer(room.getCode(), host.getId(), question.correctOptionIndex());
        gameService.submitAnswer(room.getCode(), other.getId(), wrongIndex);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/rooms/" + room.getCode() + "/results"), captor.capture());
        ResultsMessage results = (ResultsMessage) captor.getValue();
        assertThat(results.gameOver()).isFalse();
        assertThat(results.scoreboard())
                .anySatisfy(entry -> {
                    assertThat(entry.playerId()).isEqualTo(host.getId());
                    assertThat(entry.score()).isEqualTo(GameService.POINTS_PER_CORRECT_ANSWER);
                    assertThat(entry.answeredCorrectly()).isTrue();
                })
                .anySatisfy(entry -> {
                    assertThat(entry.playerId()).isEqualTo(other.getId());
                    assertThat(entry.score()).isZero();
                    assertThat(entry.answeredCorrectly()).isFalse();
                });
    }

    @Test
    void duplicateAnswerFromSamePlayerIsIgnored() {
        gameService.startOrAdvance(room.getCode(), host.getId());
        Question question = questionBank.get(0);
        int wrongIndex = (question.correctOptionIndex() + 1) % question.options().size();

        gameService.submitAnswer(room.getCode(), host.getId(), question.correctOptionIndex());
        gameService.submitAnswer(room.getCode(), host.getId(), wrongIndex);
        verify(messagingTemplate, never())
                .convertAndSend(eq("/topic/rooms/" + room.getCode() + "/results"), org.mockito.ArgumentMatchers.any(Object.class));

        gameService.submitAnswer(room.getCode(), other.getId(), wrongIndex);

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate).convertAndSend(eq("/topic/rooms/" + room.getCode() + "/results"), captor.capture());
        ResultsMessage results = (ResultsMessage) captor.getValue();
        assertThat(results.scoreboard())
                .filteredOn(entry -> entry.playerId().equals(host.getId()))
                .singleElement()
                .satisfies(entry -> assertThat(entry.score()).isEqualTo(GameService.POINTS_PER_CORRECT_ANSWER));
    }

    @Test
    void endQuestionCalledDirectlySimulatesTimeoutAndIsIdempotent() {
        gameService.startOrAdvance(room.getCode(), host.getId());

        gameService.endQuestion(room.getCode());
        gameService.endQuestion(room.getCode());

        verify(messagingTemplate, times(1))
                .convertAndSend(eq("/topic/rooms/" + room.getCode() + "/results"), org.mockito.ArgumentMatchers.any(Object.class));
    }

    @Test
    void advancingPastLastQuestionFinishesGameWithCumulativeScore() {
        String code = room.getCode();
        for (int i = 0; i < questionBank.size(); i++) {
            gameService.startOrAdvance(code, host.getId());
            Question question = questionBank.get(i);
            gameService.submitAnswer(code, host.getId(), question.correctOptionIndex());
            gameService.submitAnswer(code, other.getId(), question.correctOptionIndex());
        }

        gameService.startOrAdvance(code, host.getId());

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate, times(questionBank.size() + 1))
                .convertAndSend(eq("/topic/rooms/" + code + "/results"), captor.capture());
        ResultsMessage finalResults = (ResultsMessage) captor.getAllValues().get(captor.getAllValues().size() - 1);
        assertThat(finalResults.gameOver()).isTrue();
        assertThat(finalResults.scoreboard())
                .allSatisfy(entry ->
                        assertThat(entry.score()).isEqualTo(questionBank.size() * GameService.POINTS_PER_CORRECT_ANSWER));
    }
}
