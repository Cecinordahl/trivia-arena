import { Client } from '@stomp/stompjs'

import type { GameMode, LobbyStage, TeamAssignment } from './api'
import { playerKey } from './savedGames'

export type PlayerView = {
  id: string
  nickname: string
  isHost: boolean
  playing: boolean
  connected: boolean
  teamNumber: number | null
  teamName: string | null
}

export type TeamView = {
  number: number
  name: string
  captainId: string | null
}

export type RoomState = {
  version: number
  roomCode: string
  gameName: string
  mode: GameMode
  hostPlays: boolean
  expectedPlayers: number
  teamCount: number
  assignment: TeamAssignment | null
  stage: LobbyStage
  readyToStart: boolean
  /** A TV is showing the game right now. */
  hasScreen: boolean
  players: PlayerView[]
  teams: TeamView[]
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
  /** A new one every time the host plays again. */
  gameId: string
  categories: string[]
  pointValues: number[]
  usedCells: BoardCell[]
  pickingTeam: string | null
  scoreboard: TeamScore[]
  gameOver: boolean
  paused: boolean
  /** The board is empty, and the bonus question is about to open. */
  bonusNext: boolean
}

export type QuestionText = {
  text: string
  options: string[]
}

export type QuestionMessage = {
  category: string
  points: number
  en: QuestionText
  no: QuestionText
  durationSeconds: number
  stealPhase: boolean
  /** Null for the bonus question, which everyone answers at once. */
  primaryTeam: string | null
  paused: boolean
  bonus: boolean
  /** Only for the primary team, so never true in the steal phase. */
  doublePoints: boolean
}

export type ResultsMessage = {
  category: string
  points: number
  correctOptionIndex: number
  /** A line about the answer. */
  fact: { en: string; no: string }
  winningTeam: string | null
  /** The host ended the question. */
  skipped: boolean
  scoreboard: TeamScore[]
  gameOver: boolean
  bonus: boolean
  /** The option each team chose. Only for the bonus question. */
  answers: Record<string, number>
}

export type WrongAnswerMessage = {
  teamName: string
}

/** The game as it is right now. The question is null between questions. */
export type GameSnapshot = {
  board: BoardMessage
  question: QuestionMessage | null
  wrongTeams: string[]
  /** Who has answered the bonus question. */
  answeredTeams: string[]
}

type RoomCallbacks = {
  onState: (state: RoomState) => void
  onBoard: (board: BoardMessage) => void
  onQuestion: (question: QuestionMessage) => void
  onWrongAnswer: (wrong: WrongAnswerMessage) => void
  onAnswered: (teamNames: string[]) => void
  onResults: (results: ResultsMessage) => void
  onPlayerRemoved: (nickname: string) => void
  /** Sent on every (re)connect once the game has started, to catch up on anything missed. */
  onSnapshot: (snapshot: GameSnapshot) => void
}

function brokerUrl(): string {
  const protocol = window.location.protocol === 'https:' ? 'wss' : 'ws'
  return `${protocol}://${window.location.host}/ws`
}

/** Joins as a player, or only watches when the nickname is null. */
export function connectToRoom(code: string, nickname: string | null, callbacks: RoomCallbacks): Client {
  const client = new Client({
    brokerURL: brokerUrl(),
    reconnectDelay: 2000,
    onConnect: () => {
      client.subscribe(`/topic/rooms/${code}/state`, (message) => {
        callbacks.onState(JSON.parse(message.body) as RoomState)
      })
      client.subscribe(`/topic/rooms/${code}/board`, (message) => {
        callbacks.onBoard(JSON.parse(message.body) as BoardMessage)
      })
      client.subscribe(`/topic/rooms/${code}/question`, (message) => {
        callbacks.onQuestion(JSON.parse(message.body) as QuestionMessage)
      })
      client.subscribe(`/topic/rooms/${code}/wrong`, (message) => {
        callbacks.onWrongAnswer(JSON.parse(message.body) as WrongAnswerMessage)
      })
      client.subscribe(`/topic/rooms/${code}/answered`, (message) => {
        callbacks.onAnswered((JSON.parse(message.body) as { teamNames: string[] }).teamNames)
      })
      client.subscribe(`/topic/rooms/${code}/results`, (message) => {
        callbacks.onResults(JSON.parse(message.body) as ResultsMessage)
      })
      client.subscribe(`/topic/rooms/${code}/removed`, (message) => {
        callbacks.onPlayerRemoved((JSON.parse(message.body) as { nickname: string }).nickname)
      })
      if (nickname === null) send(client, code, 'watch')
      else send(client, code, 'join', { nickname, playerKey: playerKey() })
      client.subscribe(`/app/rooms/${code}/game`, (message) => {
        callbacks.onSnapshot(JSON.parse(message.body) as GameSnapshot)
      })
    },
  })
  client.activate()
  return client
}

function send(client: Client, code: string, path: string, body: object = {}): void {
  client.publish({ destination: `/app/rooms/${code}/${path}`, body: JSON.stringify(body) })
}

export function setExpectedPlayers(client: Client, code: string, count: number): void {
  send(client, code, 'expected-players', { count })
}

export function confirmPlayers(client: Client, code: string): void {
  send(client, code, 'confirm-players')
}

export function shuffleTeams(client: Client, code: string): void {
  send(client, code, 'shuffle')
}

export function assignTeam(client: Client, code: string, playerId: string, teamNumber: number | null): void {
  send(client, code, 'assign', { playerId, teamNumber })
}

export function renameTeam(client: Client, code: string, teamNumber: number, name: string): void {
  send(client, code, 'rename-team', { teamNumber, name })
}

export function startGame(client: Client, code: string): void {
  send(client, code, 'game/start')
}

export function playAgain(client: Client, code: string): void {
  send(client, code, 'game/again')
}

export function setPaused(client: Client, code: string, paused: boolean): void {
  send(client, code, 'game/pause', { paused })
}

export function skipQuestion(client: Client, code: string): void {
  send(client, code, 'game/skip-question')
}

export function skipTurn(client: Client, code: string, team: string): void {
  send(client, code, 'game/skip-turn', { team })
}

export function removePlayer(client: Client, code: string, playerId: string): void {
  send(client, code, 'remove-player', { playerId })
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
