import { useSyncExternalStore } from 'react'
import { useI18n } from './i18n'
import { soundState, subscribeToSound, toggleSound } from './sounds'

function SoundButton() {
  const { t } = useI18n()
  const state = useSyncExternalStore(subscribeToSound, soundState)
  const label = state === 'on' ? t.mute : t.unmute
  return (
    <button type="button" className="sound-button" aria-label={label} title={label} onClick={toggleSound}>
      <span aria-hidden>{state === 'on' ? '🔊' : '🔇'}</span>
      {state === 'blocked' && ` ${label}`}
    </button>
  )
}

export default SoundButton
