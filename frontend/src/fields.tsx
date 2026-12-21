import type { ReactNode } from 'react'
import type { BoardType } from './api'
import { BOARDS, BOARD_TYPES } from './boards'
import { useI18n } from './i18n'
import { categoryIcon } from './ui'

type ChoiceProps<T extends string | boolean> = {
  label: string
  value: T
  options: { value: T; label: string; hint: string }[]
  onChange: (value: T) => void
}

export function Choice<T extends string | boolean>({ label, value, options, onChange }: ChoiceProps<T>) {
  return (
    <fieldset className="field choice">
      <legend>{label}</legend>
      <div className="choice-options">
        {options.map((option) => (
          <button
            key={String(option.value)}
            type="button"
            className={option.value === value ? 'choice-option selected' : 'choice-option'}
            aria-pressed={option.value === value}
            onClick={() => onChange(option.value)}
          >
            <span className="choice-marker" aria-hidden />
            <span className="choice-text">
              <strong>{option.label}</strong>
              <span>{option.hint}</span>
            </span>
          </button>
        ))}
      </div>
    </fieldset>
  )
}

export function Field({ id, label, children }: { id: string; label: ReactNode; children: ReactNode }) {
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      {children}
    </div>
  )
}

export function BoardChoice({ value, onChange }: { value: BoardType; onChange: (board: BoardType) => void }) {
  const { t } = useI18n()
  return (
    <Choice
      label={t.board}
      value={value}
      onChange={onChange}
      options={BOARD_TYPES.map((board) => ({
        value: board,
        label: `${BOARDS[board].icon} ${t.boards[board].name}`,
        hint: t.boards[board].hint,
      }))}
    />
  )
}

type CategoryPickerProps = {
  all: string[]
  excluded: string[]
  onChange: (excluded: string[]) => void
}

export function CategoryPicker({ all, excluded, onChange }: CategoryPickerProps) {
  const { t, categoryName } = useI18n()
  if (all.length === 0) return null

  function toggle(category: string) {
    onChange(excluded.includes(category) ? excluded.filter((c) => c !== category) : [...excluded, category])
  }

  return (
    <fieldset className="field choice">
      <legend>{t.categoryCount(all.filter((category) => !excluded.includes(category)).length, all.length)}</legend>
      <div className="category-options">
        {all.map((category) => {
          const selected = !excluded.includes(category)
          return (
            <button
              key={category}
              type="button"
              className={selected ? 'choice-option selected' : 'choice-option'}
              aria-pressed={selected}
              onClick={() => toggle(category)}
            >
              <span aria-hidden>{categoryIcon(category)}</span>
              {categoryName(category)}
            </button>
          )
        })}
      </div>
      <div className="row">
        <button type="button" className="link" onClick={() => onChange([])}>
          {t.selectAll}
        </button>
        <button type="button" className="link" onClick={() => onChange(all)}>
          {t.clearAll}
        </button>
      </div>
    </fieldset>
  )
}
