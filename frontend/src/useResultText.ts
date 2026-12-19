import { winnersOf } from './helpers'
import { useI18n } from './i18n'
import type { ResultsMessage } from './stomp'

/** One line about who got the points. */
export function useResultText(results: ResultsMessage | null): { text: string; won: boolean } {
  const { language, t, teamLabel } = useI18n()
  if (!results) return { text: '', won: false }
  const winners = winnersOf(results).map(teamLabel)
  if (winners.length === 0) return { text: results.skipped ? t.questionSkipped : t.nobodyGotIt, won: false }
  const names = new Intl.ListFormat(language, { type: 'conjunction' }).format(winners)
  const won = winners.length > 1 ? t.wonEach : t.won
  return { text: `✨ ${won(names, results.points)} 🪙`, won: true }
}
