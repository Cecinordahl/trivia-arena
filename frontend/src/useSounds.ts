import { useEffect, useEffectEvent, useRef } from 'react'
import { winnersOf } from './helpers'
import { play, type SoundName } from './sounds'
import type { useRoom } from './useRoom'

const TICK_FROM = 5
const SAME_MOMENT_MS = 500

/** Plays the game's sounds. Off on phones while a TV plays them, so they aren't heard from everywhere at once. */
export function useGameSounds(room: ReturnType<typeof useRoom>, enabled: boolean): void {
  const { view, board, question, results, wrongTeams } = room
  const wrongCount = useRef(0)
  const lastWrongAt = useRef(-Infinity)

  const sound = useEffectEvent((name: SoundName) => {
    if (enabled) play(name)
  })

  // In the order they should be heard when they happen together.
  useEffect(() => {
    if (wrongTeams.length > wrongCount.current) {
      lastWrongAt.current = performance.now()
      sound('wrong')
    }
    wrongCount.current = wrongTeams.length
  }, [wrongTeams])

  // Not the question itself: a reconnect sends the same one again.
  const steal = question?.stealPhase ? `${question.category} ${question.points}` : null
  useEffect(() => {
    if (steal) sound('steal')
  }, [steal])

  const double = question?.doublePoints ? `${question.category} ${question.points}` : null
  useEffect(() => {
    if (double) sound('double')
  }, [double])

  useEffect(() => {
    if (!results) return
    if (results.skipped) return
    if (winnersOf(results).length > 0) sound('right')
    // Nobody got it. If that was because of a wrong answer, it has already been heard.
    else if (performance.now() - lastWrongAt.current > SAME_MOMENT_MS) sound('wrong')
  }, [results])

  const bonusNext = view === 'board' && board?.bonusNext
  useEffect(() => {
    if (bonusNext) sound('bonus')
  }, [bonusNext])

  useEffect(() => {
    if (view === 'finished') sound('fanfare')
  }, [view])
}

/** Ticks through the last seconds of the countdown. */
export function useTicks(secondsLeft: number, enabled: boolean): void {
  useEffect(() => {
    if (enabled && secondsLeft > 0 && secondsLeft <= TICK_FROM) play('tick')
  }, [secondsLeft, enabled])
}
