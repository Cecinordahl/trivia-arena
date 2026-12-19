import { useLayoutEffect } from 'react'
import Board from './Board'
import BonusIntro from './Bonus'
import DoublePoints from './DoublePoints'
import Ending from './Ending'
import { optionLetter, teamsThatChose } from './helpers'
import Setup, { type SetupActions } from './Setup'
import type { QuestionMessage, ResultsMessage } from './stomp'
import SoundButton from './SoundButton'
import { useI18n } from './i18n'
import { Avatar, categoryIcon, LanguageSwitch, Paused, Title } from './ui'
import { useResultText } from './useResultText'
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

type TvQuestionProps = {
  question: QuestionMessage
  results: ResultsMessage | null
  /** Who has answered the bonus question. */
  answeredTeams: string[]
}

function TvQuestion({ question, results, answeredTeams }: TvQuestionProps) {
  const { language, t, categoryName, teamLabel } = useI18n()
  const secondsLeft = useSecondsLeft(question)
  useTicks(secondsLeft, results === null)
  const { text, options } = question[language]
  const primaryTeam = teamLabel(question.primaryTeam ?? '')
  const result = useResultText(results)

  return (
    <div className="card tv-question">
      <h2 className="question-header">
        <span aria-hidden>{categoryIcon(question.category)}</span> {categoryName(question.category)} — {question.points}
      </h2>
      {results ? (
        <p className={result.won ? 'tv-result winner' : 'tv-result'}>{result.text}</p>
      ) : (
        <>
          {question.doublePoints ? (
            <DoublePoints question={question} />
          ) : (
            <p className="status-line">
              {question.bonus ? t.everyoneAnswers : question.stealPhase ? t.steal(primaryTeam) : t.isAnswering(primaryTeam)}
            </p>
          )}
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
              {results && (
                <span className="chosen-by">
                  {teamsThatChose(results, index).map((team) => (
                    <span key={team}>
                      <Avatar name={teamLabel(team)} size="sm" /> {teamLabel(team)}
                    </span>
                  ))}
                </span>
              )}
            </li>
          )
        })}
      </ul>
      {results && <p className="fun-fact">💡 {results.fact[language]}</p>}
      {question.bonus && !results && (
        <p className="tv-answered">
          {answeredTeams.length === 0
            ? t.nobodyAnsweredYet
            : t.haveAnswered(new Intl.ListFormat(language, { type: 'conjunction' }).format(answeredTeams.map(teamLabel)))}
        </p>
      )}
    </div>
  )
}

/** The game on a shared screen. It isn't a player: it has no name, no turn and no buttons that affect the game. */
function Tv({ code, onLeave }: { code: string; onLeave: () => void }) {
  const { t } = useI18n()
  const room = useRoom(code, null)
  const { roomState, view, board, question, results, answeredTeams, paused } = room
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

      {view === 'board' && board?.bonusNext && !paused && <BonusIntro />}

      {view === 'board' && board && !board.bonusNext && !paused && (
        <div className="card">
          <Board board={board} myTeam={null} onSelect={nothing} />
        </div>
      )}

      {(view === 'question' || view === 'results') && question && !paused && (
        <TvQuestion
          question={question}
          results={view === 'results' ? results : null}
          answeredTeams={answeredTeams}
        />
      )}

      {view === 'finished' && board && <Ending scoreboard={board.scoreboard} isHost={false} onPlayAgain={nothing} />}
    </main>
  )
}

export default Tv
