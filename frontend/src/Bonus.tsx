import { useI18n } from './i18n'
import { BONUS_CATEGORY, categoryIcon } from './ui'

/** Shown when the board is empty, just before the bonus question opens. */
function BonusIntro() {
  const { t, categoryName } = useI18n()
  return (
    <div className="card bonus-intro" role="status">
      <p className="bonus-icon" aria-hidden>
        {categoryIcon(BONUS_CATEGORY)}
      </p>
      <h2 className="winner-headline">{categoryName(BONUS_CATEGORY)}</h2>
      <p className="bonus-rules">{t.bonusRules}</p>
      <p className="hint">{t.bonusGetReady}</p>
    </div>
  )
}

export default BonusIntro
