import { Client } from '@stomp/stompjs'

export type PlayerView = {
  id: string
  nickname: string
  isHost: boolean
}

export type PlayerListResponse = {
  roomCode: string
  players: PlayerView[]
}

function brokerUrl(): string {
  const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws'
  return `${protocol}://${window.location.host}/ws`
}

export function connectToRoom(
  code: string,
  nickname: string,
  onPlayers: (players: PlayerListResponse) => void,
): Client {
  const client = new Client({
    brokerURL: brokerUrl(),
    reconnectDelay: 2000,
    onConnect: () => {
      client.subscribe(`/topic/rooms/${code}/players`, (message) => {
        onPlayers(JSON.parse(message.body) as PlayerListResponse)
      })
      client.publish({
        destination: `/app/rooms/${code}/join`,
        body: JSON.stringify({ nickname }),
      })
    },
  })
  client.activate()
  return client
}
