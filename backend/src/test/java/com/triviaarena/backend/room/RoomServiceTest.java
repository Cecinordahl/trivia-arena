package com.triviaarena.backend.room;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.triviaarena.backend.game.Board;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;

class RoomServiceTest {

    private static final List<String> CATEGORIES = List.of("Science");

    private final RoomService roomService = new RoomService();

    private Room teamsRoom(int players, int teams, TeamAssignment assignment, boolean hostPlays) {
        return roomService.createRoom(
                new RoomSettings("Quiz", GameMode.TEAMS, hostPlays, players, teams, assignment, 30, Board.CLASSIC, CATEGORIES));
    }

    private Player join(Room room, String name) {
        return roomService.joinRoom(room.getCode(), name, "session-" + name, "key-" + name).orElseThrow();
    }

    @Test
    void createRoomGeneratesUniqueExistingCode() {
        Room room = teamsRoom(4, 2, TeamAssignment.RANDOM, true);

        assertThat(room.getCode()).hasSize(4);
        assertThat(roomService.roomExists(room.getCode())).isTrue();
        assertThat(room.getTeams()).extracting(Team::getName).containsExactly("Team 1", "Team 2");
    }

    @Test
    void settingsRejectInvalidValues() {
        assertThatThrownBy(() -> new RoomSettings(" ", GameMode.SINGLE, true, 0, 0, null, 30, Board.CLASSIC, CATEGORIES))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RoomSettings("Q", GameMode.TEAMS, true, 4, 1, TeamAssignment.RANDOM, 30, Board.CLASSIC, CATEGORIES))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RoomSettings("Q", GameMode.TEAMS, true, 2, 3, TeamAssignment.RANDOM, 30, Board.CLASSIC, CATEGORIES))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RoomSettings("Q", GameMode.TEAMS, true, 4, 2, null, 30, Board.CLASSIC, CATEGORIES))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void settingsRejectBadAnswerTimeOrNoCategories() {
        for (int seconds : new int[] {9, 301}) {
            assertThatThrownBy(() -> new RoomSettings("Q", GameMode.SINGLE, true, 0, 0, null, seconds, Board.CLASSIC, CATEGORIES))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> new RoomSettings("Q", GameMode.SINGLE, true, 0, 0, null, 30, Board.CLASSIC, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RoomSettings("Q", GameMode.SINGLE, true, 0, 0, null, 30, Board.CLASSIC, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void firstPlayerIsHostAndHostWhoOnlyHostsIsNotPlaying() {
        Room room = teamsRoom(2, 2, TeamAssignment.RANDOM, false);

        Player host = join(room, "alice");
        Player bob = join(room, "bob");

        assertThat(room.getHostPlayerId()).isEqualTo(host.getId());
        assertThat(host.isPlaying()).isFalse();
        assertThat(bob.isPlaying()).isTrue();
        assertThat(room.playingPlayers()).containsExactly(bob);
    }

    @Test
    void duplicateNamesAreRefusedIgnoringCase() {
        Room room = teamsRoom(2, 2, TeamAssignment.RANDOM, true);
        join(room, "Alice");

        assertThat(roomService.checkJoin(room.getCode(), "alice ", "other-key")).isEqualTo(JoinCheck.NAME_TAKEN);
        assertThat(roomService.joinRoom(room.getCode(), "ALICE", "other", "other-key")).isEmpty();
        assertThat(roomService.checkJoin("NOPE", "bob", "other-key")).isEqualTo(JoinCheck.NOT_FOUND);
        assertThat(roomService.checkJoin(room.getCode(), "  ", "other-key")).isEqualTo(JoinCheck.INVALID_NAME);
    }

    @Test
    void confirmNeedsExpectedPlayersThenClosesJoining() {
        Room room = teamsRoom(3, 2, TeamAssignment.MANUAL, true);
        Player host = join(room, "alice");
        join(room, "bob");

        assertThat(roomService.confirmPlayers(room.getCode(), host.getId())).isFalse();
        assertThat(roomService.setExpectedPlayers(room.getCode(), host.getId(), 2)).isTrue();
        assertThat(roomService.confirmPlayers(room.getCode(), host.getId())).isTrue();

        assertThat(room.getStage()).isEqualTo(LobbyStage.TEAMS);
        assertThat(roomService.checkJoin(room.getCode(), "carol", "other-key")).isEqualTo(JoinCheck.LOCKED);
    }

    @Test
    void onlyHostCanConfirmOrChangeExpectedPlayers() {
        Room room = teamsRoom(2, 2, TeamAssignment.RANDOM, true);
        join(room, "alice");
        Player bob = join(room, "bob");

        assertThat(roomService.setExpectedPlayers(room.getCode(), bob.getId(), 5)).isFalse();
        assertThat(roomService.confirmPlayers(room.getCode(), bob.getId())).isFalse();
    }

    @Test
    void randomAssignmentSpreadsPlayersEvenlyWithACaptainPerTeam() {
        Room room = teamsRoom(7, 3, TeamAssignment.RANDOM, false);
        Player host = join(room, "host");
        for (String name : List.of("a", "b", "c", "d", "e", "f", "g")) {
            join(room, name);
        }

        assertThat(roomService.confirmPlayers(room.getCode(), host.getId())).isTrue();

        assertThat(host.getTeamNumber()).isNull();
        assertThat(room.playingPlayers()).allMatch(p -> p.getTeamNumber() != null);
        assertThat(List.of(1, 2, 3)).allMatch(n -> {
            int size = room.membersOf(n).size();
            return size == 2 || size == 3;
        });
        for (Team team : room.getTeams()) {
            assertThat(team.getCaptainPlayerId()).isEqualTo(room.membersOf(team.getNumber()).getFirst().getId());
        }
        assertThat(room.isReadyToStart()).isTrue();
    }

    @Test
    void randomAssignmentDoesNotFollowJoinOrder() {
        // With 8 players on 2 teams, join-order dealing would always give the same split. Over many shuffles the
        // first player must land on both teams.
        boolean seenTeam1 = false;
        boolean seenTeam2 = false;
        for (int i = 0; i < 50 && !(seenTeam1 && seenTeam2); i++) {
            Room room = teamsRoom(8, 2, TeamAssignment.RANDOM, true);
            Player first = join(room, "p0");
            for (int j = 1; j < 8; j++) {
                join(room, "p" + j);
            }
            roomService.confirmPlayers(room.getCode(), first.getId());
            seenTeam1 |= Objects.equals(first.getTeamNumber(), 1);
            seenTeam2 |= Objects.equals(first.getTeamNumber(), 2);
        }
        assertThat(seenTeam1 && seenTeam2).isTrue();
    }

    @Test
    void manualAssignmentMakesFirstAssignedPlayerCaptainAndPassesItOn() {
        Room room = teamsRoom(3, 2, TeamAssignment.MANUAL, true);
        Player host = join(room, "alice");
        Player bob = join(room, "bob");
        Player carol = join(room, "carol");
        roomService.confirmPlayers(room.getCode(), host.getId());

        roomService.assignPlayer(room.getCode(), host.getId(), bob.getId(), 1);
        roomService.assignPlayer(room.getCode(), host.getId(), carol.getId(), 1);
        assertThat(room.team(1).orElseThrow().getCaptainPlayerId()).isEqualTo(bob.getId());

        roomService.assignPlayer(room.getCode(), host.getId(), bob.getId(), 2);
        assertThat(room.team(1).orElseThrow().getCaptainPlayerId()).isEqualTo(carol.getId());
        assertThat(room.team(2).orElseThrow().getCaptainPlayerId()).isEqualTo(bob.getId());

        assertThat(roomService.assignPlayer(room.getCode(), bob.getId(), carol.getId(), 2)).isFalse();
        assertThat(room.isReadyToStart()).isFalse(); // alice is still unassigned
    }

    @Test
    void onlyCaptainCanRenameAndNamesMustBeUnique() {
        Room room = teamsRoom(2, 2, TeamAssignment.MANUAL, true);
        Player host = join(room, "alice");
        Player bob = join(room, "bob");
        roomService.confirmPlayers(room.getCode(), host.getId());
        roomService.assignPlayer(room.getCode(), host.getId(), host.getId(), 1);
        roomService.assignPlayer(room.getCode(), host.getId(), bob.getId(), 2);

        assertThat(roomService.renameTeam(room.getCode(), bob.getId(), 1, "Sharks")).isFalse();
        assertThat(roomService.renameTeam(room.getCode(), bob.getId(), 2, "  Sharks ")).isTrue();
        assertThat(roomService.renameTeam(room.getCode(), host.getId(), 1, "sharks")).isFalse();
        assertThat(room.team(2).orElseThrow().getName()).isEqualTo("Sharks");
        assertThat(room.teamNameOf(bob)).isEqualTo("Sharks");
    }

    @Test
    void disconnectRemovesWaitingPlayerButKeepsHostAndLockedPlayers() {
        Room room = teamsRoom(2, 2, TeamAssignment.RANDOM, true);
        Player host = join(room, "alice");
        Player bob = join(room, "bob");
        join(room, "carol");

        roomService.handleDisconnect("session-carol");
        roomService.handleDisconnect("session-alice");
        assertThat(room.getPlayers()).containsOnlyKeys(host.getId(), bob.getId());
        assertThat(host.isConnected()).isFalse();

        roomService.joinRoom(room.getCode(), "alice", "new-session", "a-key").orElseThrow();
        roomService.confirmPlayers(room.getCode(), host.getId());
        roomService.handleDisconnect("session-bob");
        assertThat(room.getPlayers()).containsKey(bob.getId());

        Player back = roomService.joinRoom(room.getCode(), "Bob", "bob-again", "a-key").orElseThrow();
        assertThat(back).isSameAs(bob);
        assertThat(bob.isConnected()).isTrue();
    }

    @Test
    void aPlayersOwnBrowserCanTakeOverAConnectionThatLooksAlive() {
        Room room = teamsRoom(2, 2, TeamAssignment.RANDOM, true);
        Player host = join(room, "alice");

        assertThat(roomService.joinRoom(room.getCode(), "alice", "stranger", "other-key")).isEmpty();
        assertThat(roomService.joinRoom(room.getCode(), "alice", "stranger", null)).isEmpty();
        assertThat(roomService.joinRoom(room.getCode(), "alice", "new-session", "key-alice")).containsSame(host);

        // The old connection closing afterwards must not mark the player as gone.
        roomService.handleDisconnect("session-alice");
        assertThat(host.isConnected()).isTrue();
    }

    @Test
    void screenWatchesWithoutBeingAPlayer() {
        Room room = teamsRoom(2, 2, TeamAssignment.RANDOM, true);

        assertThat(roomService.watchRoom(room.getCode(), "tv-1")).isTrue();
        assertThat(roomService.watchRoom(room.getCode(), "tv-2")).isTrue();
        assertThat(roomService.watchRoom("NOPE", "tv-3")).isFalse();

        assertThat(room.getPlayers()).isEmpty();
        assertThat(roomService.findBySessionId("tv-1")).isEmpty();
        assertThat(RoomStateResponse.of(room).hasScreen()).isTrue();

        // The first real player still becomes the host.
        Player host = join(room, "alice");
        assertThat(room.getHostPlayerId()).isEqualTo(host.getId());

        assertThat(roomService.handleDisconnect("tv-1")).contains(room);
        assertThat(room.hasScreen()).isTrue();
        assertThat(roomService.handleDisconnect("tv-2")).contains(room);
        assertThat(room.hasScreen()).isFalse();
        assertThat(room.getPlayers()).hasSize(1);
    }

    @Test
    void hostRemovesPlayersWhoCanComeBackOnlyWhileJoiningIsOpen() {
        Room room = teamsRoom(3, 2, TeamAssignment.MANUAL, true);
        String code = room.getCode();
        Player host = join(room, "alice");
        Player bob = join(room, "bob");

        assertThat(roomService.removePlayer(code, bob.getId(), host.getId())).isEmpty();
        assertThat(roomService.removePlayer(code, host.getId(), host.getId())).isEmpty();
        assertThat(roomService.removePlayer(code, host.getId(), bob.getId())).contains(bob);
        assertThat(roomService.findBySessionId("session-bob")).isEmpty();

        bob = join(room, "bob");
        Player cleo = join(room, "cleo");
        roomService.confirmPlayers(code, host.getId());
        roomService.assignPlayer(code, host.getId(), bob.getId(), 1);
        roomService.assignPlayer(code, host.getId(), cleo.getId(), 1);

        assertThat(roomService.removePlayer(code, host.getId(), bob.getId())).contains(bob);
        assertThat(room.team(1).orElseThrow().getCaptainPlayerId()).isEqualTo(cleo.getId());
        assertThat(roomService.checkJoin(code, "bob", "key-bob")).isEqualTo(JoinCheck.LOCKED);
        // Two teams need two players.
        assertThat(roomService.removePlayer(code, host.getId(), cleo.getId())).isEmpty();
    }
}
