import type { BoardType, GameMode } from './api'
import type { TeamScore } from './stomp'
import { read, write } from './storage'

/** The result of a finished game, as this browser's player saw it. */
export type PlayedGame = {
  gameId: string
  nickname: string
  /** ISO timestamp */
  playedAt: string
  gameName: string
  board: BoardType
  /** Null when everyone played for themselves. */
  teamName: string | null
  score: number
  place: number
  /** How many players or teams there were. One means it was played alone. */
  competitors: number
  winners: string[]
}

const HISTORY_STORAGE = 'trivia-arena-history'

const local = () => localStorage

/** Most recent first. */
export function playedGames(): PlayedGame[] {
  return read<PlayedGame[]>(local, HISTORY_STORAGE) ?? []
}

export function isSolo(game: PlayedGame): boolean {
  return game.competitors === 1
}

/** The points from every game played against others. Playing alone would make it too easy to collect points. */
export function totalScore(games: PlayedGame[]): number {
  return games.filter((game) => !isSolo(game)).reduce((sum, game) => sum + game.score, 0)
}

export function isWin(game: PlayedGame): boolean {
  return !isSolo(game) && game.place === 1 && game.score > 0
}

type Result = Pick<PlayedGame, 'gameId' | 'nickname' | 'gameName' | 'board'> & {
  mode: GameMode
  myTeam: string
  scoreboard: TeamScore[]
}

/** Saves the result of a finished game. Does nothing if it is already saved, as after a refresh. */
export function saveResult({ mode, myTeam, scoreboard, ...game }: Result): void {
  const games = playedGames()
  const mine = scoreboard.find((entry) => entry.teamName === myTeam)
  if (!mine || games.some((saved) => saved.gameId === game.gameId && saved.nickname === game.nickname)) return
  const best = Math.max(...scoreboard.map((entry) => entry.score))
  const played: PlayedGame = {
    ...game,
    playedAt: new Date().toISOString(),
    teamName: mode === 'TEAMS' ? myTeam : null,
    score: mine.score,
    place: 1 + scoreboard.filter((entry) => entry.score > mine.score).length,
    competitors: scoreboard.length,
    winners: best > 0 ? scoreboard.filter((entry) => entry.score === best).map((entry) => entry.teamName) : [],
  }
  write(local, HISTORY_STORAGE, [played, ...games])
}
