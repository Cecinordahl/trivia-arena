import type { BoardMessage } from './stomp'

type BoardProps = {
  board: BoardMessage
  myTeam: string | null
  onSelect: (category: string, points: number) => void
}

function Board({ board, myTeam, onSelect }: BoardProps) {
  const canPick = myTeam !== null && myTeam === board.pickingTeam

  function isUsed(category: string, points: number): boolean {
    return board.usedCells.some((cell) => cell.category === category && cell.points === points)
  }

  return (
    <div>
      <p className="board-turn">
        {board.pickingTeam ? (
          <>
            <strong>{board.pickingTeam}</strong>'s turn to pick{canPick ? ' — choose a square!' : ''}
          </>
        ) : (
          'Waiting for teams to form...'
        )}
      </p>
      <table className="board-table">
        <thead>
          <tr>
            {board.categories.map((category) => (
              <th key={category}>{category}</th>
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
                    <button className="board-cell" onClick={() => onSelect(category, points)} disabled={used || !canPick}>
                      {used ? '—' : points}
                    </button>
                  </td>
                )
              })}
            </tr>
          ))}
        </tbody>
      </table>
      <h3>Scores</h3>
      <ol className="scoreboard">
        {board.scoreboard.map((entry) => (
          <li key={entry.teamName}>
            <span>{entry.teamName}</span>
            <span className="score">{entry.score}</span>
          </li>
        ))}
      </ol>
    </div>
  )
}

export default Board
