import { useEffect, useState } from 'react'
import type { QuestionMessage } from './stomp'

/** Counts down from the question's answer time. Starts over when the steal phase opens. */
export function useSecondsLeft(question: QuestionMessage): number {
  const [secondsLeft, setSecondsLeft] = useState(question.durationSeconds)

  useEffect(() => {
    setSecondsLeft(question.durationSeconds)
    const interval = window.setInterval(() => {
      setSecondsLeft((prev) => Math.max(0, prev - 1))
    }, 1000)
    return () => window.clearInterval(interval)
  }, [question])

  return secondsLeft
}
