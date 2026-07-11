package com.triviaarena.backend.room;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @PostMapping
    public Map<String, String> createRoom() {
        Room room = roomService.createRoom();
        return Map.of("code", room.getCode());
    }

    @GetMapping("/{code}")
    public ResponseEntity<Void> getRoom(@PathVariable String code) {
        return roomService.roomExists(code) ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }
}
