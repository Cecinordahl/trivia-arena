package com.triviaarena.backend.room;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class RoomServiceTest {

    private final RoomService roomService = new RoomService();

    @Test
    void createRoomGeneratesUniqueExistingCode() {
        Room room = roomService.createRoom();

        assertThat(room.getCode()).hasSize(4);
        assertThat(roomService.roomExists(room.getCode())).isTrue();
    }

    @Test
    void firstPlayerToJoinBecomesHost() {
        Room room = roomService.createRoom();

        Player first = roomService.joinRoom(room.getCode(), "alice", "session-1").orElseThrow();
        Player second = roomService.joinRoom(room.getCode(), "bob", "session-2").orElseThrow();

        assertThat(room.getHostPlayerId()).isEqualTo(first.getId());
        assertThat(room.getPlayers()).containsKeys(first.getId(), second.getId());
        assertThat(second.getNickname()).isEqualTo("bob");
    }

    @Test
    void joinRoomReturnsEmptyForUnknownCode() {
        Optional<Player> player = roomService.joinRoom("NOPE", "alice", "session-1");

        assertThat(player).isEmpty();
    }

    @Test
    void removeBySessionIdRemovesPlayerAndReassignsHost() {
        Room room = roomService.createRoom();
        Player host = roomService.joinRoom(room.getCode(), "alice", "session-1").orElseThrow();
        Player other = roomService.joinRoom(room.getCode(), "bob", "session-2").orElseThrow();

        Optional<Room> updated = roomService.removeBySessionId("session-1");

        assertThat(updated).isPresent();
        assertThat(updated.get().getPlayers()).doesNotContainKey(host.getId());
        assertThat(updated.get().getHostPlayerId()).isEqualTo(other.getId());
    }

    @Test
    void removeBySessionIdReturnsEmptyForUnknownSession() {
        roomService.createRoom();

        assertThat(roomService.removeBySessionId("unknown")).isEmpty();
    }

    @Test
    void setTeamAssignsPlayerAndRecordsTeamOrder() {
        Room room = roomService.createRoom();
        Player alice = roomService.joinRoom(room.getCode(), "alice", "session-1").orElseThrow();
        Player bob = roomService.joinRoom(room.getCode(), "bob", "session-2").orElseThrow();

        roomService.setTeam(room.getCode(), alice.getId(), "  Red Team  ");
        roomService.setTeam(room.getCode(), bob.getId(), "Blue Team");

        assertThat(alice.getTeamName()).isEqualTo("Red Team");
        assertThat(room.getTeamOrder()).containsExactly("Red Team", "Blue Team");
    }

    @Test
    void setTeamIgnoresBlankNameAndUnknownRoom() {
        Room room = roomService.createRoom();
        Player alice = roomService.joinRoom(room.getCode(), "alice", "session-1").orElseThrow();

        assertThat(roomService.setTeam(room.getCode(), alice.getId(), "   ")).isEmpty();
        assertThat(roomService.setTeam("NOPE", alice.getId(), "Red Team")).isEmpty();
        assertThat(alice.getTeamName()).isNull();
    }
}
