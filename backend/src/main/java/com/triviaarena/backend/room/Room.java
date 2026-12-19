package com.triviaarena.backend.room;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

/** Multi-step changes are made while holding the room's monitor (see {@link RoomService}). */
public class Room {

    private final String code;
    private final Instant createdAt = Instant.now();
    private final RoomSettings settings;
    private final Map<String, Player> players = new ConcurrentHashMap<>();
    /** Connections showing the game on a shared screen. They aren't players. */
    private final Set<String> screenSessionIds = ConcurrentHashMap.newKeySet();
    private final List<Team> teams;
    private final AtomicLong sequence = new AtomicLong();
    private final AtomicLong stateVersion = new AtomicLong();
    private volatile String hostPlayerId;
    private volatile LobbyStage stage = LobbyStage.WAITING;
    private volatile int expectedPlayers;

    public Room(String code, RoomSettings settings) {
        this.code = code;
        this.settings = settings;
        this.expectedPlayers = settings.expectedPlayers();
        this.teams = IntStream.rangeClosed(1, settings.teamCount()).mapToObj(Team::new).toList();
    }

    public String getCode() {
        return code;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public RoomSettings getSettings() {
        return settings;
    }

    public Map<String, Player> getPlayers() {
        return players;
    }

    void addScreen(String sessionId) {
        screenSessionIds.add(sessionId);
    }

    /** Returns true if the connection was a shared screen. */
    boolean removeScreen(String sessionId) {
        return screenSessionIds.remove(sessionId);
    }

    /** Whether the game is shown on a shared screen right now, so phones can leave out what is on it. */
    public boolean hasScreen() {
        return !screenSessionIds.isEmpty();
    }

    public List<Team> getTeams() {
        return teams;
    }

    public Optional<Team> team(int number) {
        return number >= 1 && number <= teams.size() ? Optional.of(teams.get(number - 1)) : Optional.empty();
    }

    public String getHostPlayerId() {
        return hostPlayerId;
    }

    void setHostPlayerId(String hostPlayerId) {
        this.hostPlayerId = hostPlayerId;
    }

    public LobbyStage getStage() {
        return stage;
    }

    public void setStage(LobbyStage stage) {
        this.stage = stage;
    }

    public int getExpectedPlayers() {
        return expectedPlayers;
    }

    void setExpectedPlayers(int expectedPlayers) {
        this.expectedPlayers = expectedPlayers;
    }

    long nextStateVersion() {
        return stateVersion.incrementAndGet();
    }

    long nextSequence() {
        return sequence.incrementAndGet();
    }

    /** Players who take part (everyone except a host who only hosts), in join order. */
    public List<Player> playingPlayers() {
        return players.values().stream()
                .filter(Player::isPlaying)
                .sorted(Comparator.comparingLong(Player::getJoinOrder))
                .toList();
    }

    /** Members of a team, in the order they were put on it. */
    public List<Player> membersOf(int teamNumber) {
        return players.values().stream()
                .filter(p -> Integer.valueOf(teamNumber).equals(p.getTeamNumber()))
                .sorted(Comparator.comparingLong(Player::getAssignedOrder))
                .toList();
    }

    /** The name the player competes under: their team's name, or their own name in single mode. */
    public String teamNameOf(Player player) {
        if (!player.isPlaying()) {
            return null;
        }
        if (settings.mode() == GameMode.SINGLE) {
            return player.getNickname();
        }
        Integer number = player.getTeamNumber();
        return number == null ? null : team(number).map(Team::getName).orElse(null);
    }

    /** The competitors when the game starts, in turn order. */
    public List<String> competitorNames() {
        return settings.mode() == GameMode.SINGLE
                ? playingPlayers().stream().map(Player::getNickname).toList()
                : teams.stream().map(Team::getName).toList();
    }

    /** Whether anyone competing under this name is connected right now. */
    public boolean isConnected(String competitorName) {
        return players.values().stream()
                .anyMatch(player -> player.isConnected() && competitorName.equals(teamNameOf(player)));
    }

    public boolean isReadyToStart() {
        List<Player> playing = playingPlayers();
        if (settings.mode() == GameMode.SINGLE) {
            return stage == LobbyStage.WAITING && !playing.isEmpty();
        }
        return stage == LobbyStage.TEAMS
                && playing.stream().allMatch(p -> p.getTeamNumber() != null)
                && teams.stream().noneMatch(t -> membersOf(t.getNumber()).isEmpty());
    }
}
