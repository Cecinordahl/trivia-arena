import { useEffect, useState } from 'react'
import type { QuestionMessage, ResultsMessage } from './stomp'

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
      <h2>
        {question.category} — {question.points}
      </h2>
      {results ? (
        <>
          <p>Correct answer: {question.options[results.correctOptionIndex]}</p>
          <p>{results.winningTeam ? `${results.winningTeam} won ${results.points} points!` : 'Nobody got it.'}</p>
        </>
      ) : (
        <>
          <p>
            {question.stealPhase
              ? `Steal window! Any team except ${question.primaryTeam} can answer.`
              : `${question.primaryTeam} is answering...`}
          </p>
          <p style={{ fontSize: '1.5rem', fontWeight: 'bold', color: secondsLeft <= 5 ? 'crimson' : 'inherit' }}>
            {String(secondsLeft).padStart(2, '0')}s
          </p>
          <p>{question.text}</p>
          <ul style={{ listStyle: 'none', padding: 0 }}>
            {question.options.map((option, index) => (
              <li key={option}>
                <button
                  onClick={() => handleAnswer(index)}
                  disabled={!canAnswer || selected !== null}
                  style={{ fontWeight: selected === index ? 'bold' : 'normal' }}
                >
                  {option}
                </button>
              </li>
            ))}
          </ul>
          {!canAnswer && <p>Waiting for {question.stealPhase ? 'another team' : question.primaryTeam}...</p>}
        </>
      )}
    </div>
  )
}

export default QuestionRound
