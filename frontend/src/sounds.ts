/** The game's sounds, made in code so there are no files to load or license. Try them on /sounds.html in dev. */

type Note = {
  /** Hz */
  pitch: number
  /** Seconds after the sound starts */
  at: number
  /** Seconds */
  length: number
  wave?: OscillatorType
  volume?: number
  /** Glides to this pitch over the length of the note. */
  slideTo?: number
}

const C4 = 261.6
const E4 = 329.6
const G4 = 392
const C5 = 523.3
const E5 = 659.3
const G5 = 784
const A5 = 880
const C6 = 1046.5

const SOUNDS = {
  tick: [{ pitch: A5, at: 0, length: 0.06 }],
  right: [
    { pitch: C5, at: 0, length: 0.1 },
    { pitch: E5, at: 0.09, length: 0.1 },
    { pitch: G5, at: 0.18, length: 0.1 },
    { pitch: C6, at: 0.27, length: 0.35 },
  ],
  wrong: [
    { pitch: 247, slideTo: 208, at: 0, length: 0.28, wave: 'triangle', volume: 0.35 },
    { pitch: 196, slideTo: 131, at: 0.3, length: 0.5, wave: 'triangle', volume: 0.35 },
  ],
  steal: [
    { pitch: E5, at: 0, length: 0.08 },
    { pitch: A5, at: 0.1, length: 0.08 },
    { pitch: E5, at: 0.2, length: 0.08 },
    { pitch: A5, at: 0.3, length: 0.22 },
  ],
  double: [
    { pitch: C5, at: 0, length: 0.07 },
    { pitch: G5, at: 0.08, length: 0.07 },
    { pitch: E5, at: 0.16, length: 0.07 },
    { pitch: A5, at: 0.24, length: 0.07 },
    { pitch: G5, at: 0.32, length: 0.07 },
    { pitch: C6, at: 0.42, length: 0.12 },
    { pitch: C6, at: 0.58, length: 0.4 },
    { pitch: E5, at: 0.58, length: 0.4, volume: 0.08 },
  ],
  bonus: [
    { pitch: C5, at: 0, length: 0.1 },
    { pitch: C5, at: 0.12, length: 0.1 },
    { pitch: E5, at: 0.24, length: 0.1 },
    { pitch: E5, at: 0.36, length: 0.1 },
    { pitch: G5, at: 0.48, length: 0.1 },
    { pitch: G5, at: 0.6, length: 0.1 },
    { pitch: C5, slideTo: C6, at: 0.75, length: 0.6 },
  ],
  fanfare: [
    { pitch: G4, at: 0, length: 0.12 },
    { pitch: G4, at: 0.15, length: 0.12 },
    { pitch: G4, at: 0.3, length: 0.12 },
    { pitch: C5, at: 0.45, length: 0.4 },
    { pitch: G4, at: 0.9, length: 0.18 },
    { pitch: C5, at: 1.1, length: 1.1 },
    { pitch: E5, at: 1.1, length: 1.1, volume: 0.08 },
    { pitch: G5, at: 1.1, length: 1.1, volume: 0.08 },
    { pitch: C4, at: 0.45, length: 0.4, wave: 'triangle', volume: 0.2 },
    { pitch: E4, at: 0.9, length: 0.18, wave: 'triangle', volume: 0.2 },
    { pitch: C4, at: 1.1, length: 1.1, wave: 'triangle', volume: 0.2 },
  ],
} satisfies Record<string, Note[]>

export type SoundName = keyof typeof SOUNDS

export const SOUND_NAMES = Object.keys(SOUNDS) as SoundName[]

/** Adds the sound's notes to the output and returns when it ends. */
export function schedule(context: BaseAudioContext, output: AudioNode, name: SoundName, start: number): number {
  const notes: Note[] = SOUNDS[name]
  for (const { pitch, at, length, wave = 'square', volume = 0.12, slideTo } of notes) {
    const from = start + at
    const to = from + length
    const oscillator = context.createOscillator()
    oscillator.type = wave
    oscillator.frequency.setValueAtTime(pitch, from)
    if (slideTo) oscillator.frequency.exponentialRampToValueAtTime(slideTo, to)
    // Fades in and out, since a wave that starts or stops abruptly clicks.
    const gain = context.createGain()
    gain.gain.setValueAtTime(0, from)
    gain.gain.linearRampToValueAtTime(volume, from + 0.01)
    gain.gain.setValueAtTime(volume, from + length * 0.5)
    gain.gain.linearRampToValueAtTime(0, to)
    oscillator.connect(gain).connect(output)
    oscillator.start(from)
    oscillator.stop(to)
  }
  return start + Math.max(...notes.map((note) => note.at + note.length))
}

/** Blocked: browsers allow no sound until someone has clicked on the page. */
export type SoundState = 'on' | 'muted' | 'blocked'

const MUTED_STORAGE = 'trivia-arena-muted'

function readMuted(): boolean {
  try {
    return localStorage.getItem(MUTED_STORAGE) === 'true'
  } catch {
    return false
  }
}

let muted = readMuted()
let context: AudioContext | null = null
let master: GainNode | null = null
let busyUntil = 0
const listeners = new Set<() => void>()

function notify(): void {
  listeners.forEach((listener) => listener())
}

function unblock(): void {
  // Can fail if the browser still won't allow it; the next click tries again.
  if (context && context.state !== 'running') context.resume().catch(() => {})
}

/** A press anywhere will do, except on the sound button, which decides for itself what its click means. */
function unblockOnPress(event: Event): void {
  if (event.target instanceof Element && event.target.closest('.sound-button')) return
  unblock()
}

function open(): void {
  if (context) return
  context = new AudioContext()
  context.onstatechange = notify
  master = context.createGain()
  master.gain.value = muted ? 0 : 1
  master.connect(context.destination)
  document.addEventListener('click', unblockOnPress)
  // Disabled buttons, like the squares on the TV's board, get no clicks.
  document.addEventListener('pointerup', unblockOnPress)
}

export function subscribeToSound(listener: () => void): () => void {
  open()
  listeners.add(listener)
  return () => listeners.delete(listener)
}

export function soundState(): SoundState {
  if (muted) return 'muted'
  return context?.state === 'running' ? 'on' : 'blocked'
}

/** Turns sound on or off, or gets it going if the browser has blocked it. */
export function toggleSound(): void {
  open()
  if (soundState() === 'blocked') {
    unblock()
    return
  }
  muted = !muted
  if (master) master.gain.value = muted ? 0 : 1
  try {
    localStorage.setItem(MUTED_STORAGE, String(muted))
  } catch {
    // storage is blocked; the choice lasts until the page is closed
  }
  notify()
}

/** Sounds wait for each other, so a wrong answer is heard before the steal it opens. Ticks keep their own time. */
export function play(name: SoundName): void {
  if (!context || !master || soundState() !== 'on') return
  if (name === 'tick') {
    schedule(context, master, name, context.currentTime)
  } else {
    busyUntil = schedule(context, master, name, Math.max(context.currentTime, busyUntil))
  }
}
