import { useEffect, useRef, useState } from 'react'
import {
  connectToRoom,
  startOrAdvanceGame,
  submitAnswer,
  type PlayerView,
  type QuestionMessage,
  type ResultsMessage,
} from './stomp'
import type { Client } from '@stomp/stompjs'

type LobbyProps = {
  code: string
  nickname: string
  onLeave: () => void
}

type Phase = 'lobby' | 'question' | 'results' | 'finished'

function Lobby({ code, nickname, onLeave }: LobbyProps) {
  const [players, setPlayers] = useState<PlayerView[]>([])
  const [phase, setPhase] = useState<Phase>('lobby')
  const [question, setQuestion] = useState<QuestionMessage | null>(null)
  const [results, setResults] = useState<ResultsMessage | null>(null)
  const [selectedOption, setSelectedOption] = useState<number | null>(null)
  const clientRef = useRef<Client | null>(null)

  useEffect(() => {
    const client = connectToRoom(code, nickname, {
      onPlayers: (list) => setPlayers(list.players),
      onQuestion: (q) => {
        setQuestion(q)
        setResults(null)
        setSelectedOption(null)
        setPhase('question')
      },
      onResults: (r) => {
        setResults(r)
        setPhase(r.gameOver ? 'finished' : 'results')
      },
    })
    clientRef.current = client
    return () => {
      clientRef.current = null
      void client.deactivate()
    }
  }, [code, nickname])

  const isHost = players.find((player) => player.nickname === nickname)?.isHost ?? false

  function handleStartOrAdvance() {
    if (clientRef.current) startOrAdvanceGame(clientRef.current, code)
  }

  function handleAnswer(optionIndex: number) {
    if (clientRef.current && selectedOption === null) {
      setSelectedOption(optionIndex)
      submitAnswer(clientRef.current, code, optionIndex)
    }
  }

  return (
    <main style={{ fontFamily: 'sans-serif', padding: '2rem' }}>
      <h1>Room {code}</h1>

      {phase === 'lobby' && (
        <>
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
          {isHost && <button onClick={handleStartOrAdvance}>Start game</button>}
        </>
      )}

      {phase === 'question' && question && (
        <>
          <p>
            Question {question.questionIndex + 1} of {question.totalQuestions}
          </p>
          <h2>{question.text}</h2>
          <ul style={{ listStyle: 'none', padding: 0 }}>
            {question.options.map((option, index) => (
              <li key={option}>
                <button
                  onClick={() => handleAnswer(index)}
                  disabled={selectedOption !== null}
                  style={{ fontWeight: selectedOption === index ? 'bold' : 'normal' }}
                >
                  {option}
                </button>
              </li>
            ))}
          </ul>
        </>
      )}

      {(phase === 'results' || phase === 'finished') && results && (
        <>
          <h2>{phase === 'finished' ? 'Game over' : 'Results'}</h2>
          {phase === 'results' && (
            <p>Correct answer: {question?.options[results.correctOptionIndex]}</p>
          )}
          <ol>
            {results.scoreboard.map((entry) => (
              <li key={entry.playerId}>
                {entry.nickname}: {entry.score}
              </li>
            ))}
          </ol>
          {isHost && phase === 'results' && (
            <button onClick={handleStartOrAdvance}>
              {results.questionIndex + 1 >= (question?.totalQuestions ?? 0) ? 'See final results' : 'Next question'}
            </button>
          )}
        </>
      )}

      <button onClick={onLeave}>Leave</button>
    </main>
  )
}

export default Lobby
