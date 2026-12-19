package com.triviaarena.backend.room;

import java.util.function.Predicate;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Controller
public class RoomMessagingController {

    private final RoomService roomService;
    private final SimpMessagingTemplate messagingTemplate;

    public RoomMessagingController(RoomService roomService, SimpMessagingTemplate messagingTemplate) {
        this.roomService = roomService;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/rooms/{code}/join")
    public void join(@DestinationVariable String code, JoinRequest request, SimpMessageHeaderAccessor headers) {
        roomService
                .joinRoom(code, request.nickname(), headers.getSessionId(), request.playerKey())
                .ifPresent(player -> broadcastState(code));
    }

    /** A shared screen follows the game without being a player. */
    @MessageMapping("/rooms/{code}/watch")
    public void watch(@DestinationVariable String code, SimpMessageHeaderAccessor headers) {
        if (roomService.watchRoom(code, headers.getSessionId())) {
            broadcastState(code);
        }
    }

    @MessageMapping("/rooms/{code}/expected-players")
    public void setExpectedPlayers(
            @DestinationVariable String code, ExpectedPlayersRequest request, SimpMessageHeaderAccessor headers) {
        asPlayer(code, headers, playerId -> roomService.setExpectedPlayers(code, playerId, request.count()));
    }

    @MessageMapping("/rooms/{code}/confirm-players")
    public void confirmPlayers(@DestinationVariable String code, SimpMessageHeaderAccessor headers) {
        asPlayer(code, headers, playerId -> roomService.confirmPlayers(code, playerId));
    }

    @MessageMapping("/rooms/{code}/shuffle")
    public void shuffle(@DestinationVariable String code, SimpMessageHeaderAccessor headers) {
        asPlayer(code, headers, playerId -> roomService.shuffleTeams(code, playerId));
    }

    @MessageMapping("/rooms/{code}/assign")
    public void assign(@DestinationVariable String code, AssignTeamRequest request, SimpMessageHeaderAccessor headers) {
        asPlayer(code, headers,
                playerId -> roomService.assignPlayer(code, playerId, request.playerId(), request.teamNumber()));
    }

    @MessageMapping("/rooms/{code}/rename-team")
    public void renameTeam(
            @DestinationVariable String code, RenameTeamRequest request, SimpMessageHeaderAccessor headers) {
        asPlayer(code, headers,
                playerId -> roomService.renameTeam(code, playerId, request.teamNumber(), request.name()));
    }

    @EventListener
    public void onSessionDisconnect(SessionDisconnectEvent event) {
        SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.wrap(event.getMessage());
        roomService.handleDisconnect(headers.getSessionId()).ifPresent(room -> broadcastState(room.getCode()));
    }

    /** Runs the action as the player behind this connection and broadcasts the room if it changed. */
    private void asPlayer(String code, SimpMessageHeaderAccessor headers, Predicate<String> action) {
        roomService
                .findBySessionId(headers.getSessionId())
                .filter(player -> action.test(player.getId()))
                .ifPresent(player -> broadcastState(code));
    }

    public void announceRemoved(String code, Player player) {
        messagingTemplate.convertAndSend(
                "/topic/rooms/" + code + "/removed", new PlayerRemovedMessage(player.getNickname()));
        broadcastState(code);
    }

    public void broadcastState(String code) {
        roomService
                .getRoom(code)
                .ifPresent(room -> messagingTemplate.convertAndSend(
                        "/topic/rooms/" + code + "/state", RoomStateResponse.of(room)));
    }
}
