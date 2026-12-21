import { playerKey } from './savedGames'

export type GameMode = 'SINGLE' | 'TEAMS'
export type BoardType = 'CLASSIC' | 'CHRISTMAS' | 'YEAR_2026'
export type TeamAssignment = 'RANDOM' | 'MANUAL'
export type LobbyStage = 'WAITING' | 'TEAMS' | 'STARTED' | 'FINISHED'

export type JoinInfo = {
  gameName: string
  board: BoardType
  stage: LobbyStage
  isHost: boolean
}

export type CreateRoomRequest = {
  gameName: string
  mode: GameMode
  hostPlays: boolean
  expectedPlayers?: number
  teamCount?: number
  assignment?: TeamAssignment
  answerSeconds: number
  board: BoardType
  categories: string[]
}

/** Why a request failed. The code is set when the server gives a reason the player can act on. */
export class ApiError extends Error {
  readonly code: string | undefined

  constructor(message: string, code?: string) {
    super(message)
    this.code = code
  }
}

async function toError(res: Response): Promise<ApiError> {
  try {
    const body = (await res.json()) as { error?: string; code?: string }
    if (body.error) return new ApiError(body.error, body.code)
  } catch {
    // not JSON
  }
  return new ApiError(`Request failed: ${res.status}`)
}

/** The categories a host can choose from, for each board. */
export async function fetchCategories(): Promise<Record<BoardType, string[]>> {
  const res = await fetch('/api/categories')
  if (!res.ok) throw await toError(res)
  return res.json() as Promise<Record<BoardType, string[]>>
}

export async function createRoom(request: CreateRoomRequest): Promise<{ code: string }> {
  const res = await fetch('/api/rooms', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(request),
  })
  if (!res.ok) throw await toError(res)
  return res.json() as Promise<{ code: string }>
}

/** Checks the code and name before connecting. Throws an ApiError with a code if joining isn't possible. */
export async function checkJoin(code: string, nickname: string): Promise<JoinInfo> {
  const res = await fetch(`/api/rooms/${encodeURIComponent(code)}?nickname=${encodeURIComponent(nickname)}`, {
    headers: { 'X-Player-Key': playerKey() },
  })
  if (!res.ok) throw await toError(res)
  return res.json() as Promise<JoinInfo>
}

/** Checks the code before showing a game on a shared screen. */
export async function fetchScreen(code: string): Promise<{ board: BoardType }> {
  const res = await fetch(`/api/rooms/${encodeURIComponent(code)}/screen`)
  if (!res.ok) throw await toError(res)
  return res.json() as Promise<{ board: BoardType }>
}
