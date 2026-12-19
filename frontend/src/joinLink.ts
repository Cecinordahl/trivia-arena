const PARAMETER = 'join'

/** Opens the join page with the code filled in. */
export function joinLink(code: string): string {
  return `${window.location.origin}/?${PARAMETER}=${encodeURIComponent(code)}`
}

/** The game code in the page's address, if it was opened from a join link. */
export function linkedCode(): string | null {
  const code = new URLSearchParams(window.location.search).get(PARAMETER)?.trim().toUpperCase()
  return code && /^[A-Z0-9]{4}$/.test(code) ? code : null
}

/** Tidies the address, so a later refresh doesn't start joining again. */
export function clearJoinLink(): void {
  if (window.location.search) window.history.replaceState(null, '', window.location.pathname)
}
