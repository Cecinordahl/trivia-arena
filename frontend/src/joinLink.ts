import type { Language } from './i18n'

const JOIN = 'join'
const TV = 'tv'
const LANGUAGE = 'lang'

function parameter(name: string): string | null {
  return new URLSearchParams(window.location.search).get(name)
}

function codeFrom(name: string): string | null {
  const code = parameter(name)?.trim().toUpperCase()
  return code && /^[A-Z0-9]{4}$/.test(code) ? code : null
}

/** Opens the join page with the code filled in. */
export function joinLink(code: string): string {
  return `${window.location.origin}/?${JOIN}=${encodeURIComponent(code)}`
}

/** Shows the game on a shared screen, starting in the given language. */
export function tvLink(code: string, language: Language): string {
  return `${window.location.origin}/?${TV}=${encodeURIComponent(code)}&${LANGUAGE}=${language}`
}

/** The game code in the page's address, if it was opened from a join link. */
export function linkedCode(): string | null {
  return codeFrom(JOIN)
}

/** The game this page shows on a shared screen. It stays in the address, so a refresh comes back to it. */
export function linkedTvCode(): string | null {
  return codeFrom(TV)
}

export function linkedLanguage(): Language | null {
  const language = parameter(LANGUAGE)
  return language === 'en' || language === 'no' ? language : null
}

/** Null clears the address, so a later refresh starts on the front page. */
export function setTvAddress(code: string | null): void {
  const search = code ? `?${TV}=${encodeURIComponent(code)}` : ''
  window.history.replaceState(null, '', window.location.pathname + search)
}

/** Tidies the address, so a later refresh doesn't start joining again or undo a change of language. */
export function tidyAddress(): void {
  if (window.location.search) setTvAddress(linkedTvCode())
}
