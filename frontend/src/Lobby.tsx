import { useEffect, useState } from 'react'
import { connectToRoom, type PlayerView } from './stomp'

type LobbyProps = {
  code: string
  nickname: string
  onLeave: () => void
}

function Lobby({ code, nickname, onLeave }: LobbyProps) {
  const [players, setPlayers] = useState<PlayerView[]>([])

  useEffect(() => {
    const client = connectToRoom(code, nickname, (list) => setPlayers(list.players))
    return () => {
      void client.deactivate()
    }
  }, [code, nickname])

  return (
    <main style={{ fontFamily: 'sans-serif', padding: '2rem' }}>
      <h1>Room {code}</h1>
      <p>Players:</p>
      <ul>
        {players.map((player) => (
          <li key={player.id}>
            {player.nickname}
            {player.isHost ? ' (host)' : ''}
          </li>
        ))}
        {players.length === 0 && <li>Connecting...</li>}
      </ul>
      <button onClick={onLeave}>Leave</button>
    </main>
  )
}

export default Lobby
