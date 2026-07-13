import { useState } from 'react'
import { createRoom, roomExists } from './api'
import Lobby from './Lobby'

function App() {
  const [nickname, setNickname] = useState('')
  const [joinCode, setJoinCode] = useState('')
  const [roomCode, setRoomCode] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  async function handleCreate() {
    setError(null)
    try {
      const room = await createRoom()
      setRoomCode(room.code)
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err))
    }
  }

  async function handleJoin() {
    setError(null)
    const code = joinCode.trim().toUpperCase()
    if (!code) return
    try {
      const exists = await roomExists(code)
      if (!exists) {
        setError(`Room ${code} not found`)
        return
      }
      setRoomCode(code)
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err))
    }
  }

  if (roomCode) {
    return <Lobby code={roomCode} nickname={nickname || 'Player'} onLeave={() => setRoomCode(null)} />
  }

  return (
    <main className="app-shell">
      <h1 className="title">Trivia Arena</h1>
      <div className="card">
        <div className="field">
          <label htmlFor="nickname">Nickname</label>
          <input
            id="nickname"
            value={nickname}
            onChange={(e) => setNickname(e.target.value)}
            placeholder="Your name"
          />
        </div>
        <div className="row" style={{ marginBottom: '1rem' }}>
          <button onClick={handleCreate} disabled={!nickname.trim()}>
            Create room
          </button>
        </div>
        <div className="row">
          <input
            value={joinCode}
            onChange={(e) => setJoinCode(e.target.value)}
            placeholder="Room code"
            maxLength={4}
            style={{ maxWidth: '10rem' }}
          />
          <button className="secondary" onClick={handleJoin} disabled={!nickname.trim() || !joinCode.trim()}>
            Join room
          </button>
        </div>
        {error && <p className="error-text" style={{ marginTop: '1rem' }}>{error}</p>}
      </div>
    </main>
  )
}

export default App
