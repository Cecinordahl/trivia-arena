export type GameMode = 'SINGLE' | 'TEAMS'
export type TeamAssignment = 'RANDOM' | 'MANUAL'

export type CreateRoomRequest = {
  gameName: string
  mode: GameMode
  hostPlays: boolean
  expectedPlayers?: number
  teamCount?: number
  assignment?: TeamAssignment
  answerSeconds: number
  categories: string[]
}

async function errorMessage(res: Response): Promise<string> {
  try {
    const body = (await res.json()) as { error?: string }
    if (body.error) return body.error
  } catch {
    // not JSON
  }
  return `Request failed: ${res.status}`
}

/** The categories a host can choose from. */
export async function fetchCategories(): Promise<string[]> {
  const res = await fetch('/api/categories')
  if (!res.ok) throw new Error(await errorMessage(res))
  return res.json() as Promise<string[]>
}

export async function createRoom(request: CreateRoomRequest): Promise<{ code: string }> {
  const res = await fetch('/api/rooms', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(request),
  })
  if (!res.ok) throw new Error(await errorMessage(res))
  return res.json() as Promise<{ code: string }>
}

/** Checks the code and name before connecting. Throws with a readable reason if joining isn't possible. */
export async function checkJoin(code: string, nickname: string): Promise<{ gameName: string }> {
  const res = await fetch(`/api/rooms/${encodeURIComponent(code)}?nickname=${encodeURIComponent(nickname)}`)
  if (!res.ok) throw new Error(await errorMessage(res))
  return res.json() as Promise<{ gameName: string }>
}
