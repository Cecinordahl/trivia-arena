package com.triviaarena.backend.room;

import static org.assertj.core.api.Assertions.assertThat;

import com.triviaarena.backend.game.Board;
import com.triviaarena.backend.game.QuestionBank;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class RoomControllerTest {

    private final RoomService roomService = new RoomService();
    private final RoomController controller = new RoomController(roomService, new QuestionBank());

    private ResponseEntity<Map<String, String>> create(Board board, String... categories) {
        return controller.createRoom(
                new CreateRoomRequest("Quiz", GameMode.SINGLE, true, null, null, null, 30, board, List.of(categories)));
    }

    @Test
    void categoriesMustBelongToTheChosenBoard() {
        assertThat(create(Board.CLASSIC, "Music").getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(create(Board.CHRISTMAS, "Music").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(create(Board.CHRISTMAS, "The Nativity", "Music").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(create(Board.CLASSIC, "Nope").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void returningPlayersAreToldAboutTheGameAndWhetherTheyHostIt() {
        String code = create(Board.CHRISTMAS, "The Nativity").getBody().get("code");

        roomService.joinRoom(code, "alice", "session-1", "alice-key");

        assertThat(controller.checkJoin(code, "Alice", "alice-key").getBody())
                .containsEntry("gameName", "Quiz")
                .containsEntry("board", "CHRISTMAS")
                .containsEntry("stage", "WAITING")
                .containsEntry("isHost", true);
        assertThat(controller.checkJoin(code, "bob", null).getBody()).containsEntry("isHost", false);
        assertThat(controller.checkJoin(code, "alice", null).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void screenNeedsOnlyTheCode() {
        String code = create(Board.CHRISTMAS, "The Nativity").getBody().get("code");

        assertThat(controller.checkScreen(code).getBody()).containsEntry("board", "CHRISTMAS");
        assertThat(controller.checkScreen("NOPE").getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(controller.checkScreen("NOPE").getBody()).containsEntry("code", "NOT_FOUND");
    }
}
