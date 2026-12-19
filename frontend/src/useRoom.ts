import { useEffect, useRef, useState } from 'react'
import type { Client } from '@stomp/stompjs'
import { connectToRoom, type BoardMessage, type QuestionMessage, type ResultsMessage, type RoomState } from './stomp'

type View = 'lobby' | 'board' | 'question' | 'results' | 'finished'

const RESULTS_DISPLAY_MS = 4000

/** Follows a game live, as a player or, when the nickname is null, as a shared screen. */
export function useRoom(code: string, nickname: string | null) {
  const [roomState, setRoomState] = useState<RoomState | null>(null)
  const [view, setView] = useState<View>('lobby')
  const [board, setBoard] = useState<BoardMessage | null>(null)
  const [question, setQuestion] = useState<QuestionMessage | null>(null)
  const [results, setResults] = useState<ResultsMessage | null>(null)
  const [wrongTeams, setWrongTeams] = useState<string[]>([])
  const [removed, setRemoved] = useState(false)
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
      // Someone picked the next square before this device was done showing the last result.
      if (pendingBoardRef.current) {
        setBoard(pendingBoardRef.current)
        pendingBoardRef.current = null
      }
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
        if (snapshot.question) {
          setBoard(snapshot.board)
          showQuestion(snapshot.question)
        } else showBoard(snapshot.board)
      },
      onWrongAnswer: ({ teamName }) => setWrongTeams((prev) => [...prev, teamName]),
      onPlayerRemoved: (name) => {
        if (name.toLowerCase() === nickname?.toLowerCase()) setRemoved(true)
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

  const paused = (view === 'question' && question?.paused) || (view === 'board' && board?.paused) || false

  return { roomState, view, board, question, results, wrongTeams, paused, removed, clientRef }
}
