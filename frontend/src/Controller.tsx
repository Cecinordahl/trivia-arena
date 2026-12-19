import { isUsed } from './helpers'
import type { BoardMessage, TeamScore } from './stomp'
import { useI18n } from './i18n'
import { categoryIcon } from './ui'

type ControllerBoardProps = {
  board: BoardMessage
  myTeam: string | null
  onSelect: (category: string, points: number) => void
}

/** The phone's part of the board when a TV shows the rest: squares to pick from, only when it's your turn. */
export function ControllerBoard({ board, myTeam, onSelect }: ControllerBoardProps) {
  const { t, categoryName, teamLabel } = useI18n()

  if (myTeam === null || myTeam !== board.pickingTeam) {
    return (
      <>
        <p className="board-turn">
          {board.pickingTeam ? `${teamLabel(board.pickingTeam)}${t.turnToPick}` : t.waitingForPlayers}
        </p>
        <LookAtTv />
      </>
    )
  }

  return (
    <>
      <p className="board-turn">{t.yourTurnToPick}</p>
      <ul className="pick-list">
        {board.categories
          .filter((category) => board.pointValues.some((points) => !isUsed(board, category, points)))
          .map((category) => (
            <li key={category}>
              <p className="pick-category">
                <span aria-hidden>{categoryIcon(category)}</span> {categoryName(category)}
              </p>
              <div className="pick-points">
                {board.pointValues.map((points) => {
                  const used = isUsed(board, category, points)
                  return (
                    <button
                      key={points}
                      className="board-cell"
                      aria-label={`${categoryName(category)} ${points}`}
                      disabled={used}
                      onClick={() => onSelect(category, points)}
                    >
                      {used ? '' : points}
                    </button>
                  )
                })}
              </div>
            </li>
          ))}
      </ul>
    </>
  )
}

export function LookAtTv() {
  const { t } = useI18n()
  return (
    <p className="look-at-tv">
      <span aria-hidden>📺</span> {t.lookAtTv}
    </p>
  )
}

export function MyScore({ scoreboard, myTeam }: { scoreboard: TeamScore[]; myTeam: string }) {
  const { t } = useI18n()
  const score = scoreboard.find((entry) => entry.teamName === myTeam)?.score ?? 0
  return (
    <ul className="scoreboard my-score">
      <li>
        {t.score} <span className="score">{score}</span>
      </li>
    </ul>
  )
}
