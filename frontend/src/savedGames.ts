import type { BoardType } from './api'

/** A game this browser has created or joined. */
export type SavedGame = {
  code: string
  nickname: string
  board: BoardType
}

const KEY_STORAGE = 'trivia-arena-player-key'
const GAMES_STORAGE = 'trivia-arena-games'
const CURRENT_STORAGE = 'trivia-arena-current-game'
const MAX_SAVED_GAMES = 20

/** Storage can be blocked by the browser. The game still works then, it just isn't remembered. */
function read<T>(storage: () => Storage, key: string): T | null {
  try {
    return JSON.parse(storage().getItem(key) ?? 'null') as T | null
  } catch {
    return null
  }
}

function write(storage: () => Storage, key: string, value: unknown): void {
  try {
    if (value === null) storage().removeItem(key)
    else storage().setItem(key, JSON.stringify(value))
  } catch {
    // storage is blocked
  }
}

const local = () => localStorage
const tab = () => sessionStorage

function createKey(): string {
  // crypto.randomUUID only exists on https and localhost, so phones testing over the local network lack it.
  return Array.from(crypto.getRandomValues(new Uint8Array(16)), (byte) => byte.toString(16).padStart(2, '0')).join('')
}

let key: string | null = null

/** A secret that shows the server it is the same browser coming back. */
export function playerKey(): string {
  key ??= read<string>(local, KEY_STORAGE)
  if (!key) {
    key = createKey()
    write(local, KEY_STORAGE, key)
  }
  return key
}

function isSame(a: SavedGame, b: SavedGame): boolean {
  return a.code === b.code && a.nickname.toLowerCase() === b.nickname.toLowerCase()
}

/** Most recent first. */
export function savedGames(): SavedGame[] {
  return read<SavedGame[]>(local, GAMES_STORAGE) ?? []
}

export function forgetGame(game: SavedGame): void {
  write(local, GAMES_STORAGE, savedGames().filter((saved) => !isSame(saved, game)))
}

/** The game open in this tab, so that a refresh goes straight back to it. */
export function currentGame(): SavedGame | null {
  return read<SavedGame>(tab, CURRENT_STORAGE)
}

export function enterGame(game: SavedGame): void {
  write(tab, CURRENT_STORAGE, game)
  write(local, GAMES_STORAGE, [game, ...savedGames().filter((saved) => !isSame(saved, game))].slice(0, MAX_SAVED_GAMES))
}

export function leaveGame(): void {
  write(tab, CURRENT_STORAGE, null)
}
