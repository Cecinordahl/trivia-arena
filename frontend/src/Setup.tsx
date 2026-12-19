import { QRCodeSVG } from 'qrcode.react'
import { useState } from 'react'
import type { PlayerView, RoomState, TeamView } from './stomp'
import { useI18n } from './i18n'
import { joinLink, tvLink } from './joinLink'
import { RemoveButton } from './HostControls'
import { Avatar, CopyButton, PlayerName } from './ui'

const MAX_PLAYERS = 50
const MAX_TEAM_NAME = 24

export type SetupActions = {
  setExpectedPlayers: (count: number) => void
  confirmPlayers: () => void
  shuffleTeams: () => void
  assignTeam: (playerId: string, teamNumber: number | null) => void
  renameTeam: (teamNumber: number, name: string) => void
  startGame: () => void
  removePlayer: (playerId: string) => void
}

type SetupProps = {
  state: RoomState
  me: PlayerView | undefined
  actions: SetupActions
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
  const { t } = useI18n()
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
        {t.save}
      </button>
      {onCancel && (
        <button className="link" onClick={onCancel}>
          {t.cancel}
        </button>
      )}
    </div>
  )
}

function StartPanel({ state, onStart }: { state: RoomState; onStart: () => void }) {
  const { t } = useI18n()
  const playing = state.players.filter((p) => p.playing)
  let blocker: string | null = null
  if (!state.readyToStart) {
    if (state.mode === 'SINGLE') blocker = t.needOnePlayer
    else if (playing.some((p) => p.teamNumber === null)) blocker = t.needEveryoneOnTeam
    else blocker = t.needPlayersOnEveryTeam
  }
  return (
    <div className="host-panel">
      <button onClick={onStart} disabled={!state.readyToStart}>
        {t.startGame}
      </button>
      {blocker && <p className="hint">{blocker}</p>}
    </div>
  )
}

