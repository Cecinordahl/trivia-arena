import type { BoardMessage } from './stomp'
import { useI18n } from './i18n'
import { Avatar, categoryIcon } from './ui'

type BoardProps = {
  board: BoardMessage
  myTeam: string | null
  onSelect: (category: string, points: number) => void
}

function Board({ board, myTeam, onSelect }: BoardProps) {
  const { t, categoryName, teamLabel } = useI18n()
  const canPick = myTeam !== null && myTeam === board.pickingTeam

  function isUsed(category: string, points: number): boolean {
    return board.usedCells.some((cell) => cell.category === category && cell.points === points)
  }

  return (
    <div>
      <p className="board-turn">
        {board.pickingTeam ? (
          <>
            <strong>{teamLabel(board.pickingTeam)}</strong>
            {t.turnToPick}
            {canPick ? t.chooseSquare : ''}
          </>
        ) : (
          t.waitingForPlayers
        )}
      </p>
      <div className="board-scroll">
        {/* Keeps the squares a sensible size when only a few categories are in play. */}
        <table className="board-table" style={{ maxWidth: board.categories.length * 160 }}>
          <thead>
            <tr>
              {board.categories.map((category) => (
                <th key={category}>
                  <span className="category-icon" aria-hidden>
                    {categoryIcon(category)}
                  </span>
                  {categoryName(category)}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {board.pointValues.map((points) => (
              <tr key={points}>
                {board.categories.map((category) => {
                  const used = isUsed(category, points)
                  return (
                    <td key={category}>
                      <button
                        className="board-cell"
                        onClick={() => onSelect(category, points)}
                        disabled={used || !canPick}
                      >
                        {used ? '' : points}
                      </button>
                    </td>
                  )
                })}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <h3>{t.scores}</h3>
      <ol className="scoreboard">
        {board.scoreboard.map((entry) => (
          <li key={entry.teamName}>
            <span className="score-name">
              <Avatar name={teamLabel(entry.teamName)} size="sm" />
              {teamLabel(entry.teamName)}
            </span>
            <span className="score">{entry.score}</span>
          </li>
        ))}
      </ol>
    </div>
  )
}

export default Board
