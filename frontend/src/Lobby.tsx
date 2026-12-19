import { useEffect, useRef, useState } from 'react'
import {
  connectToRoom,
  setExpectedPlayers,
  confirmPlayers,
  shuffleTeams,
  assignTeam,
  renameTeam,
  startGame,
  playAgain,
  selectQuestion,
  submitAnswer,
  type RoomState,
  type BoardMessage,
  type QuestionMessage,
  type ResultsMessage,
} from './stomp'
import type { Client } from '@stomp/stompjs'
import Board from './Board'
import Ending from './Ending'
import QuestionRound from './QuestionRound'
import Setup, { type SetupActions } from './Setup'
import { useI18n } from './i18n'
import { Avatar, LanguageSwitch, Title } from './ui'

type LobbyProps = {
  code: string
  nickname: string
  onLeave: () => void
}

type View = 'lobby' | 'board' | 'question' | 'results' | 'finished'

const RESULTS_DISPLAY_MS = 4000

function Lobby({ code, nickname, onLeave }: LobbyProps) {
  const { t, teamLabel } = useI18n()
  const [roomState, setRoomState] = useState<RoomState | null>(null)
  const [view, setView] = useState<View>('lobby')
  const [board, setBoard] = useState<BoardMessage | null>(null)
  const [question, setQuestion] = useState<QuestionMessage | null>(null)
  const [results, setResults] = useState<ResultsMessage | null>(null)
  const [wrongTeams, setWrongTeams] = useState<string[]>([])
  const clientRef = useRef<Client | null>(null)
  const pendingBoardRef = useRef<BoardMessage | null>(null)

  useEffect(() => {
    function showBoard(b: BoardMessage) {
      setView((prevView) => {
        if (prevView === 'results') {
          pendingBoardRef.current = b
          return prevView
        }
        setBoard(b)
        return b.gameOver ? 'finished' : 'board'
      })
    }

    function showQuestion(q: QuestionMessage) {
      setQuestion(q)
      setResults(null)
      setView('question')
    }

    const client = connectToRoom(code, nickname, {
      onState: (next) => setRoomState((prev) => (prev && prev.version > next.version ? prev : next)),
      onBoard: showBoard,
      onQuestion: (q) => {
        showQuestion(q)
        // The steal phase continues the same question, so keep who already got it wrong.
        if (!q.stealPhase) setWrongTeams([])
      },
      onSnapshot: (snapshot) => {
        setWrongTeams(snapshot.wrongTeams)
        if (snapshot.question) showQuestion(snapshot.question)
        else showBoard(snapshot.board)
      },
      onWrongAnswer: ({ teamName }) => setWrongTeams((prev) => [...prev, teamName]),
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

  const me = roomState?.players.find((player) => player.nickname.toLowerCase() === nickname.toLowerCase())
  const myTeam = me?.teamName ?? null

  function withClient(action: (client: Client) => void) {
    if (clientRef.current) action(clientRef.current)
  }

  const actions: SetupActions = {
    setExpectedPlayers: (count) => withClient((c) => setExpectedPlayers(c, code, count)),
    confirmPlayers: () => withClient((c) => confirmPlayers(c, code)),
    shuffleTeams: () => withClient((c) => shuffleTeams(c, code)),
    assignTeam: (playerId, teamNumber) => withClient((c) => assignTeam(c, code, playerId, teamNumber)),
    renameTeam: (teamNumber, name) => withClient((c) => renameTeam(c, code, teamNumber, name)),
    startGame: () => withClient((c) => startGame(c, code)),
  }

  function handleSelect(category: string, points: number) {
    if (clientRef.current) selectQuestion(clientRef.current, code, category, points)
  }

  function handleAnswer(optionIndex: number) {
    if (clientRef.current) submitAnswer(clientRef.current, code, optionIndex)
  }

  return (
    <main className="app-shell">
      <LanguageSwitch />
      <Title>{roomState?.gameName ?? 'Trivia Arena'}</Title>
      {myTeam && view !== 'lobby' && (
        <p className="playing-as">
          <Avatar name={teamLabel(myTeam)} size="sm" /> {t.playingAs} <strong>{teamLabel(myTeam)}</strong>
        </p>
      )}

      {view === 'lobby' &&
        (roomState && (roomState.stage === 'WAITING' || roomState.stage === 'TEAMS') ? (
          <Setup state={roomState} me={me} actions={actions} />
        ) : (
          <div className="card">
            <p>{t.connecting}</p>
          </div>
        ))}

      {view === 'board' && board && (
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
            answeredWrong={myTeam !== null && wrongTeams.includes(myTeam)}
            onAnswer={handleAnswer}
          />
        </div>
      )}

      {view === 'finished' && board && (
        <Ending
          scoreboard={board.scoreboard}
          isHost={me?.isHost ?? false}
          onPlayAgain={() => withClient((c) => playAgain(c, code))}
        />
      )}

      <button className="danger" onClick={onLeave}>
        {t.leave}
      </button>
    </main>
  )
}

export default Lobby
