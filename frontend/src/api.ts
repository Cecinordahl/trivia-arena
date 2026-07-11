export type HealthResponse = {
  status: string
  service: string
  timestamp: string
}

async function json<T>(res: Response): Promise<T> {
  if (!res.ok) throw new Error(`Request failed: ${res.status}`)
  return res.json() as Promise<T>
}

export function getHealth(): Promise<HealthResponse> {
  return fetch('/api/health').then(json<HealthResponse>)
}

export function createRoom(): Promise<{ code: string }> {
  return fetch('/api/rooms', { method: 'POST' }).then(json<{ code: string }>)
}

export async function roomExists(code: string): Promise<boolean> {
  const res = await fetch(`/api/rooms/${encodeURIComponent(code)}`)
  return res.ok
}
