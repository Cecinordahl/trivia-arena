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

    private final RoomController controller = new RoomController(new RoomService(), new QuestionBank());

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
    void joiningPlayersAreToldWhichBoardIsUsed() {
        String code = create(Board.CHRISTMAS, "The Nativity").getBody().get("code");

        assertThat(controller.checkJoin(code, "bob").getBody()).containsEntry("board", "CHRISTMAS");
    }
}
