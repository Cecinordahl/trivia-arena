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
    <main style={{ fontFamily: 'sans-serif', padding: '2rem' }}>
      <h1>trivia-arena</h1>
      <div style={{ marginBottom: '1rem' }}>
        <label>
          Nickname:{' '}
          <input value={nickname} onChange={(e) => setNickname(e.target.value)} placeholder="Your name" />
        </label>
      </div>
      <div style={{ marginBottom: '1rem' }}>
        <button onClick={handleCreate} disabled={!nickname.trim()}>
          Create room
        </button>
      </div>
      <div>
        <input
          value={joinCode}
          onChange={(e) => setJoinCode(e.target.value)}
          placeholder="Room code"
          maxLength={4}
        />
        <button onClick={handleJoin} disabled={!nickname.trim() || !joinCode.trim()}>
          Join room
        </button>
      </div>
      {error && <p style={{ color: 'crimson' }}>{error}</p>}
    </main>
  )
}

export default App
