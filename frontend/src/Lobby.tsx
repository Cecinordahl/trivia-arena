import { useEffect, useRef, useState } from 'react'
import {
  connectToRoom,
  joinTeam,
  startGame,
  selectQuestion,
  submitAnswer,
  type PlayerView,
  type BoardMessage,
  type QuestionMessage,
  type ResultsMessage,
} from './stomp'
import type { Client } from '@stomp/stompjs'
import Board from './Board'
import QuestionRound from './QuestionRound'

type LobbyProps = {
  code: string
  nickname: string
  onLeave: () => void
}

type View = 'lobby' | 'board' | 'question' | 'results' | 'finished'

const RESULTS_DISPLAY_MS = 4000
const MIN_ANSWER_SECONDS = 10
const MAX_ANSWER_SECONDS = 300
const DEFAULT_ANSWER_SECONDS = 30

function formatDuration(totalSeconds: number): string {
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${minutes}:${seconds.toString().padStart(2, '0')}`
}

function Lobby({ code, nickname, onLeave }: LobbyProps) {
  const [players, setPlayers] = useState<PlayerView[]>([])
  const [view, setView] = useState<View>('lobby')
  const [board, setBoard] = useState<BoardMessage | null>(null)
  const [question, setQuestion] = useState<QuestionMessage | null>(null)
  const [results, setResults] = useState<ResultsMessage | null>(null)
  const [teamInput, setTeamInput] = useState('')
  const [answerSeconds, setAnswerSeconds] = useState(DEFAULT_ANSWER_SECONDS)
  const clientRef = useRef<Client | null>(null)
  const pendingBoardRef = useRef<BoardMessage | null>(null)

  useEffect(() => {
    const client = connectToRoom(code, nickname, {
      onPlayers: (list) => setPlayers(list.players),
      onBoard: (b) => {
        setView((prevView) => {
          if (prevView === 'results') {
            pendingBoardRef.current = b
            return prevView
          }
          setBoard(b)
          return b.gameOver ? 'finished' : 'board'
        })
      },
      onQuestion: (q) => {
        setQuestion(q)
        setResults(null)
        setView('question')
      },
      onResults: (r) => {
        setResults(r)
        setView('results')
        window.setTimeout(() => {
          if (pendingBoardRef.current) {
            const nextBoard = pendingBoardRef.current
            pendingBoardRef.current = null
            setBoard(nextBoard)
            setView(nextBoard.gameOver ? 'finished' : 'board')
          }
        }, RESULTS_DISPLAY_MS)
      },
    })
    clientRef.current = client
    return () => {
      clientRef.current = null
      void client.deactivate()
    }
  }, [code, nickname])

  const me = players.find((player) => player.nickname === nickname)
  const isHost = me?.isHost ?? false
  const myTeam = me?.teamName ?? null
  const teams = Array.from(new Set(players.map((p) => p.teamName).filter((t): t is string => t !== null)))

  function handleJoinTeam() {
    const name = teamInput.trim()
    if (clientRef.current && name) {
      joinTeam(clientRef.current, code, name)
      setTeamInput('')
    }
  }

  function handleStart() {
    if (clientRef.current) startGame(clientRef.current, code, answerSeconds)
  }

  function handleSelect(category: string, points: number) {
    if (clientRef.current) selectQuestion(clientRef.current, code, category, points)
  }

  function handleAnswer(optionIndex: number) {
    if (clientRef.current) submitAnswer(clientRef.current, code, optionIndex)
  }

  return (
    <main className="app-shell">
      <h1 className="title">
        Room <span className="room-code">{code}</span>
      </h1>

      {view === 'lobby' && (
        <div className="card">
          <ul className="player-list">
            {players.map((player) => (
              <li key={player.id}>
                <span>{player.nickname}</span>
                {player.isHost && <span className="chip host">Host</span>}
                <span className="chip team">{player.teamName ?? 'No team yet'}</span>
              </li>
            ))}
            {players.length === 0 && <li>Connecting...</li>}
          </ul>

          <div className="field">
            <label htmlFor="team-input">Team</label>
            <div className="row">
              <input
                id="team-input"
                value={teamInput}
                onChange={(e) => setTeamInput(e.target.value)}
                placeholder={teams.length ? `Join a team, e.g. ${teams[0]}` : 'Create a team name'}
                list="existing-teams"
              />
              <datalist id="existing-teams">
                {teams.map((team) => (
                  <option key={team} value={team} />
                ))}
              </datalist>
              <button className="secondary" onClick={handleJoinTeam} disabled={!teamInput.trim()}>
                {myTeam ? 'Switch team' : 'Join team'}
              </button>
            </div>
            {myTeam && <p>Your team: {myTeam}</p>}
          </div>

          {isHost && (
            <div className="field">
              <label>
                Answer time: <span className="slider-value">{formatDuration(answerSeconds)}</span>
              </label>
              <input
                type="range"
                min={MIN_ANSWER_SECONDS}
                max={MAX_ANSWER_SECONDS}
                step={5}
                value={answerSeconds}
                onChange={(e) => setAnswerSeconds(Number(e.target.value))}
              />
            </div>
          )}
          {isHost && <button onClick={handleStart}>Start game</button>}
        </div>
      )}

      {(view === 'board' || view === 'finished') && board && (
        <div className="card">
          <Board board={board} myTeam={myTeam} onSelect={handleSelect} />
        </div>
      )}

      {(view === 'question' || view === 'results') && question && (
        <div className="card">
          <QuestionRound
            question={question}
            results={view === 'results' ? results : null}
            myTeam={myTeam}
            onAnswer={handleAnswer}
          />
        </div>
      )}

      {view === 'finished' && <h2 className="game-over">Game over!</h2>}

      <button className="secondary" onClick={onLeave}>
        Leave
      </button>
    </main>
  )
}

export default Lobby
