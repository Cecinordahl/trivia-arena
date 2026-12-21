import type { BoardType } from './api'

type BoardInfo = {
  icon: string
  /** The colors in index.css. */
  theme: 'classic' | 'christmas' | 'year'
}

/** In the order they are offered. Names are in i18n.ts. */
export const BOARDS: Record<BoardType, BoardInfo> = {
  CLASSIC: { icon: '🎯', theme: 'classic' },
  YEAR_2026: { icon: '🎆', theme: 'year' },
  CHRISTMAS: { icon: '🎄', theme: 'christmas' },
}

export const BOARD_TYPES = Object.keys(BOARDS) as BoardType[]

/** "World 2026" is "World": the year keeps the categories of different years apart, but the board already shows it. */
export function withoutYear(category: string): string {
  return category.replace(/ 20\d\d$/, '')
}
