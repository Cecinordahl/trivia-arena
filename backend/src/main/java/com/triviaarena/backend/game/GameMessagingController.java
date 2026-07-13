package com.triviaarena.backend.game;

import com.triviaarena.backend.room.RoomService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;

@Controller
public class GameMessagingController {

    private final RoomService roomService;
    private final GameService gameService;

    public GameMessagingController(RoomService roomService, GameService gameService) {
        this.roomService = roomService;
        this.gameService = gameService;
    }

    @MessageMapping("/rooms/{code}/game/start")
    public void start(
            @DestinationVariable String code, StartGameRequest request, SimpMessageHeaderAccessor headerAccessor) {
        roomService
                .findBySessionId(headerAccessor.getSessionId())
                .ifPresent(player -> gameService.startGame(code, player.getId(), request.answerDurationSeconds()));
    }

    @MessageMapping("/rooms/{code}/game/select")
    public void select(
            @DestinationVariable String code, SelectRequest request, SimpMessageHeaderAccessor headerAccessor) {
        roomService
                .findBySessionId(headerAccessor.getSessionId())
                .ifPresent(player -> gameService.selectQuestion(code, player.getId(), request.category(), request.points()));
    }

    @MessageMapping("/rooms/{code}/game/answer")
    public void answer(
            @DestinationVariable String code, AnswerRequest request, SimpMessageHeaderAccessor headerAccessor) {
        roomService
                .findBySessionId(headerAccessor.getSessionId())
                .ifPresent(player -> gameService.submitAnswer(code, player.getId(), request.optionIndex()));
    }
}
