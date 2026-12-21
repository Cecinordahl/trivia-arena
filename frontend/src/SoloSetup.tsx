import { useState } from 'react'
import type { BoardType } from './api'
import { BOARD_TYPES } from './boards'
import { BoardChoice, CategoryPicker, Field } from './fields'
import { MAX_NAME } from './helpers'
import { playedGames, soloRecord } from './history'
import { useI18n, type ErrorCode } from './i18n'
import { savedGames } from './savedGames'

/** A whole board takes a while alone, so a few random categories are chosen to begin with. */
const SUGGESTED_CATEGORIES = 3

function suggest(all: string[]): string[] {
  const picked = new Set<string>()
  while (picked.size < Math.min(SUGGESTED_CATEGORIES, all.length)) {
    picked.add(all[Math.floor(Math.random() * all.length)])
  }
  return all.filter((category) => !picked.has(category))
}

type SoloSetupProps = {
  /** Null while they load. */
  boards: Record<BoardType, string[]> | null
  boardType: BoardType
  onBoardChange: (board: BoardType) => void
  busy: boolean
  error: ErrorCode | null
  onStart: (nickname: string, categories: string[]) => void
  onBack: () => void
}

function SoloSetup(props: SoloSetupProps) {
  const { t } = useI18n()
  // The suggestion is made when the form opens, so wait for the categories.
  if (props.boards) return <SoloForm {...props} boards={props.boards} />
  return (
    <div className="card">
      <p>{props.error ? t.errors[props.error] : t.connecting}</p>
      <button type="button" className="secondary" onClick={props.onBack}>
        {t.back}
      </button>
    </div>
  )
}

type SoloFormProps = SoloSetupProps & { boards: Record<BoardType, string[]> }

function SoloForm({ boards, boardType, onBoardChange, busy, error, onStart, onBack }: SoloFormProps) {
  const { language, t } = useI18n()
  const [name, setName] = useState(() => savedGames()[0]?.nickname ?? '')
  const [excluded, setExcluded] = useState(
    () => Object.fromEntries(BOARD_TYPES.map((board) => [board, suggest(boards[board])])) as Record<BoardType, string[]>,
  )
  const chosen = boards[boardType].filter((category) => !excluded[boardType].includes(category))
  const record = soloRecord(playedGames(), boardType, chosen.length)
  const problem = !name.trim() ? t.needYourName : chosen.length === 0 ? t.needCategory : null

  return (
    <form
      className="card"
      onSubmit={(e) => {
        e.preventDefault()
        if (!problem) onStart(name.trim(), chosen)
      }}
    >
      <h2 className="card-header">
        <span aria-hidden>🎯</span> {t.playSolo}
      </h2>
      <Field id="solo-name" label={t.yourName}>
        <input
          id="solo-name"
          value={name}
          onChange={(e) => setName(e.target.value)}
          placeholder={t.yourName}
          maxLength={MAX_NAME}
        />
      </Field>
      <BoardChoice value={boardType} onChange={onBoardChange} />
      <CategoryPicker
        all={boards[boardType]}
        excluded={excluded[boardType]}
        onChange={(next) => setExcluded((prev) => ({ ...prev, [boardType]: next }))}
      />
      {chosen.length > 0 && (
        <p className="solo-record">
          {record === null
            ? t.noRecordYet(chosen.length)
            : t.recordToBeat(chosen.length, record.toLocaleString(language))}
        </p>
      )}
      {error && <p className="error-text">{t.errors[error]}</p>}
      <div className="row form-actions">
        <button type="button" className="secondary" onClick={onBack}>
          {t.back}
        </button>
        <button type="submit" disabled={busy || problem !== null}>
          {t.startGame}
        </button>
      </div>
      {problem && <p className="hint">{problem}</p>}
    </form>
  )
}

export default SoloSetup
