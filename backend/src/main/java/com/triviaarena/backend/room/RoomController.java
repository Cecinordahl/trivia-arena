package com.triviaarena.backend.room;

import com.triviaarena.backend.game.QuestionBank;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;
    private final QuestionBank questionBank;

    public RoomController(RoomService roomService, QuestionBank questionBank) {
        this.roomService = roomService;
        this.questionBank = questionBank;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> createRoom(@RequestBody CreateRoomRequest request) {
        try {
            RoomSettings settings = request.toSettings();
            if (!questionBank.categories(settings.board()).containsAll(settings.categories())) {
                throw new IllegalArgumentException("Choose categories from the chosen board");
            }
            Room room = roomService.createRoom(settings);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("code", room.getCode()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** Checks a join before the client connects, so it can show why it can't join. */
    @GetMapping("/{code}")
    public ResponseEntity<Map<String, String>> checkJoin(
            @PathVariable String code, @RequestParam(defaultValue = "") String nickname) {
        JoinCheck check = roomService.checkJoin(code, nickname);
        return switch (check) {
            case OK -> {
                RoomSettings settings = roomService.getRoom(code).orElseThrow().getSettings();
                yield ResponseEntity.ok(Map.of(
                        "gameName", settings.gameName(), "board", settings.board().name()));
            }
            case NOT_FOUND -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(joinError(check));
            case INVALID_NAME -> ResponseEntity.badRequest().body(joinError(check));
            case NAME_TAKEN, LOCKED -> ResponseEntity.status(HttpStatus.CONFLICT).body(joinError(check));
        };
    }

    /** The code lets clients show the reason in the player's language. */
    private static Map<String, String> joinError(JoinCheck check) {
        return Map.of("error", check.message(), "code", check.name());
    }
}
