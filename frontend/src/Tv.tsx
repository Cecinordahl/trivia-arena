import { useLayoutEffect } from 'react'
import Board from './Board'
import Ending from './Ending'
import { optionLetter } from './helpers'
import Setup, { type SetupActions } from './Setup'
import type { QuestionMessage, ResultsMessage } from './stomp'
import SoundButton from './SoundButton'
import { useI18n } from './i18n'
import { categoryIcon, LanguageSwitch, Paused, Title } from './ui'
import { useRoom } from './useRoom'
import { useSecondsLeft } from './useSecondsLeft'
import { useGameSounds, useTicks } from './useSounds'

const nothing = () => {}

/** The TV only watches; the host sets up the game on their own device. */
const NO_ACTIONS: SetupActions = {
  setExpectedPlayers: nothing,
  confirmPlayers: nothing,
  shuffleTeams: nothing,
  assignTeam: nothing,
  renameTeam: nothing,
  startGame: nothing,
  removePlayer: nothing,
}

function TvQuestion({ question, results }: { question: QuestionMessage; results: ResultsMessage | null }) {
  const { language, t, categoryName, teamLabel } = useI18n()
  const secondsLeft = useSecondsLeft(question)
  useTicks(secondsLeft, results === null)
  const { text, options } = question[language]
  const primaryTeam = teamLabel(question.primaryTeam)

  return (
    <div className="card tv-question">
      <h2 className="question-header">
        <span aria-hidden>{categoryIcon(question.category)}</span> {categoryName(question.category)} — {question.points}
      </h2>
      {results ? (
        <p className={results.winningTeam ? 'tv-result winner' : 'tv-result'}>
          {results.winningTeam
            ? `✨ ${t.won(teamLabel(results.winningTeam), results.points)} 🪙`
            : results.skipped
              ? t.questionSkipped
              : t.nobodyGotIt}
        </p>
      ) : (
        <>
          <p className="status-line">{question.stealPhase ? t.steal(primaryTeam) : t.isAnswering(primaryTeam)}</p>
          <p className={`countdown ${secondsLeft <= 5 ? 'low' : ''}`}>{String(secondsLeft).padStart(2, '0')}s</p>
        </>
      )}
      <p className="question-text">{text}</p>
      <ul className="tv-options">
        {options.map((option, index) => {
          const correct = results?.correctOptionIndex === index
          return (
            <li key={index} className={results ? (correct ? 'correct' : 'incorrect') : undefined}>
              <span className="option-letter">{optionLetter(index)}</span>
              <span>{option}</span>
              {correct && <span role="img" aria-label={t.correctAnswer}>✓</span>}
            </li>
          )
        })}
      </ul>
    </div>
  )
}

/** The game on a shared screen. It isn't a player: it has no name, no turn and no buttons that affect the game. */
function Tv({ code, onLeave }: { code: string; onLeave: () => void }) {
  const { t } = useI18n()
  const room = useRoom(code, null)
  const { roomState, view, board, question, results, paused } = room
  useGameSounds(room, true)

  // Scales the whole page to the screen.
  useLayoutEffect(() => {
    document.documentElement.dataset.tv = ''
    return () => {
      delete document.documentElement.dataset.tv
    }
  }, [])

  return (
    <main className="app-shell tv">
      <div className="tv-top">
        <button className="link" onClick={onLeave}>
          {t.leave}
        </button>
        <SoundButton />
        <LanguageSwitch />
      </div>
      <Title>{roomState?.gameName ?? 'Trivia Arena'}</Title>

      {view === 'lobby' &&
        (roomState && (roomState.stage === 'WAITING' || roomState.stage === 'TEAMS') ? (
          <Setup state={roomState} me={undefined} actions={NO_ACTIONS} />
        ) : (
          <div className="card">
            <p>{t.connecting}</p>
          </div>
        ))}

      {paused && <Paused />}

      {view === 'board' && board && !paused && (
        <div className="card">
          <Board board={board} myTeam={null} onSelect={nothing} />
        </div>
      )}

      {(view === 'question' || view === 'results') && question && !paused && (
        <TvQuestion question={question} results={view === 'results' ? results : null} />
      )}

      {view === 'finished' && board && <Ending scoreboard={board.scoreboard} isHost={false} onPlayAgain={nothing} />}
    </main>
  )
}

export default Tv
