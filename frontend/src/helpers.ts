import type { BoardMessage, ResultsMessage } from './stomp'

export const MAX_NAME = 20

export function isUsed(board: BoardMessage, category: string, points: number): boolean {
  return board.usedCells.some((cell) => cell.category === category && cell.points === points)
}

/** Labels the answers the same way on the TV and the phones, which may use different languages. */
export function optionLetter(index: number): string {
  return String.fromCharCode(65 + index)
}

/** The teams that got the points. More than one can get them for the bonus question. */
export function winnersOf(results: ResultsMessage): string[] {
  if (!results.bonus) return results.winningTeam ? [results.winningTeam] : []
  return teamsThatChose(results, results.correctOptionIndex)
}

/** The teams that chose this option for the bonus question. */
export function teamsThatChose(results: ResultsMessage, optionIndex: number): string[] {
  return Object.keys(results.answers).filter((team) => results.answers[team] === optionIndex)
}
