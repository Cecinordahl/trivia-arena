import { useState, type CSSProperties } from 'react'
import type { TeamScore } from './stomp'
import { useI18n } from './i18n'
import { Avatar } from './ui'

type EndingProps = {
  scoreboard: TeamScore[]
  isHost: boolean
  onPlayAgain: () => void
}

const MEDALS = ['🥇', '🥈', '🥉']
const CONFETTI_COLORS = ['#f4c64e', '#e5484d', '#3fa66b', '#5b8def', '#b57be0', '#fffbea']
const CONFETTI_COUNT = 70

function Confetti() {
  const [pieces] = useState(() =>
    Array.from({ length: CONFETTI_COUNT }, (_, index) => ({
      left: `${Math.random() * 100}%`,
      background: CONFETTI_COLORS[index % CONFETTI_COLORS.length],
      animationDelay: `${Math.random() * 2}s`,
      animationDuration: `${2.5 + Math.random() * 2}s`,
    })),
  )
  return (
    <div className="confetti" aria-hidden>
      {pieces.map((style, index) => (
        <span key={index} style={style} />
      ))}
    </div>
  )
}

/** The final result: the top three on a podium, everyone else in a list. Equal scores share a place. */
function Ending({ scoreboard, isHost, onPlayAgain }: EndingProps) {
  const { language, t, teamLabel } = useI18n()
  const ranked = scoreboard.map((entry) => ({
    name: teamLabel(entry.teamName),
    score: entry.score,
    place: 1 + scoreboard.filter((other) => other.score > entry.score).length,
  }))
  // No medals for zero points.
  const podium = ranked.slice(0, 3).filter((entry) => entry.score > 0)
  const rest = ranked.slice(podium.length)
  const winners = ranked.filter((entry) => entry.place === 1 && entry.score > 0).map((entry) => entry.name)

  const names = new Intl.ListFormat(language, { type: 'conjunction' }).format(winners)
  let headline = t.noWinner
  if (winners.length === 1) headline = t.winner(names)
  else if (winners.length > 1) headline = t.tie(names)

  return (
    <div className="card ending">
      {winners.length > 0 && <Confetti />}
      <p className="status-line">{t.gameOver}</p>
      <h2 className="winner-headline">{headline}</h2>

      {podium.length > 0 && (
        <ol className="podium">
          {podium.map((entry, index) => (
            <li key={entry.name} style={{ '--position': [2, 1, 3][index] } as CSSProperties}>
              <Avatar name={entry.name} />
              <span className="podium-name">{entry.name}</span>
              <span className={`podium-step place-${entry.place}`}>
                <span role="img" aria-label={t.place(entry.place)}>
                  {MEDALS[entry.place - 1]}
                </span>
                <span className="podium-score">{entry.score}</span>
              </span>
            </li>
          ))}
        </ol>
      )}

      {rest.length > 0 && (
        <ul className="scoreboard">
          {rest.map((entry) => (
            <li key={entry.name}>
              <span className="score-name">
                {entry.place}. <Avatar name={entry.name} size="sm" /> {entry.name}
              </span>
              <span className="score">{entry.score}</span>
            </li>
          ))}
        </ul>
      )}

      <div className="play-again">
        {isHost ? <button onClick={onPlayAgain}>{t.playAgain}</button> : <p className="hint">{t.hostCanPlayAgain}</p>}
      </div>
    </div>
  )
}

export default Ending
