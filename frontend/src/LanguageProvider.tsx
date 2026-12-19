import { useEffect, useState, type ReactNode } from 'react'
import { linkedLanguage } from './joinLink'
import { LanguageContext, type Language } from './i18n'

const STORAGE_KEY = 'trivia-arena-language'

/** The link's language, then the earlier choice on this device, then the browser's language. */
function initialLanguage(): Language {
  const linked = linkedLanguage()
  if (linked) {
    // It leaves the address once the page is open, so remember it for a refresh.
    save(linked)
    return linked
  }
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    if (saved === 'en' || saved === 'no') return saved
  } catch {
    // storage is blocked
  }
  return /^(no|nb|nn)\b/i.test(navigator.language) ? 'no' : 'en'
}

function save(language: Language): void {
  try {
    localStorage.setItem(STORAGE_KEY, language)
  } catch {
    // storage is blocked; the choice lasts until the page is closed
  }
}

function LanguageProvider({ children }: { children: ReactNode }) {
  const [language, setLanguageState] = useState<Language>(initialLanguage)

  useEffect(() => {
    document.documentElement.lang = language
  }, [language])

  function setLanguage(next: Language) {
    setLanguageState(next)
    save(next)
  }

  return <LanguageContext.Provider value={{ language, setLanguage }}>{children}</LanguageContext.Provider>
}

export default LanguageProvider
