import { useState, type FormEvent, type ReactNode } from 'react'
import { checkJoin, createRoom, fetchCategories, type GameMode, type TeamAssignment } from './api'
import Lobby from './Lobby'
import { categoryIcon, Title } from './ui'

type Screen = 'choose' | 'create' | 'join'

const MAX_NAME = 20
const MAX_GAME_NAME = 40
const MIN_TEAMS = 2
const MAX_TEAMS = 10
const MAX_PLAYERS = 50
const MIN_ANSWER_SECONDS = 10
const MAX_ANSWER_SECONDS = 300
const DEFAULT_ANSWER_SECONDS = 30

function formatDuration(totalSeconds: number): string {
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${minutes}:${seconds.toString().padStart(2, '0')}`
}

type ChoiceProps<T extends string | boolean> = {
  label: string
  value: T
  options: { value: T; label: string; hint: string }[]
  onChange: (value: T) => void
}

function Choice<T extends string | boolean>({ label, value, options, onChange }: ChoiceProps<T>) {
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

function Field({ id, label, children }: { id: string; label: ReactNode; children: ReactNode }) {
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      {children}
    </div>
  )
}

function App() {
  const [screen, setScreen] = useState<Screen>('choose')
  const [session, setSession] = useState<{ code: string; nickname: string } | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  // Create
  const [gameName, setGameName] = useState('')
  const [hostName, setHostName] = useState('')
  const [hostPlays, setHostPlays] = useState(true)
  const [mode, setMode] = useState<GameMode>('TEAMS')
  const [playerCount, setPlayerCount] = useState(6)
  const [teamCount, setTeamCount] = useState(2)
  const [assignment, setAssignment] = useState<TeamAssignment>('RANDOM')

  const [answerSeconds, setAnswerSeconds] = useState(DEFAULT_ANSWER_SECONDS)
  const [allCategories, setAllCategories] = useState<string[]>([])
  const [excluded, setExcluded] = useState<string[]>([])
  const categories = allCategories.filter((category) => !excluded.includes(category))

  // Join
  const [joinCode, setJoinCode] = useState('')
  const [joinName, setJoinName] = useState('')

  function go(next: Screen) {
    setError(null)
    setScreen(next)
  }

  async function openCreate() {
    go('create')
    if (allCategories.length > 0) return
    try {
      setAllCategories(await fetchCategories())
    } catch {
      setError('Could not load the categories. Go back and try again.')
    }
  }

  function toggleCategory(category: string) {
    setExcluded((prev) => (prev.includes(category) ? prev.filter((c) => c !== category) : [...prev, category]))
  }

  const createProblem = (() => {
    if (!gameName.trim()) return 'Give the game a name'
    if (!hostName.trim()) return 'Enter your name'
    if (mode === 'TEAMS') {
      if (!(teamCount >= MIN_TEAMS && teamCount <= MAX_TEAMS)) return `Teams must be ${MIN_TEAMS}–${MAX_TEAMS}`
      if (!(playerCount >= teamCount && playerCount <= MAX_PLAYERS))
        return `Players must be at least the number of teams (max ${MAX_PLAYERS})`
    }
    if (categories.length === 0) return 'Choose at least one category'
    return null
  })()

  async function handleCreate(e: FormEvent) {
    e.preventDefault()
    if (createProblem) return
    setError(null)
    setBusy(true)
    try {
      const room = await createRoom({
        gameName: gameName.trim(),
        mode,
        hostPlays,
        ...(mode === 'TEAMS' ? { expectedPlayers: playerCount, teamCount, assignment } : {}),
        answerSeconds,
        categories,
      })
      setSession({ code: room.code, nickname: hostName.trim() })
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err))
    } finally {
      setBusy(false)
    }
  }

  async function handleJoin(e: FormEvent) {
    e.preventDefault()
    const code = joinCode.trim().toUpperCase()
    const nickname = joinName.trim()
    if (!code || !nickname) return
    setError(null)
    setBusy(true)
    try {
      await checkJoin(code, nickname)
      setSession({ code, nickname })
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err))
    } finally {
      setBusy(false)
    }
  }

  if (session) {
    return (
      <Lobby
        code={session.code}
        nickname={session.nickname}
        onLeave={() => {
          setSession(null)
          go('choose')
        }}
      />
    )
  }

  return (
    <main className="app-shell">
      <Title>Trivia Arena</Title>

      {screen === 'choose' && (
        <div className="landing">
          <button className="landing-option create" onClick={() => void openCreate()}>
            <span className="landing-icon" aria-hidden>
              🎤
            </span>
            <span className="landing-text">
              <strong>Create a game</strong>
              <span>Host a new game and invite players</span>
            </span>
          </button>
          <button className="landing-option join" onClick={() => go('join')}>
            <span className="landing-icon" aria-hidden>
              🎟️
            </span>
            <span className="landing-text">
              <strong>Join a game</strong>
              <span>Enter the code from your host</span>
            </span>
          </button>
        </div>
      )}

      {screen === 'create' && (
        <form className="card" onSubmit={handleCreate}>
          <h2 className="card-header">
            <span aria-hidden>📋</span> Create a game
          </h2>
          <Field id="game-name" label="Game name">
            <input
              id="game-name"
              value={gameName}
              onChange={(e) => setGameName(e.target.value)}
              placeholder="e.g. Friday quiz night"
              maxLength={MAX_GAME_NAME}
              autoFocus
            />
          </Field>
          <Field id="host-name" label="Your name">
            <input
              id="host-name"
              value={hostName}
              onChange={(e) => setHostName(e.target.value)}
              placeholder="Your name"
              maxLength={MAX_NAME}
            />
          </Field>
          <Choice
            label="Your role"
            value={hostPlays}
            onChange={setHostPlays}
            options={[
              { value: true, label: 'Host and play', hint: 'You run the game and answer questions too' },
              { value: false, label: 'Just host', hint: 'You run the game but don’t play' },
            ]}
          />
          <Choice
            label="Play as"
            value={mode}
            onChange={setMode}
            options={[
              { value: 'SINGLE', label: 'Single players', hint: 'Everyone plays for themselves' },
              { value: 'TEAMS', label: 'Teams', hint: 'Players are split into teams' },
            ]}
          />

          {mode === 'TEAMS' && (
            <>
              <div className="row field-row">
                <Field id="player-count" label={hostPlays ? 'Players (including you)' : 'Players'}>
                  <input
                    id="player-count"
                    type="number"
                    min={MIN_TEAMS}
                    max={MAX_PLAYERS}
                    value={Number.isNaN(playerCount) ? '' : playerCount}
                    onChange={(e) => setPlayerCount(e.target.valueAsNumber)}
                  />
                </Field>
                <Field id="team-count" label="Teams">
                  <input
                    id="team-count"
                    type="number"
                    min={MIN_TEAMS}
                    max={MAX_TEAMS}
                    value={Number.isNaN(teamCount) ? '' : teamCount}
                    onChange={(e) => setTeamCount(e.target.valueAsNumber)}
                  />
                </Field>
              </div>
              <Choice
                label="Team assignment"
                value={assignment}
                onChange={setAssignment}
                options={[
                  { value: 'RANDOM', label: 'Random', hint: 'Shuffled once everyone has joined' },
                  { value: 'MANUAL', label: 'I’ll assign', hint: 'You put each player on a team' },
                ]}
              />
            </>
          )}

          <Field
            id="answer-time"
            label={
              <>
                Answer time: <span className="slider-value">{formatDuration(answerSeconds)}</span>
              </>
            }
          >
            <input
              id="answer-time"
              type="range"
              min={MIN_ANSWER_SECONDS}
              max={MAX_ANSWER_SECONDS}
              step={5}
              value={answerSeconds}
              aria-valuetext={formatDuration(answerSeconds)}
              onChange={(e) => setAnswerSeconds(Number(e.target.value))}
            />
          </Field>

          {allCategories.length > 0 && (
            <fieldset className="field choice">
              <legend>
                Categories ({categories.length} of {allCategories.length})
              </legend>
              <div className="category-options">
                {allCategories.map((category) => {
                  const selected = !excluded.includes(category)
                  return (
                    <button
                      key={category}
                      type="button"
                      className={selected ? 'choice-option selected' : 'choice-option'}
                      aria-pressed={selected}
                      onClick={() => toggleCategory(category)}
                    >
                      <span aria-hidden>{categoryIcon(category)}</span>
                      {category}
                    </button>
                  )
                })}
              </div>
              <div className="row">
                <button type="button" className="link" onClick={() => setExcluded([])}>
                  Select all
                </button>
                <button type="button" className="link" onClick={() => setExcluded(allCategories)}>
                  Clear all
                </button>
              </div>
            </fieldset>
          )}

          {error && <p className="error-text">{error}</p>}
          <div className="row form-actions">
            <button type="button" className="secondary" onClick={() => go('choose')}>
              Back
            </button>
            <button type="submit" disabled={busy || createProblem !== null} title={createProblem ?? undefined}>
              Create game
            </button>
          </div>
          {createProblem && (gameName || hostName) && <p className="hint">{createProblem}</p>}
        </form>
      )}

      {screen === 'join' && (
        <form className="card" onSubmit={handleJoin}>
          <h2 className="card-header">
            <span aria-hidden>🎟️</span> Join a game
          </h2>
          <Field id="join-code" label="Game code">
            <input
              id="join-code"
              className="code-input"
              value={joinCode}
              onChange={(e) => setJoinCode(e.target.value.toUpperCase())}
              placeholder="ABCD"
              maxLength={4}
              autoComplete="off"
              autoFocus
            />
          </Field>
          <Field id="join-name" label="Your name">
            <input
              id="join-name"
              value={joinName}
              onChange={(e) => setJoinName(e.target.value)}
              placeholder="Your name"
              maxLength={MAX_NAME}
            />
          </Field>
          {error && <p className="error-text">{error}</p>}
          <div className="row form-actions">
            <button type="button" className="secondary" onClick={() => go('choose')}>
              Back
            </button>
            <button type="submit" disabled={busy || !joinCode.trim() || !joinName.trim()}>
              Join game
            </button>
          </div>
        </form>
      )}
    </main>
  )
}

export default App
