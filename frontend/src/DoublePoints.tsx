import { useI18n } from './i18n'
import type { QuestionMessage } from './stomp'

/** Shown above the question when the team that picked the square can win double. */
function DoublePoints({ question }: { question: QuestionMessage }) {
  const { t, teamLabel } = useI18n()
  return (
    <p className="double-points" role="status">
      <strong>
        <span aria-hidden>🎲</span> {t.doublePoints}
      </strong>{' '}
      {t.canWin(teamLabel(question.primaryTeam ?? ''), question.points * 2)}
    </p>
  )
}

export default DoublePoints