function Invite({ code }: { code: string }) {
  const { t } = useI18n()
  const link = joinLink(code)
  return (
    <div className="invite">
      <QRCodeSVG className="qr-code" value={link} size={148} marginSize={4} title={t.qrCode} />
      <div>
        <p className="share">
          {t.shareCode} <span className="room-code">{code}</span>
          <CopyButton text={code} label={t.copyCode} />
        </p>
        <p className="hint">{t.scanToJoin}</p>
        <p className="join-link">
          <a href={link}>{link.replace(/^https?:\/\//, '')}</a>
          <CopyButton text={link} label={t.copyLink} />
        </p>
      </div>
    </div>
  )
}

/** For the host: opens the game on a screen everyone can see. */
function TvPanel({ state }: { state: RoomState }) {
  const { language, t } = useI18n()
  const link = tvLink(state.roomCode, language)
  return (
    <div className="tv-panel">
      <p>
        <span aria-hidden>📺</span>{' '}
        <a href={link} target="_blank" rel="noopener">
          {t.showOnTv}
        </a>
        <CopyButton text={link} label={t.copyTvLink} />
      </p>
      <p className="hint">{state.hasScreen ? `✓ ${t.tvConnected}` : t.tvPanelHint(state.roomCode)}</p>
    </div>
  )
}

function WaitingStage({ state, me, actions }: SetupProps) {
  const { t } = useI18n()
  const [editingCount, setEditingCount] = useState(false)
  const isHost = me?.isHost ?? false
  const playing = state.players.filter((p) => p.playing)
  const isTeams = state.mode === 'TEAMS'
  const allHere = isTeams && playing.length >= state.expectedPlayers

  return (
    <div className="card waiting">
      <Invite code={state.roomCode} />
      {isHost && <TvPanel state={state} />}
      {isTeams && (
        <p className="progress">
          <span aria-hidden>👥</span> <strong>{playing.length}</strong> {t.of}{' '}
          <strong>{state.expectedPlayers}</strong> {t.playersHaveJoined}
        </p>
      )}

      <ul className="player-list">
        {state.players.map((player) => (
          <li key={player.id}>
            <Avatar name={player.nickname} />
            <PlayerName player={player} />
            {player.isHost && <span className="chip host">{t.host}</span>}
            {!player.playing && <span className="chip">{t.notPlaying}</span>}
            {player.id === me?.id && <span className="chip team">{t.you}</span>}
            {isHost && !player.isHost && <RemoveButton player={player} onRemove={actions.removePlayer} />}
          </li>
        ))}
        {state.players.length === 0 && <li>{t.connecting}</li>}
      </ul>

      {isHost && isTeams && allHere && !editingCount && (
        <div className="callout">
          <p>
            <strong>{t.allJoined(playing.length)}</strong>{' '}
            {state.assignment === 'RANDOM' ? t.readyToShuffle : t.readyToAssign}
          </p>
          <p className="hint">{t.joiningCloses}</p>
          <div className="row">
            <button onClick={actions.confirmPlayers}>{t.setUpTeams}</button>
            <button className="secondary" onClick={() => setEditingCount(true)}>
              {t.waitForMore}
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
              label={t.totalPlayers}
              onSave={(count) => {
                actions.setExpectedPlayers(count)
                setEditingCount(false)
              }}
              onCancel={() => setEditingCount(false)}
            />
          ) : (
            <p className="hint">
              {t.waitingForPlayers} <span aria-hidden>⏳</span>{' '}
              <button className="link" onClick={() => setEditingCount(true)}>
                {t.changePlayerCount}
              </button>
            </p>
          )}
        </div>
      )}

      {isHost && !isTeams && (
        <StartPanel state={state} onStart={actions.startGame} />
      )}

      {!isHost && <p className="hint">{isTeams ? t.waitingForTeams : t.waitingForStart}</p>}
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
  onRemove,
}: {
  team: TeamView
  members: PlayerView[]
  me: PlayerView | undefined
  takenNames: string[]
  hostAssigns: boolean
  teams: TeamView[]
  onAssign: (playerId: string, teamNumber: number | null) => void
  onRename: (name: string) => void
  /** Null when players can't be removed. */
  onRemove: ((playerId: string) => void) | null
}) {
  const { t, teamLabel } = useI18n()
  const [draft, setDraft] = useState<string | null>(null)
  const isCaptain = me !== undefined && me.id === team.captainId
  const trimmed = draft?.trim() ?? ''
  const taken = takenNames.some((n) => [n, teamLabel(n)].some((name) => name.toLowerCase() === trimmed.toLowerCase()))
  const captain = members.find((m) => m.id === team.captainId)

  return (
    <div className={me?.teamNumber === team.number ? 'team-card mine' : 'team-card'}>
      {draft === null ? (
        <div className="team-card-header">
          <h3>{teamLabel(team.name)}</h3>
          {isCaptain && (
            <button className="link" onClick={() => setDraft(teamLabel(team.name))}>
              {t.rename}
            </button>
          )}
        </div>
      ) : (
        <form
          className="rename-form"
          onSubmit={(e) => {
            e.preventDefault()
            if (!trimmed || taken) return
            if (trimmed !== teamLabel(team.name)) onRename(trimmed)
            setDraft(null)
          }}
        >
          <input value={draft} onChange={(e) => setDraft(e.target.value)} maxLength={MAX_TEAM_NAME} autoFocus />
          <div className="row">
            <button type="submit" disabled={!trimmed || taken}>
              {t.save}
            </button>
            <button type="button" className="link" onClick={() => setDraft(null)}>
              {t.cancel}
            </button>
          </div>
          {taken && <p className="error-text">{t.teamNameTaken}</p>}
        </form>
      )}

      <ul className="member-list">
        {members.map((member) => (
          <li key={member.id}>
            <Avatar name={member.nickname} size="sm" />
            <PlayerName player={member} />
            {member.id === team.captainId && <span className="chip host">{t.captain}</span>}
            {member.id === me?.id && <span className="chip team">{t.you}</span>}
            {hostAssigns && <TeamSelect player={member} teams={teams} onAssign={onAssign} />}
            {onRemove && !member.isHost && <RemoveButton player={member} onRemove={onRemove} />}
          </li>
        ))}
        {members.length === 0 && <li className="hint">{t.noPlayersYet}</li>}
      </ul>
      {me?.teamNumber === team.number && !isCaptain && captain && (
        <p className="hint">{t.captainCanRename(captain.nickname)}</p>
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
  const { t, teamLabel } = useI18n()
  return (
    <select
      className="team-select"
      aria-label={t.teamFor(player.nickname)}
      value={player.teamNumber ?? ''}
      onChange={(e) => onAssign(player.id, e.target.value === '' ? null : Number(e.target.value))}
    >
      <option value="">{t.noTeam}</option>
      {teams.map((team) => (
        <option key={team.number} value={team.number}>
          {teamLabel(team.name)}
        </option>
      ))}
    </select>
  )
}

function TeamsStage({ state, me, actions }: SetupProps) {
  const { t } = useI18n()
  const isHost = me?.isHost ?? false
  const hostAssigns = isHost && state.assignment === 'MANUAL'
  // Every team needs a player, so the server refuses to go below that.
  const canRemove = isHost && state.players.filter((p) => p.playing).length > state.teamCount
  const unassigned = state.players.filter((p) => p.playing && p.teamNumber === null)

  return (
    <>
      <div className="card">
        <h2>{t.teams}</h2>
        {isHost && state.assignment === 'RANDOM' && (
          <div className="row">
            <p className="hint">{t.shuffled}</p>
            <button className="secondary" onClick={actions.shuffleTeams}>
              {t.shuffleAgain}
            </button>
          </div>
        )}
        {hostAssigns && <p className="hint">{t.chooseTeams}</p>}

        {hostAssigns && unassigned.length > 0 && (
          <div className="team-card unassigned">
            <h3>{t.notOnTeam}</h3>
            <ul className="member-list">
              {unassigned.map((player) => (
                <li key={player.id}>
                  <PlayerName player={player} />
                  <TeamSelect player={player} teams={state.teams} onAssign={actions.assignTeam} />
                  {canRemove && !player.isHost && <RemoveButton player={player} onRemove={actions.removePlayer} />}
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
              onRemove={canRemove ? actions.removePlayer : null}
            />
          ))}
        </div>
      </div>

      {isHost ? (
        <div className="card">
          <TvPanel state={state} />
          <StartPanel state={state} onStart={actions.startGame} />
        </div>
      ) : (
        <p className="hint center">{t.waitingForStart}</p>
      )}
    </>
  )
}

function Setup(props: SetupProps) {
  return props.state.stage === 'TEAMS' ? <TeamsStage {...props} /> : <WaitingStage {...props} />
}

export default Setup
