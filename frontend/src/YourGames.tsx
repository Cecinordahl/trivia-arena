import { useEffect, useState } from 'react'
import { ApiError, checkJoin, type JoinInfo } from './api'
import { BOARDS } from './boards'
import { useI18n } from './i18n'
import { forgetGame, savedGames, type SavedGame } from './savedGames'

type OpenGame = SavedGame & JoinInfo

/** Null if the game is over or can't be entered any more. A finished game stays saved, as the host can play again. */
async function lookUp(game: SavedGame): Promise<OpenGame | null> {
  try {
    const info = await checkJoin(game.code, game.nickname)
    return info.stage === 'FINISHED' ? null : { ...game, ...info }
  } catch (err) {
    // Without a reason from the server it may just be unreachable, so keep the game for next time.
    if (err instanceof ApiError && err.code) forgetGame(game)
    return null
  }
}

/** The unfinished games this browser has created or joined. */
function YourGames({ disabled, onEnter }: { disabled: boolean; onEnter: (game: SavedGame) => void }) {
  const { t } = useI18n()
  const [games, setGames] = useState<OpenGame[]>([])

  useEffect(() => {
    let active = true
    void Promise.all(savedGames().map(lookUp)).then((found) => {
      if (active) setGames(found.filter((game) => game !== null))
    })
    return () => {
      active = false
    }
  }, [])

  if (games.length === 0) return null

  return (
    <section className="card your-games">
      <h2>{t.yourGames}</h2>
      <ul className="player-list">
        {games.map((game) => (
          <li key={`${game.code} ${game.nickname}`}>
            <div className="your-game">
              <span>
                {game.board !== 'CLASSIC' && <span aria-hidden>{BOARDS[game.board].icon} </span>}
                {game.gameName} {game.isHost && <span className="chip host">{t.host}</span>}
              </span>
              <span className="your-game-details">
                {t.stages[game.stage]} · {game.code} · {game.nickname}
              </span>
            </div>
            <button disabled={disabled} aria-label={`${t.openGame}: ${game.gameName}`} onClick={() => onEnter(game)}>
              {t.openGame}
            </button>
          </li>
        ))}
      </ul>
    </section>
  )
}

export default YourGames
