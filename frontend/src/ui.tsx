import { useState, type ReactNode } from 'react'
import type { PlayerView } from './stomp'
import { withoutYear } from './boards'
import { useI18n, type Language } from './i18n'

export const BONUS_CATEGORY = 'Bonus'

const CATEGORY_ICONS: Record<string, string> = {
  [BONUS_CATEGORY]: '⭐',
  Geography: '🌍',
  Science: '🔬',
  History: '🏛️',
  'Movies & TV': '🎬',
  Sports: '⚽',
  Music: '🎵',
  'Food & Drink': '🍕',
  Literature: '📚',
  Technology: '💻',
  'Art & Architecture': '🎨',
  Mythology: '🐉',
  Animals: '🦊',
  'Christmas Movies': '🎬',
  'Christmas Songs': '🎶',
  'Christmas Food & Drink': '🍪',
  'Christmas Around the World': '🌍',
  'Santa & Reindeer': '🎅',
  'Christmas History': '📜',
  'Christmas Stories': '📚',
  'Winter & Snow': '❄️',
  'The Nativity': '⭐',
  'True or Weird?': '🤪',
  'Nordic Christmas': '🕯️',
  World: '🌍',
  Norway: '🇳🇴',
  'Winter Olympics': '🏅',
  'World Cup': '⚽',
  'Movies, Music & Games': '🎬',
  'Science & Space': '🚀',
}

export function categoryIcon(category: string): string {
  return CATEGORY_ICONS[withoutYear(category)] ?? '❓'
}

const AVATAR_COLORS = ['#7fa6e0', '#e59a7a', '#8cc49a', '#c99ae0', '#e8c25a', '#6fc3c9', '#e58fae', '#a3a8d6']

export function Avatar({ name, size = 'md' }: { name: string; size?: 'sm' | 'md' }) {
  let hash = 0
  for (const ch of name) hash = (hash * 31 + ch.charCodeAt(0)) >>> 0
  return (
    <span className={`avatar avatar-${size}`} style={{ background: AVATAR_COLORS[hash % AVATAR_COLORS.length] }} aria-hidden>
      {name.trim().charAt(0).toUpperCase() || '?'}
    </span>
  )
}

export function PlayerName({ player }: { player: PlayerView }) {
  const { t } = useI18n()
  return (
    <span className={player.connected ? undefined : 'disconnected'} title={player.connected ? undefined : t.disconnected}>
      {player.nickname}
    </span>
  )
}

/** Instead of the board or question while the host has paused the game, so nobody gets extra time to think. */
export function Paused() {
  const { t } = useI18n()
  return (
    <div className="card paused" role="status">
      <p className="paused-title">
        <span aria-hidden>⏸</span> {t.paused}
      </p>
      <p className="hint">{t.pausedHint}</p>
    </div>
  )
}

export function Title({ children }: { children: ReactNode }) {
  return (
    <h1 className="title">
      <span className="sparkle sparkle-left" aria-hidden>
        ✦
      </span>
      {children}
      <span className="sparkle sparkle-right" aria-hidden>
        ✦
      </span>
    </h1>
  )
}

const LANGUAGES: { value: Language; label: string }[] = [
  { value: 'no', label: 'Norsk' },
  { value: 'en', label: 'English' },
]

export function LanguageSwitch() {
  const { language, setLanguage } = useI18n()
  return (
    <div className="language-switch" role="group" aria-label="Språk / Language">
      {LANGUAGES.map(({ value, label }) => (
        <button
          key={value}
          type="button"
          lang={value}
          className={value === language ? 'selected' : undefined}
          aria-pressed={value === language}
          onClick={() => setLanguage(value)}
        >
          {label}
        </button>
      ))}
    </div>
  )
}

export function CopyButton({ text, label }: { text: string; label: string }) {
  const { t } = useI18n()
  const [copied, setCopied] = useState(false)
  return (
    <button
      type="button"
      className="icon-button"
      aria-label={label}
      title={copied ? t.copied : label}
      onClick={() => {
        void navigator.clipboard?.writeText(text).then(() => {
          setCopied(true)
          window.setTimeout(() => setCopied(false), 1500)
        })
      }}
    >
      {copied ? '✓' : '⧉'}
    </button>
  )
}
