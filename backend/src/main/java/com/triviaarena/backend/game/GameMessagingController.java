package com.triviaarena.backend.game;

import com.triviaarena.backend.room.RoomMessagingController;
import com.triviaarena.backend.room.RoomService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.springframework.stereotype.Controller;

@Controller
public class GameMessagingController {

    private final RoomService roomService;
    private final GameService gameService;
    private final RoomMessagingController roomMessaging;

    public GameMessagingController(
            RoomService roomService, GameService gameService, RoomMessagingController roomMessaging) {
        this.roomService = roomService;
        this.gameService = gameService;
        this.roomMessaging = roomMessaging;
    }

    @MessageMapping("/rooms/{code}/game/start")
    public void start(@DestinationVariable String code, SimpMessageHeaderAccessor headerAccessor) {
        roomService
                .findBySessionId(headerAccessor.getSessionId())
                .filter(player -> gameService.startGame(code, player.getId()))
                .ifPresent(player -> roomMessaging.broadcastState(code));
    }

    @MessageMapping("/rooms/{code}/game/again")
    public void playAgain(@DestinationVariable String code, SimpMessageHeaderAccessor headerAccessor) {
        roomService
                .findBySessionId(headerAccessor.getSessionId())
                .filter(player -> gameService.playAgain(code, player.getId()))
                .ifPresent(player -> roomMessaging.broadcastState(code));
    }

    /** Sent only to the client that subscribes, so a player who comes back sees the game as it is now. */
    @SubscribeMapping("/rooms/{code}/game")
    public GameSnapshot current(@DestinationVariable String code) {
        return gameService.snapshot(code).orElse(null);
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
