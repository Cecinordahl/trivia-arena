import { useEffect, useState } from 'react'
import type { QuestionMessage, ResultsMessage } from './stomp'
import { useI18n } from './i18n'
import { categoryIcon } from './ui'

type QuestionRoundProps = {
  question: QuestionMessage
  results: ResultsMessage | null
  myTeam: string | null
  /** My team has already answered this question incorrectly. */
  answeredWrong: boolean
  onAnswer: (optionIndex: number) => void
}

function QuestionRound({ question, results, myTeam, answeredWrong, onAnswer }: QuestionRoundProps) {
  const { language, t, categoryName, teamLabel } = useI18n()
  const { text, options } = question[language]
  const primaryTeam = teamLabel(question.primaryTeam)
  const [selected, setSelected] = useState<number | null>(null)
  const [secondsLeft, setSecondsLeft] = useState(question.durationSeconds)

  useEffect(() => {
    setSelected(null)
  }, [question])

  useEffect(() => {
    setSecondsLeft(question.durationSeconds)
    const interval = window.setInterval(() => {
      setSecondsLeft((prev) => Math.max(0, prev - 1))
    }, 1000)
    return () => window.clearInterval(interval)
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
      <h2 className="question-header">
        <span aria-hidden>{categoryIcon(question.category)}</span> {categoryName(question.category)} —{' '}
        <span className="points">{question.points}</span>
      </h2>
      {results ? (
        <div className="results-banner">
          <p>
            {t.correctAnswer} <strong>{options[results.correctOptionIndex]}</strong> <span className="check">✓</span>
          </p>
          {results.winningTeam ? (
            <p className="winner">✨ {t.won(teamLabel(results.winningTeam), results.points)} 🪙</p>
          ) : (
            <p className="no-winner">{t.nobodyGotIt}</p>
          )}
        </div>
      ) : (
        <>
          <p className="status-line">
            {question.stealPhase ? t.steal(primaryTeam) : t.isAnswering(primaryTeam)}
          </p>
          <p className={`countdown ${secondsLeft <= 5 ? 'low' : ''}`}>{String(secondsLeft).padStart(2, '0')}s</p>
          <p className="question-text">{text}</p>
          <ul className="options">
            {options.map((option, index) => (
              <li key={index}>
                <button
                  onClick={() => handleAnswer(index)}
                  disabled={!canAnswer || selected !== null}
                  className={selected === index ? 'selected' : ''}
                >
                  {option}
                </button>
              </li>
            ))}
          </ul>
          {missed ? (
            <p className="missed-note" role="status">
              <strong>{answeredWrong ? `🤔 ${t.notQuiteRight}` : `⏰ ${t.timesUp}`}</strong> {t.anyoneElse}
            </p>
          ) : (
            !canAnswer && (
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
