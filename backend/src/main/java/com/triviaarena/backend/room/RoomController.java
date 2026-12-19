package com.triviaarena.backend.room;

import com.triviaarena.backend.game.QuestionBank;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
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

    /**
     * Checks a join before the client connects, so it can show why it can't join. Also tells a returning player how far
     * the game has come.
     */
    @GetMapping("/{code}")
    public ResponseEntity<Map<String, Object>> checkJoin(
            @PathVariable String code,
            @RequestParam(defaultValue = "") String nickname,
            @RequestHeader(name = "X-Player-Key", required = false) String playerKey) {
        JoinCheck check = roomService.checkJoin(code, nickname, playerKey);
        return switch (check) {
            case OK -> {
                Room room = roomService.getRoom(code).orElseThrow();
                RoomSettings settings = room.getSettings();
                yield ResponseEntity.ok(Map.of(
                        "gameName", settings.gameName(),
                        "board", settings.board().name(),
                        "stage", room.getStage().name(),
                        "isHost", roomService.isHost(room, nickname)));
            }
            case NOT_FOUND -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(joinError(check));
            case INVALID_NAME -> ResponseEntity.badRequest().body(joinError(check));
            case NAME_TAKEN, LOCKED -> ResponseEntity.status(HttpStatus.CONFLICT).body(joinError(check));
        };
    }

    /** Checks the code before a shared screen connects, and tells it which board's colors to use. */
    @GetMapping("/{code}/screen")
    public ResponseEntity<Map<String, Object>> checkScreen(@PathVariable String code) {
        return roomService
                .getRoom(code)
                .map(room -> ResponseEntity.ok(
                        Map.<String, Object>of("board", room.getSettings().board().name())))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(joinError(JoinCheck.NOT_FOUND)));
    }

    /** The code lets clients show the reason in the player's language. */
    private static Map<String, Object> joinError(JoinCheck check) {
        return Map.of("error", check.message(), "code", check.name());
    }
}
