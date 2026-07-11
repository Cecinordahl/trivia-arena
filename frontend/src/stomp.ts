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

export type QuestionMessage = {
  questionIndex: number
  totalQuestions: number
  text: string
  options: string[]
  durationSeconds: number
}

export type ScoreEntry = {
  playerId: string
  nickname: string
  score: number
  answeredCorrectly: boolean
}

export type ResultsMessage = {
  questionIndex: number
  correctOptionIndex: number
  scoreboard: ScoreEntry[]
  gameOver: boolean
}

type RoomCallbacks = {
  onPlayers: (players: PlayerListResponse) => void
  onQuestion: (question: QuestionMessage) => void
  onResults: (results: ResultsMessage) => void
}

function brokerUrl(): string {
  const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws'
  return `${protocol}://${window.location.host}/ws`
}

export function connectToRoom(code: string, nickname: string, callbacks: RoomCallbacks): Client {
  const client = new Client({
    brokerURL: brokerUrl(),
    reconnectDelay: 2000,
    onConnect: () => {
      client.subscribe(`/topic/rooms/${code}/players`, (message) => {
        callbacks.onPlayers(JSON.parse(message.body) as PlayerListResponse)
      })
      client.subscribe(`/topic/rooms/${code}/question`, (message) => {
        callbacks.onQuestion(JSON.parse(message.body) as QuestionMessage)
      })
      client.subscribe(`/topic/rooms/${code}/results`, (message) => {
        callbacks.onResults(JSON.parse(message.body) as ResultsMessage)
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

export function startOrAdvanceGame(client: Client, code: string): void {
  client.publish({ destination: `/app/rooms/${code}/game/start`, body: '{}' })
}

export function submitAnswer(client: Client, code: string, optionIndex: number): void {
  client.publish({
    destination: `/app/rooms/${code}/game/answer`,
    body: JSON.stringify({ optionIndex }),
  })
}
