import { Client } from '@stomp/stompjs'

export type PlayerView = {
  id: string
  nickname: string
  isHost: boolean
  teamName: string | null
}

export type PlayerListResponse = {
  roomCode: string
  players: PlayerView[]
}

export type TeamScore = {
  teamName: string
  score: number
}

export type BoardCell = {
  category: string
  points: number
}

export type BoardMessage = {
  categories: string[]
  pointValues: number[]
  usedCells: BoardCell[]
  pickingTeam: string | null
  scoreboard: TeamScore[]
  gameOver: boolean
}

export type QuestionMessage = {
  category: string
  points: number
  text: string
  options: string[]
  durationSeconds: number
  stealPhase: boolean
  primaryTeam: string
}

export type ResultsMessage = {
  category: string
  points: number
  correctOptionIndex: number
  winningTeam: string | null
  scoreboard: TeamScore[]
  gameOver: boolean
}

type RoomCallbacks = {
  onPlayers: (players: PlayerListResponse) => void
  onBoard: (board: BoardMessage) => void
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
      client.subscribe(`/topic/rooms/${code}/board`, (message) => {
        callbacks.onBoard(JSON.parse(message.body) as BoardMessage)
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

export function joinTeam(client: Client, code: string, teamName: string): void {
  client.publish({
    destination: `/app/rooms/${code}/team`,
    body: JSON.stringify({ teamName }),
  })
}

export function startGame(client: Client, code: string, answerDurationSeconds: number): void {
  client.publish({
    destination: `/app/rooms/${code}/game/start`,
    body: JSON.stringify({ answerDurationSeconds }),
  })
}

export function selectQuestion(client: Client, code: string, category: string, points: number): void {
  client.publish({
    destination: `/app/rooms/${code}/game/select`,
    body: JSON.stringify({ category, points }),
  })
}

export function submitAnswer(client: Client, code: string, optionIndex: number): void {
  client.publish({
    destination: `/app/rooms/${code}/game/answer`,
    body: JSON.stringify({ optionIndex }),
  })
}
