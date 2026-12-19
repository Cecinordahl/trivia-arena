import type { BoardMessage } from './stomp'

export function isUsed(board: BoardMessage, category: string, points: number): boolean {
  return board.usedCells.some((cell) => cell.category === category && cell.points === points)
}

/** Labels the answers the same way on the TV and the phones, which may use different languages. */
export function optionLetter(index: number): string {
  return String.fromCharCode(65 + index)
}
