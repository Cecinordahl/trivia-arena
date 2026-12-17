import { useState } from 'react'
import type { PlayerView, RoomState, TeamView } from './stomp'
import { Avatar, CopyButton } from './ui'

const MIN_ANSWER_SECONDS = 10
const MAX_ANSWER_SECONDS = 300
const MAX_PLAYERS = 50
const MAX_TEAM_NAME = 24

export type SetupActions = {
  setExpectedPlayers: (count: number) => void
  confirmPlayers: () => void
  shuffleTeams: () => void
  assignTeam: (playerId: string, teamNumber: number | null) => void
  renameTeam: (teamNumber: number, name: string) => void
  startGame: () => void
}

type SetupProps = {
  state: RoomState
  me: PlayerView | undefined
  answerSeconds: number
  onAnswerSecondsChange: (seconds: number) => void
  actions: SetupActions
}

function formatDuration(totalSeconds: number): string {
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${minutes}:${seconds.toString().padStart(2, '0')}`
}

function PlayerName({ player }: { player: PlayerView }) {
  return (
    <span className={player.connected ? undefined : 'disconnected'} title={player.connected ? undefined : 'Disconnected'}>
      {player.nickname}
    </span>
  )
}

function ExpectedPlayersEditor({
  initial,
  min,
  label,
  onSave,
  onCancel,
}: {
  initial: number
  min: number
  label: string
  onSave: (count: number) => void
  onCancel?: () => void
}) {
  const [value, setValue] = useState(initial)
  const valid = value >= min && value <= MAX_PLAYERS
  return (
    <div className="row">
      <label className="inline-label" htmlFor="expected-players">
        {label}
      </label>
      <input
        id="expected-players"
        type="number"
        className="number-input"
        min={min}
        max={MAX_PLAYERS}
        value={Number.isNaN(value) ? '' : value}
        onChange={(e) => setValue(e.target.valueAsNumber)}
      />
      <button className="secondary" disabled={!valid} onClick={() => onSave(value)}>
        Save
      </button>
      {onCancel && (
        <button className="link" onClick={onCancel}>
          Cancel
        </button>
      )}
    </div>
  )
}

function StartPanel({
  state,
  answerSeconds,
  onAnswerSecondsChange,
  onStart,
}: {
  state: RoomState
  answerSeconds: number
  onAnswerSecondsChange: (seconds: number) => void
  onStart: () => void
}) {
  const playing = state.players.filter((p) => p.playing)
  let blocker: string | null = null
  if (!state.readyToStart) {
    if (state.mode === 'SINGLE') blocker = 'Waiting for at least one player'
    else if (playing.some((p) => p.teamNumber === null)) blocker = 'Put every player on a team first'
    else blocker = 'Every team needs at least one player'
  }
  return (
    <div className="host-panel">
      <div className="field">
        <label>
          Answer time: <span className="slider-value">{formatDuration(answerSeconds)}</span>
        </label>
        <input
          type="range"
          min={MIN_ANSWER_SECONDS}
          max={MAX_ANSWER_SECONDS}
          step={5}
          value={answerSeconds}
          onChange={(e) => onAnswerSecondsChange(Number(e.target.value))}
        />
      </div>
      <button onClick={onStart} disabled={!state.readyToStart}>
        Start game
      </button>
      {blocker && <p className="hint">{blocker}</p>}
    </div>
  )
}

function WaitingStage({ state, me, answerSeconds, onAnswerSecondsChange, actions }: SetupProps) {
  const [editingCount, setEditingCount] = useState(false)
  const isHost = me?.isHost ?? false
  const playing = state.players.filter((p) => p.playing)
  const isTeams = state.mode === 'TEAMS'
  const allHere = isTeams && playing.length >= state.expectedPlayers

  return (
    <div className="card">
      <p className="share">
        Share this code: <span className="room-code">{state.roomCode}</span>
        <CopyButton text={state.roomCode} />
      </p>
      {isTeams && (
        <p className="progress">
          <span aria-hidden>👥</span> <strong>{playing.length}</strong> of <strong>{state.expectedPlayers}</strong> players have joined
        </p>
      )}

      <ul className="player-list">
        {state.players.map((player) => (
          <li key={player.id}>
            <Avatar name={player.nickname} />
            <PlayerName player={player} />
            {player.isHost && <span className="chip host">Host</span>}
            {!player.playing && <span className="chip">Not playing</span>}
            {player.id === me?.id && <span className="chip team">You</span>}
          </li>
        ))}
        {state.players.length === 0 && <li>Connecting...</li>}
      </ul>

      {isHost && isTeams && allHere && !editingCount && (
        <div className="callout">
          <p>
            <strong>All {playing.length} players have joined.</strong> Ready to {' '}
            {state.assignment === 'RANDOM' ? 'shuffle them into teams' : 'put them on teams'}?
          </p>
          <p className="hint">Nobody else can join after this.</p>
          <div className="row">
            <button onClick={actions.confirmPlayers}>Yes, set up teams</button>
            <button className="secondary" onClick={() => setEditingCount(true)}>
              Wait for more players
            </button>
          </div>
        </div>
      )}

      {isHost && isTeams && (!allHere || editingCount) && (
        <div className="host-panel">
          {editingCount ? (
            <ExpectedPlayersEditor
              initial={Math.max(state.expectedPlayers, playing.length) + 1}
              min={Math.max(state.teamCount, playing.length + 1)}
              label="Total players to wait for:"
              onSave={(count) => {
                actions.setExpectedPlayers(count)
                setEditingCount(false)
              }}
              onCancel={() => setEditingCount(false)}
            />
          ) : (
            <p className="hint">
              Waiting for players to join... <span aria-hidden>⏳</span>{' '}
              <button className="link" onClick={() => setEditingCount(true)}>
                Change number of players
              </button>
            </p>
          )}
        </div>
      )}

      {isHost && !isTeams && (
        <StartPanel
          state={state}
          answerSeconds={answerSeconds}
          onAnswerSecondsChange={onAnswerSecondsChange}
          onStart={actions.startGame}
        />
      )}

      {!isHost && <p className="hint">Waiting for the host to {isTeams ? 'set up teams' : 'start the game'}...</p>}
    </div>
  )
}

function TeamCard({
  team,
  members,
  me,
  takenNames,
  hostAssigns,
  teams,
  onAssign,
  onRename,
}: {
  team: TeamView
  members: PlayerView[]
  me: PlayerView | undefined
  takenNames: string[]
  hostAssigns: boolean
  teams: TeamView[]
  onAssign: (playerId: string, teamNumber: number | null) => void
  onRename: (name: string) => void
}) {
  const [draft, setDraft] = useState<string | null>(null)
  const isCaptain = me !== undefined && me.id === team.captainId
  const trimmed = draft?.trim() ?? ''
  const taken = takenNames.some((n) => n.toLowerCase() === trimmed.toLowerCase())
  const captain = members.find((m) => m.id === team.captainId)

  return (
    <div className={me?.teamNumber === team.number ? 'team-card mine' : 'team-card'}>
      {draft === null ? (
        <div className="team-card-header">
          <h3>{team.name}</h3>
          {isCaptain && (
            <button className="link" onClick={() => setDraft(team.name)}>
              Rename
            </button>
          )}
        </div>
      ) : (
        <form
          className="rename-form"
          onSubmit={(e) => {
            e.preventDefault()
            if (!trimmed || taken) return
            onRename(trimmed)
            setDraft(null)
          }}
        >
          <input value={draft} onChange={(e) => setDraft(e.target.value)} maxLength={MAX_TEAM_NAME} autoFocus />
          <div className="row">
            <button type="submit" disabled={!trimmed || taken}>
              Save
            </button>
            <button type="button" className="link" onClick={() => setDraft(null)}>
              Cancel
            </button>
          </div>
          {taken && <p className="error-text">Another team already has that name</p>}
        </form>
      )}

      <ul className="member-list">
        {members.map((member) => (
          <li key={member.id}>
            <Avatar name={member.nickname} size="sm" />
            <PlayerName player={member} />
            {member.id === team.captainId && <span className="chip host">Captain</span>}
            {member.id === me?.id && <span className="chip team">You</span>}
            {hostAssigns && <TeamSelect player={member} teams={teams} onAssign={onAssign} />}
          </li>
        ))}
        {members.length === 0 && <li className="hint">No players yet</li>}
      </ul>
      {me?.teamNumber === team.number && !isCaptain && captain && (
        <p className="hint">{captain.nickname} is captain and can rename the team.</p>
      )}
    </div>
  )
}

function TeamSelect({
  player,
  teams,
  onAssign,
}: {
  player: PlayerView
  teams: TeamView[]
  onAssign: (playerId: string, teamNumber: number | null) => void
}) {
  return (
    <select
      className="team-select"
      aria-label={`Team for ${player.nickname}`}
      value={player.teamNumber ?? ''}
      onChange={(e) => onAssign(player.id, e.target.value === '' ? null : Number(e.target.value))}
    >
      <option value="">No team</option>
      {teams.map((team) => (
        <option key={team.number} value={team.number}>
          {team.name}
        </option>
      ))}
    </select>
  )
}

function TeamsStage({ state, me, answerSeconds, onAnswerSecondsChange, actions }: SetupProps) {
  const isHost = me?.isHost ?? false
  const hostAssigns = isHost && state.assignment === 'MANUAL'
  const unassigned = state.players.filter((p) => p.playing && p.teamNumber === null)

  return (
    <>
      <div className="card">
        <h2>Teams</h2>
        {isHost && state.assignment === 'RANDOM' && (
          <div className="row">
            <p className="hint">Players were shuffled at random.</p>
            <button className="secondary" onClick={actions.shuffleTeams}>
              Shuffle again
            </button>
          </div>
        )}
        {hostAssigns && <p className="hint">Choose a team for each player.</p>}

        {hostAssigns && unassigned.length > 0 && (
          <div className="team-card unassigned">
            <h3>Not on a team yet</h3>
            <ul className="member-list">
              {unassigned.map((player) => (
                <li key={player.id}>
                  <PlayerName player={player} />
                  <TeamSelect player={player} teams={state.teams} onAssign={actions.assignTeam} />
                </li>
              ))}
            </ul>
          </div>
        )}

        <div className="team-grid">
          {state.teams.map((team) => (
            <TeamCard
              key={team.number}
              team={team}
              members={state.players
                .filter((p) => p.teamNumber === team.number)
                .sort((x, y) => Number(y.id === team.captainId) - Number(x.id === team.captainId))}
              me={me}
              takenNames={state.teams.filter((t) => t.number !== team.number).map((t) => t.name)}
              hostAssigns={hostAssigns}
              teams={state.teams}
              onAssign={actions.assignTeam}
              onRename={(name) => actions.renameTeam(team.number, name)}
            />
          ))}
        </div>
      </div>

      {isHost ? (
        <div className="card">
          <StartPanel
            state={state}
            answerSeconds={answerSeconds}
            onAnswerSecondsChange={onAnswerSecondsChange}
            onStart={actions.startGame}
          />
        </div>
      ) : (
        <p className="hint center">Waiting for the host to start the game...</p>
      )}
    </>
  )
}

function Setup(props: SetupProps) {
  return props.state.stage === 'TEAMS' ? <TeamsStage {...props} /> : <WaitingStage {...props} />
}

export default Setup
