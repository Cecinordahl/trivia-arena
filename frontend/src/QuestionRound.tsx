import { useEffect, useState } from 'react'
import type { QuestionMessage, ResultsMessage } from './stomp'
import { categoryIcon } from './ui'

type QuestionRoundProps = {
  question: QuestionMessage
  results: ResultsMessage | null
  myTeam: string | null
  onAnswer: (optionIndex: number) => void
}

function QuestionRound({ question, results, myTeam, onAnswer }: QuestionRoundProps) {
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
    myTeam !== null && (question.stealPhase ? myTeam !== question.primaryTeam : myTeam === question.primaryTeam)

  function handleAnswer(optionIndex: number) {
    if (canAnswer && selected === null) {
      setSelected(optionIndex)
      onAnswer(optionIndex)
    }
  }

  return (
    <div>
      <h2 className="question-header">
        <span aria-hidden>{categoryIcon(question.category)}</span> {question.category} —{' '}
        <span className="points">{question.points}</span>
      </h2>
      {results ? (
        <div className="results-banner">
          <p>
            Correct answer: <strong>{question.options[results.correctOptionIndex]}</strong> <span className="check">✓</span>
          </p>
          {results.winningTeam ? (
            <p className="winner">✨ {results.winningTeam} won {results.points} points! 🪙</p>
          ) : (
            <p className="no-winner">Nobody got it.</p>
          )}
        </div>
      ) : (
        <>
          <p className="status-line">
            {question.stealPhase
              ? `Steal! Anyone except ${question.primaryTeam} can answer.`
              : `${question.primaryTeam} is answering...`}
          </p>
          <p className={`countdown ${secondsLeft <= 5 ? 'low' : ''}`}>{String(secondsLeft).padStart(2, '0')}s</p>
          <p className="question-text">{question.text}</p>
          <ul className="options">
            {question.options.map((option, index) => (
              <li key={option}>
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
          {!canAnswer && (
            <p className="status-line" style={{ marginTop: '1rem' }}>
              Waiting for {question.stealPhase ? 'the others' : question.primaryTeam}...
            </p>
          )}
        </>
      )}
    </div>
  )
}

export default QuestionRound
