package com.triviaarena.backend.room;

import java.util.Optional;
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
    public void join(@DestinationVariable String code, JoinRequest request, SimpMessageHeaderAccessor headerAccessor) {
        String sessionId = headerAccessor.getSessionId();
        roomService.joinRoom(code, request.nickname(), sessionId).ifPresent(player -> broadcastPlayers(code));
    }

    @MessageMapping("/rooms/{code}/team")
    public void setTeam(@DestinationVariable String code, TeamRequest request, SimpMessageHeaderAccessor headerAccessor) {
        roomService
                .findBySessionId(headerAccessor.getSessionId())
                .ifPresent(player -> roomService
                        .setTeam(code, player.getId(), request.teamName())
                        .ifPresent(room -> broadcastPlayers(code)));
    }

    @EventListener
    public void onSessionDisconnect(SessionDisconnectEvent event) {
        SimpMessageHeaderAccessor headerAccessor = SimpMessageHeaderAccessor.wrap(event.getMessage());
        Optional<Room> room = roomService.removeBySessionId(headerAccessor.getSessionId());
        room.ifPresent(r -> broadcastPlayers(r.getCode()));
    }

    private void broadcastPlayers(String code) {
        roomService
                .getRoom(code)
                .ifPresent(room -> messagingTemplate.convertAndSend(
                        "/topic/rooms/" + code + "/players", PlayerListResponse.of(room)));
    }
}
