import { useEffect, useState } from 'react'

type HealthResponse = {
  status: string
  service: string
  timestamp: string
}

function App() {
  const [health, setHealth] = useState<HealthResponse | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    fetch('/api/health')
      .then((res) => {
        if (!res.ok) throw new Error(`Request failed: ${res.status}`)
        return res.json() as Promise<HealthResponse>
      })
      .then(setHealth)
      .catch((err) => setError(err.message))
  }, [])

  return (
    <main style={{ fontFamily: 'sans-serif', padding: '2rem' }}>
      <h1>trivia-arena</h1>
      {error && <p style={{ color: 'crimson' }}>Backend unreachable: {error}</p>}
      {!error && !health && <p>Checking backend...</p>}
      {health && (
        <p>
          Backend says: <strong>{health.status}</strong> ({health.service}, {health.timestamp})
        </p>
      )}
    </main>
  )
}

export default App
