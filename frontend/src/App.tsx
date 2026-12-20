import { useEffect, useLayoutEffect, useState, type FormEvent, type ReactNode } from 'react'
import { ApiError, checkJoin, createRoom, fetchCategories, fetchScreen, type BoardType, type GameMode, type TeamAssignment } from './api'
import { useI18n, type ErrorCode } from './i18n'
import { linkedCode, linkedTvCode, setTvAddress, tidyAddress } from './joinLink'
import Lobby from './Lobby'
import { currentGame, enterGame, forgetGame, leaveGame, savedGames, type SavedGame } from './savedGames'
import MyScores from './MyScores'
import Tv from './Tv'
import { categoryIcon, LanguageSwitch, Title } from './ui'
import YourGames from './YourGames'

type Screen = 'choose' | 'create' | 'join' | 'tv' | 'scores'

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

function toErrorCode(err: unknown): ErrorCode {
  const code = err instanceof ApiError ? err.code : undefined
  return code === 'NOT_FOUND' || code === 'INVALID_NAME' || code === 'NAME_TAKEN' || code === 'LOCKED' ? code : 'UNKNOWN'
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

/** The game to go back to after a refresh, unless the page was opened to join another one. */
function gameToResume(): SavedGame | null {
  if (linkedTvCode()) return null
  const game = currentGame()
  const code = linkedCode()
  return code && code !== game?.code ? null : game
}

function App() {
  const { t, categoryName } = useI18n()
  const [screen, setScreen] = useState<Screen>(() => (linkedTvCode() ? 'tv' : linkedCode() ? 'join' : 'choose'))
  const [session, setSession] = useState<SavedGame | null>(null)
  // The game that was open in this tab before a refresh, while we check that it still exists.
  const [resuming, setResuming] = useState(gameToResume)
  // The game this page shows as a shared screen.
  const [tv, setTv] = useState<{ code: string; board: BoardType } | null>(null)
  const [error, setError] = useState<ErrorCode | null>(null)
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
  const [boards, setBoards] = useState<Record<BoardType, string[]> | null>(null)
  const [boardType, setBoardType] = useState<BoardType>('CLASSIC')
  const [excluded, setExcluded] = useState<string[]>([])
  const allCategories = boards?.[boardType] ?? []
  const categories = allCategories.filter((category) => !excluded.includes(category))

  // Join
  const [joinCode, setJoinCode] = useState(() => linkedTvCode() ?? linkedCode() ?? '')
  const [joinName, setJoinName] = useState(
    () => savedGames().find((game) => game.code === linkedCode())?.nickname ?? '',
  )

  useEffect(() => {
    tidyAddress()
    const tvCode = linkedTvCode()
    if (tvCode) void openTv(tvCode)
  }, [])

  // The colors follow the board: the game's own, or the one being chosen on the create page.
  const theme = (tv ?? session ?? resuming)?.board ?? (screen === 'create' ? boardType : 'CLASSIC')
  useLayoutEffect(() => {
    document.documentElement.dataset.theme = theme.toLowerCase()
  }, [theme])

  useEffect(() => {
    if (!resuming) return
    let active = true
    checkJoin(resuming.code, resuming.nickname)
      .then(() => {
        if (active) setSession(resuming)
      })
      .catch((err: unknown) => {
        if (!active) return
        leaveGame()
        if (err instanceof ApiError && err.code) forgetGame(resuming)
      })
      .finally(() => {
        if (active) setResuming(null)
      })
    return () => {
      active = false
    }
  }, [resuming])

  function enter(game: SavedGame) {
    enterGame(game)
    setSession(game)
  }

  function go(next: Screen) {
    setError(null)
    setScreen(next)
  }

  async function openCreate() {
    go('create')
    if (boards) return
    try {
      setBoards(await fetchCategories())
    } catch {
      setError('CATEGORIES')
    }
  }

  function toggleCategory(category: string) {
    setExcluded((prev) => (prev.includes(category) ? prev.filter((c) => c !== category) : [...prev, category]))
  }

  const createProblem = (() => {
    if (!gameName.trim()) return t.needGameName
    if (!hostName.trim()) return t.needYourName
    if (mode === 'TEAMS') {
      if (!(teamCount >= MIN_TEAMS && teamCount <= MAX_TEAMS)) return t.teamRange(MIN_TEAMS, MAX_TEAMS)
      if (!(playerCount >= teamCount && playerCount <= MAX_PLAYERS))
        return t.playerRange(MAX_PLAYERS)
    }
    if (categories.length === 0) return t.needCategory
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
        board: boardType,
        categories,
      })
      enter({ code: room.code, nickname: hostName.trim(), board: boardType })
    } catch (err) {
      setError(toErrorCode(err))
    } finally {
      setBusy(false)
    }
  }

  async function join(code: string, nickname: string) {
    setError(null)
    setBusy(true)
    try {
      const { board } = await checkJoin(code, nickname)
      enter({ code, nickname, board })
    } catch (err) {
      setError(toErrorCode(err))
    } finally {
      setBusy(false)
    }
  }

  function handleJoin(e: FormEvent) {
    e.preventDefault()
    const code = joinCode.trim().toUpperCase()
    const nickname = joinName.trim()
    if (code && nickname) void join(code, nickname)
  }

  async function openTv(code: string) {
    setError(null)
    setBusy(true)
    try {
      const { board } = await fetchScreen(code)
      setTvAddress(code)
      setTv({ code, board })
    } catch (err) {
      setError(toErrorCode(err))
    } finally {
      setBusy(false)
    }
  }

  function closeTv() {
    setTvAddress(null)
    setTv(null)
    setJoinCode('')
    go('choose')
  }

  if (tv) return <Tv code={tv.code} onLeave={closeTv} />

  if (session) {
    return (
      <Lobby
        code={session.code}
        nickname={session.nickname}
        boardType={session.board}
        onLeave={() => {
          leaveGame()
          setSession(null)
          go('choose')
        }}
        onRemoved={() => {
          leaveGame()
          forgetGame(session)
          setSession(null)
          go('choose')
          setError('REMOVED')
        }}
      />
    )
  }

  return (
    <main className="app-shell">
      <LanguageSwitch />
      <Title>Trivia Arena</Title>

      {resuming && (
        <div className="card">
          <p>{t.connecting}</p>
        </div>
      )}

      {screen === 'choose' && !resuming && (
        <div className="landing">
          <YourGames disabled={busy} onEnter={(game) => void join(game.code, game.nickname)} />
          {error && <p className="error-text">{t.errors[error]}</p>}
          <button className="landing-option create" onClick={() => void openCreate()}>
            <span className="landing-icon" aria-hidden>
              🎤
            </span>
            <span className="landing-text">
              <strong>{t.createGame}</strong>
              <span>{t.createGameHint}</span>
            </span>
          </button>
          <button className="landing-option join" onClick={() => go('join')}>
            <span className="landing-icon" aria-hidden>
              🎟️
            </span>
            <span className="landing-text">
              <strong>{t.joinGame}</strong>
              <span>{t.joinGameHint}</span>
            </span>
          </button>
          <button className="landing-option tv-option" onClick={() => go('tv')}>
            <span className="landing-icon" aria-hidden>
              📺
            </span>
            <span className="landing-text">
              <strong>{t.showOnTv}</strong>
              <span>{t.showOnTvHint}</span>
            </span>
          </button>
          <button className="landing-option scores-option" onClick={() => go('scores')}>
            <span className="landing-icon" aria-hidden>
              🏆
            </span>
            <span className="landing-text">
              <strong>{t.myScores}</strong>
              <span>{t.myScoresHint}</span>
            </span>
          </button>
        </div>
      )}

      {screen === 'scores' && <MyScores onBack={() => go('choose')} />}

      {screen === 'create' && (
        <form className="card" onSubmit={handleCreate}>
          <h2 className="card-header">
            <span aria-hidden>📋</span> {t.createGame}
          </h2>
          <Field id="game-name" label={t.gameName}>
            <input
              id="game-name"
              value={gameName}
              onChange={(e) => setGameName(e.target.value)}
              placeholder={t.gameNamePlaceholder}
              maxLength={MAX_GAME_NAME}
              autoFocus
            />
          </Field>
          <Field id="host-name" label={t.yourName}>
            <input
              id="host-name"
              value={hostName}
              onChange={(e) => setHostName(e.target.value)}
              placeholder={t.yourName}
              maxLength={MAX_NAME}
            />
          </Field>
          <Choice
            label={t.yourRole}
            value={hostPlays}
            onChange={setHostPlays}
            options={[
              { value: true, label: t.hostAndPlay, hint: t.hostAndPlayHint },
              { value: false, label: t.justHost, hint: t.justHostHint },
            ]}
          />
          <Choice
            label={t.playAs}
            value={mode}
            onChange={setMode}
            options={[
              { value: 'SINGLE', label: t.singlePlayers, hint: t.singlePlayersHint },
              { value: 'TEAMS', label: t.teams, hint: t.teamsHint },
            ]}
          />

          {mode === 'TEAMS' && (
            <>
              <div className="row field-row">
                <Field id="player-count" label={hostPlays ? t.playersIncludingYou : t.players}>
                  <input
                    id="player-count"
                    type="number"
                    min={MIN_TEAMS}
                    max={MAX_PLAYERS}
                    value={Number.isNaN(playerCount) ? '' : playerCount}
                    onChange={(e) => setPlayerCount(e.target.valueAsNumber)}
                  />
                </Field>
                <Field id="team-count" label={t.teams}>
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
                label={t.teamAssignment}
                value={assignment}
                onChange={setAssignment}
                options={[
                  { value: 'RANDOM', label: t.random, hint: t.randomHint },
                  { value: 'MANUAL', label: t.manual, hint: t.manualHint },
                ]}
              />
            </>
          )}

          <Field
            id="answer-time"
            label={
              <>
                {t.answerTime} <span className="slider-value">{formatDuration(answerSeconds)}</span>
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

          <Choice
            label={t.board}
            value={boardType}
            onChange={setBoardType}
            options={[
              { value: 'CLASSIC', label: `🎯 ${t.classicBoard}`, hint: t.classicBoardHint },
              { value: 'CHRISTMAS', label: `🎄 ${t.christmasBoard}`, hint: t.christmasBoardHint },
            ]}
          />

          {allCategories.length > 0 && (
            <fieldset className="field choice">
              <legend>
                {t.categoryCount(categories.length, allCategories.length)}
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
                      {categoryName(category)}
                    </button>
                  )
                })}
              </div>
              <div className="row">
                <button type="button" className="link" onClick={() => setExcluded([])}>
                  {t.selectAll}
                </button>
                <button type="button" className="link" onClick={() => setExcluded(allCategories)}>
                  {t.clearAll}
                </button>
              </div>
            </fieldset>
          )}

          {error && <p className="error-text">{t.errors[error]}</p>}
          <div className="row form-actions">
            <button type="button" className="secondary" onClick={() => go('choose')}>
              {t.back}
            </button>
            <button type="submit" disabled={busy || createProblem !== null} title={createProblem ?? undefined}>
              {t.createSubmit}
            </button>
          </div>
          {createProblem && (gameName || hostName) && <p className="hint">{createProblem}</p>}
        </form>
      )}

      {screen === 'join' && !resuming && (
        <form className="card" onSubmit={handleJoin}>
          <h2 className="card-header">
            <span aria-hidden>🎟️</span> {t.joinGame}
          </h2>
          <Field id="join-code" label={t.gameCode}>
            <input
              id="join-code"
              className="code-input"
              value={joinCode}
              onChange={(e) => setJoinCode(e.target.value.toUpperCase())}
              placeholder="ABCD"
              maxLength={4}
              autoComplete="off"
              autoFocus={!joinCode}
            />
          </Field>
          <Field id="join-name" label={t.yourName}>
            <input
              id="join-name"
              value={joinName}
              onChange={(e) => setJoinName(e.target.value)}
              placeholder={t.yourName}
              maxLength={MAX_NAME}
              autoFocus={joinCode !== ''}
            />
          </Field>
          {error && <p className="error-text">{t.errors[error]}</p>}
          <div className="row form-actions">
            <button type="button" className="secondary" onClick={() => go('choose')}>
              {t.back}
            </button>
            <button type="submit" disabled={busy || !joinCode.trim() || !joinName.trim()}>
              {t.joinSubmit}
            </button>
          </div>
        </form>
      )}

      {screen === 'tv' && (
        <form
          className="card"
          onSubmit={(e) => {
            e.preventDefault()
            void openTv(joinCode.trim())
          }}
        >
          <h2 className="card-header">
            <span aria-hidden>📺</span> {t.showOnTv}
          </h2>
          <Field id="tv-code" label={t.gameCode}>
            <input
              id="tv-code"
              className="code-input"
              value={joinCode}
              onChange={(e) => setJoinCode(e.target.value.toUpperCase())}
              placeholder="ABCD"
              maxLength={4}
              autoComplete="off"
              autoFocus
            />
          </Field>
          {error && <p className="error-text">{t.errors[error]}</p>}
          <div className="row form-actions">
            <button type="button" className="secondary" onClick={closeTv}>
              {t.back}
            </button>
            <button type="submit" disabled={busy || !joinCode.trim()}>
              {t.showOnTvSubmit}
            </button>
          </div>
        </form>
      )}
    </main>
  )
}

export default App
