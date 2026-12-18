import { useEffect, useState, type ReactNode } from 'react'
import { LanguageContext, type Language } from './i18n'

const STORAGE_KEY = 'trivia-arena-language'

/** The player's earlier choice on this device, otherwise the browser's language. */
function initialLanguage(): Language {
  try {
    const saved = localStorage.getItem(STORAGE_KEY)
    if (saved === 'en' || saved === 'no') return saved
  } catch {
    // storage is blocked
  }
  return /^(no|nb|nn)\b/i.test(navigator.language) ? 'no' : 'en'
}

function LanguageProvider({ children }: { children: ReactNode }) {
  const [language, setLanguageState] = useState<Language>(initialLanguage)

  useEffect(() => {
    document.documentElement.lang = language
  }, [language])

  function setLanguage(next: Language) {
    setLanguageState(next)
    try {
      localStorage.setItem(STORAGE_KEY, next)
    } catch {
      // storage is blocked; the choice lasts until the page is closed
    }
  }

  return <LanguageContext.Provider value={{ language, setLanguage }}>{children}</LanguageContext.Provider>
}

export default LanguageProvider
