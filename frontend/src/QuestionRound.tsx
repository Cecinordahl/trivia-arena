import { useEffect, useState } from 'react'
import type { QuestionMessage, ResultsMessage } from './stomp'
import { useI18n } from './i18n'
import { LookAtTv } from './Controller'
import { optionLetter } from './helpers'
import { categoryIcon } from './ui'
import { useSecondsLeft } from './useSecondsLeft'
import { useTicks } from './useSounds'

type QuestionRoundProps = {
  question: QuestionMessage
  results: ResultsMessage | null
  myTeam: string | null
  /** My team has already answered this question incorrectly. */
  answeredWrong: boolean
  /** A TV shows the question and the countdown, so only show what is needed to answer. */
  controller: boolean
  /** This device plays the game's sounds. */
  sound: boolean
  onAnswer: (optionIndex: number) => void
}

function QuestionRound({ question, results, myTeam, answeredWrong, controller, sound, onAnswer }: QuestionRoundProps) {
  const { language, t, categoryName, teamLabel } = useI18n()
  const { text, options } = question[language]
  const primaryTeam = teamLabel(question.primaryTeam)
  const [selected, setSelected] = useState<number | null>(null)
  const secondsLeft = useSecondsLeft(question)
  useTicks(secondsLeft, sound && results === null)

  useEffect(() => {
    setSelected(null)
  }, [question])

  const canAnswer =
    myTeam !== null &&
    !answeredWrong &&
    (question.stealPhase ? myTeam !== question.primaryTeam : myTeam === question.primaryTeam)

  // My team had its chance: it answered wrong, or ran out of time and the steal phase opened.
  const missed = answeredWrong || (question.stealPhase && myTeam === question.primaryTeam)

  function handleAnswer(optionIndex: number) {
    if (canAnswer && selected === null) {
      setSelected(optionIndex)
      onAnswer(optionIndex)
    }
  }

  return (
    <div>
      {!controller && (
        <h2 className="question-header">
          <span aria-hidden>{categoryIcon(question.category)}</span> {categoryName(question.category)} —{' '}
          <span className="points">{question.points}</span>
        </h2>
      )}
      {results ? (
        <div className="results-banner">
          <p>
            {t.correctAnswer} <strong>{options[results.correctOptionIndex]}</strong> <span className="check">✓</span>
          </p>
          {results.winningTeam ? (
            <p className="winner">✨ {t.won(teamLabel(results.winningTeam), results.points)} 🪙</p>
          ) : (
            <p className="no-winner">{results.skipped ? t.questionSkipped : t.nobodyGotIt}</p>
          )}
        </div>
      ) : (
        <>
          <p className="status-line">
            {question.stealPhase
              ? t.steal(primaryTeam)
              : controller && canAnswer
                ? t.yourTurnToAnswer
                : t.isAnswering(primaryTeam)}
          </p>
          {!controller && (
            <>
              <p className={`countdown ${secondsLeft <= 5 ? 'low' : ''}`}>{String(secondsLeft).padStart(2, '0')}s</p>
              <p className="question-text">{text}</p>
            </>
          )}
          {controller && !canAnswer ? (
            <LookAtTv />
          ) : (
            <ul className={controller ? 'options controller' : 'options'}>
              {options.map((option, index) => (
                <li key={index}>
                  <button
                    onClick={() => handleAnswer(index)}
                    disabled={!canAnswer || selected !== null}
                    className={selected === index ? 'selected' : ''}
                  >
                    {controller && <span className="option-letter">{optionLetter(index)}</span>}
                    <span>{option}</span>
                  </button>
                </li>
              ))}
            </ul>
          )}
          {missed ? (
            <p className="missed-note" role="status">
              <strong>{answeredWrong ? `🤔 ${t.notQuiteRight}` : `⏰ ${t.timesUp}`}</strong> {t.anyoneElse}
            </p>
          ) : (
            !canAnswer &&
            !controller && (
              <p className="status-line" style={{ marginTop: '1rem' }}>
                {question.stealPhase ? t.waitingForOthers : t.waitingFor(primaryTeam)}
              </p>
            )
          )}
        </>
      )}
    </div>
  )
}

export default QuestionRound
