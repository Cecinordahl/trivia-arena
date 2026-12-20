import { useState } from 'react'
import type { PlayerView } from './stomp'
import { useI18n } from './i18n'
import { PlayerName } from './ui'

/** Asks once more in place, since the player can't always come back. */
export function RemoveButton({ player, onRemove }: { player: PlayerView; onRemove: (playerId: string) => void }) {
  const { t } = useI18n()
  const [asking, setAsking] = useState(false)
  if (!asking) {
    return (
      <button type="button" className="link remove" aria-label={t.removeName(player.nickname)} onClick={() => setAsking(true)}>
        {t.remove}
      </button>
    )
  }
  return (
    <span className="remove row">
      <button type="button" className="small" onClick={() => onRemove(player.id)}>
        {t.removeName(player.nickname)}
      </button>
      <button type="button" className="link" onClick={() => setAsking(false)}>
        {t.cancel}
      </button>
    </span>
  )
}

type HostControlsProps = {
  players: PlayerView[]
  /** Whose turn it is to pick, when that can be skipped. */
  pickingTeam: string | null
  /** Nobody else is playing, so there are no turns or players to manage. */
  solo: boolean
  questionOpen: boolean
  paused: boolean
  onPause: (paused: boolean) => void
  onSkipTurn: (team: string) => void
  onSkipQuestion: () => void
  onRemove: (playerId: string) => void
}

/** What the host can do while the game is running. */
function HostControls({
  players,
  pickingTeam,
  solo,
  questionOpen,
  paused,
  onPause,
  onSkipTurn,
  onSkipQuestion,
  onRemove,
}: HostControlsProps) {
  const { t, teamLabel } = useI18n()
  const [showPlayers, setShowPlayers] = useState(false)
  const playing = players.filter((player) => player.playing)

  // Nothing to control while the answer is shown.
  if (solo && !paused && pickingTeam === null && !questionOpen) return null

  return (
    <section className="card host-controls">
      <h3>{t.hostControls}</h3>
      <div className="row">
        {paused ? (
          <button onClick={() => onPause(false)}>▶ {t.resume}</button>
        ) : (
          <>
            {(pickingTeam !== null || questionOpen) && (
              <button className="secondary" onClick={() => onPause(true)}>
                ⏸ {t.pause}
              </button>
            )}
            {pickingTeam !== null && !solo && (
              <button className="secondary" onClick={() => onSkipTurn(pickingTeam)}>
                ⏭ {t.skipTurn(teamLabel(pickingTeam))}
              </button>
            )}
            {questionOpen && (
              <button className="secondary" onClick={onSkipQuestion}>
                ⏭ {t.skipQuestion}
              </button>
            )}
          </>
        )}
        {!solo && (
          <button className="link" aria-expanded={showPlayers} onClick={() => setShowPlayers(!showPlayers)}>
            {showPlayers ? t.hidePlayers : t.showPlayers}
          </button>
        )}
      </div>
      {showPlayers && !solo && (
        <ul className="player-list">
          {playing.map((player) => (
            <li key={player.id}>
              <PlayerName player={player} />
              {!player.connected && <span className="chip">{t.disconnected}</span>}
              {!player.isHost && playing.length > 1 && <RemoveButton player={player} onRemove={onRemove} />}
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}

export default HostControls
