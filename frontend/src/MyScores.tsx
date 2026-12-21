import { useState } from 'react'
import { BOARDS } from './boards'
import { isSolo, isWin, playedGames, soloRecords, totalScore, type PlayedGame } from './history'
import { useI18n } from './i18n'

function PlayedGameRow({ game }: { game: PlayedGame }) {
  const { language, t, teamLabel } = useI18n()
  const date = new Intl.DateTimeFormat(language === 'no' ? 'nb' : 'en-GB', { dateStyle: 'medium' }).format(
    new Date(game.playedAt),
  )
  const winners = new Intl.ListFormat(language, { type: 'conjunction' }).format(game.winners.map(teamLabel))
  const details = [date]
  if (isSolo(game) && game.categories) details.push(t.categoriesPlayed(game.categories))
  if (game.teamName) details.push(teamLabel(game.teamName))
  if (!isSolo(game)) {
    details.push(t.placeOf(game.place, game.competitors))
    details.push(game.winners.length === 0 ? t.noWinner : game.winners.length === 1 ? t.winner(winners) : t.tie(winners))
  }

  return (
    <li>
      <div className="your-game">
        <span>
          {game.board !== 'CLASSIC' && <span aria-hidden>{BOARDS[game.board].icon} </span>}
          {game.gameName} {isSolo(game) && <span className="chip">{t.solo}</span>}
          {isWin(game) && <span aria-hidden>🏆</span>}
        </span>
        <span className="your-game-details">{details.join(' · ')}</span>
      </div>
      <span className="score">{game.score}</span>
    </li>
  )
}

/** The games this browser has finished, and the points they add up to. */
function MyScores({ onBack }: { onBack: () => void }) {
  const { language, t } = useI18n()
  const [games] = useState(playedGames)
  const against = games.filter((game) => !isSolo(game))
  const records = soloRecords(games)

  return (
    <div className="card my-scores">
      <h2 className="card-header">
        <span aria-hidden>🏆</span> {t.myScores}
      </h2>
      {games.length === 0 ? (
        <p>{t.noScoresYet}</p>
      ) : (
        <>
          <p className="status-line">{t.yourTotal}</p>
          <p className="total-score">{totalScore(games).toLocaleString(language)}</p>
          <p className="status-line">{t.gamesAndWins(against.length, games.filter(isWin).length)}</p>
          {records.length > 0 && (
            <>
              <h3>{t.soloRecords}</h3>
              <ul className="player-list">
                {records.map(({ board, categories, score }) => (
                  <li key={`${board} ${categories}`}>
                    <div className="your-game">
                      <span>{BOARDS[board].icon} {t.boards[board].name}</span>
                      <span className="your-game-details">{t.categoriesPlayed(categories)}</span>
                    </div>
                    <span className="score">{score}</span>
                  </li>
                ))}
              </ul>
              <h3>{t.previousGames}</h3>
            </>
          )}
          <ul className="player-list">
            {games.map((game) => (
              <PlayedGameRow key={`${game.gameId} ${game.nickname}`} game={game} />
            ))}
          </ul>
          {against.length < games.length && <p className="hint">{t.soloNotCounted}</p>}
        </>
      )}
      <p className="hint">{t.scoresOnThisDevice}</p>
      <div className="row form-actions">
        <button type="button" className="secondary" onClick={onBack}>
          {t.back}
        </button>
      </div>
    </div>
  )
}

export default MyScores
