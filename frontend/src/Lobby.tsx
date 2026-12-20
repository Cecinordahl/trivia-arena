import { useEffect, useEffectEvent, useState } from 'react'
import {
  setExpectedPlayers,
  confirmPlayers,
  shuffleTeams,
  assignTeam,
  renameTeam,
  startGame,
  playAgain,
  selectQuestion,
  submitAnswer,
  setPaused,
  skipQuestion,
  skipTurn,
  removePlayer,
} from './stomp'
import type { Client } from '@stomp/stompjs'
import type { BoardType } from './api'
import Board from './Board'
import BonusIntro from './Bonus'
import { ControllerBoard, MyScore } from './Controller'
import Ending from './Ending'
import { playedGames, saveResult, totalScore } from './history'
import HostControls from './HostControls'
import QuestionRound from './QuestionRound'
import Setup, { type SetupActions } from './Setup'
import SoundButton from './SoundButton'
import { useI18n } from './i18n'
import { Avatar, LanguageSwitch, Paused, Title } from './ui'
import { useRoom } from './useRoom'
import { useGameSounds } from './useSounds'

type LobbyProps = {
  code: string
  nickname: string
  boardType: BoardType
  onLeave: () => void
  /** The host has removed this player. */
  onRemoved: () => void
}

function Lobby({ code, nickname, boardType, onLeave, onRemoved }: LobbyProps) {
  const { language, t, teamLabel } = useI18n()
  const room = useRoom(code, nickname)
  const { roomState, view, board, question, results, wrongTeams, answeredTeams, paused, removed, clientRef } = room
  // A way out if the TV is hard to see, or went to sleep without telling the server.
  const [showAll, setShowAll] = useState(false)

  const leaveRemoved = useEffectEvent(onRemoved)
  useEffect(() => {
    if (removed) leaveRemoved()
  }, [removed])

  const me = roomState?.players.find((player) => player.nickname.toLowerCase() === nickname.toLowerCase())
  const myTeam = me?.teamName ?? null
  const hasScreen = roomState?.hasScreen ?? false
  const controller = hasScreen && !showAll
  useGameSounds(room, !hasScreen)
  const playing = view === 'board' || view === 'question' || view === 'results'
  const bonusNext = view === 'board' && (board?.bonusNext ?? false)
  const scoreboard = (view === 'results' ? results : board)?.scoreboard

  // Saved as soon as the last answer is shown, as some will leave before the podium.
  const finalScores = view === 'finished' ? board?.scoreboard : view === 'results' && results?.gameOver ? results.scoreboard : null
  const gameId = board?.gameId
  const gameName = roomState?.gameName
  const mode = roomState?.mode
  const [total, setTotal] = useState<number | null>(null)
  useEffect(() => {
    if (!finalScores || !gameId || !gameName || !mode || !myTeam) return
    saveResult({ gameId, nickname, gameName, board: boardType, mode, myTeam, scoreboard: finalScores })
    setTotal(finalScores.length > 1 ? totalScore(playedGames()) : null)
  }, [finalScores, gameId, gameName, mode, myTeam, nickname, boardType])

  function withClient(action: (client: Client) => void) {
    if (clientRef.current) action(clientRef.current)
  }

  const actions: SetupActions = {
    setExpectedPlayers: (count) => withClient((c) => setExpectedPlayers(c, code, count)),
    confirmPlayers: () => withClient((c) => confirmPlayers(c, code)),
    shuffleTeams: () => withClient((c) => shuffleTeams(c, code)),
    assignTeam: (playerId, teamNumber) => withClient((c) => assignTeam(c, code, playerId, teamNumber)),
    renameTeam: (teamNumber, name) => withClient((c) => renameTeam(c, code, teamNumber, name)),
    startGame: () => withClient((c) => startGame(c, code)),
    removePlayer: (playerId) => withClient((c) => removePlayer(c, code, playerId)),
  }

  function handleSelect(category: string, points: number) {
    if (clientRef.current) selectQuestion(clientRef.current, code, category, points)
  }

  function handleAnswer(optionIndex: number) {
    if (clientRef.current) submitAnswer(clientRef.current, code, optionIndex)
  }

  return (
    <main className="app-shell">
      <div className="game-top">
        {!hasScreen && <SoundButton />}
        <LanguageSwitch />
      </div>
      <Title>{roomState?.gameName ?? 'Trivia Arena'}</Title>
      {myTeam && view !== 'lobby' && (
        <p className="playing-as">
          <Avatar name={teamLabel(myTeam)} size="sm" /> {t.playingAs} <strong>{teamLabel(myTeam)}</strong>
        </p>
      )}

      {view === 'lobby' &&
        (roomState && (roomState.stage === 'WAITING' || roomState.stage === 'TEAMS') ? (
          <Setup state={roomState} me={me} actions={actions} />
        ) : (
          <div className="card">
            <p>{t.connecting}</p>
          </div>
        ))}

      {paused && <Paused />}

      {bonusNext && !paused && <BonusIntro />}

      {view === 'board' && board && !bonusNext && !paused && (
        <div className="card">
          {controller ? (
            <ControllerBoard board={board} myTeam={myTeam} onSelect={handleSelect} />
          ) : (
            <Board board={board} myTeam={myTeam} onSelect={handleSelect} />
          )}
        </div>
      )}

      {(view === 'question' || view === 'results') && question && !paused && (
        <div className="card">
          <QuestionRound
            question={question}
            results={view === 'results' ? results : null}
            myTeam={myTeam}
            answeredWrong={myTeam !== null && wrongTeams.includes(myTeam)}
            answeredBonus={myTeam !== null && answeredTeams.includes(myTeam)}
            controller={controller}
            sound={!hasScreen}
            onAnswer={handleAnswer}
          />
        </div>
      )}

      {playing && controller && myTeam && scoreboard && <MyScore scoreboard={scoreboard} myTeam={myTeam} />}

      {view === 'finished' && board && (
        <Ending
          scoreboard={board.scoreboard}
          isHost={me?.isHost ?? false}
          onPlayAgain={() => withClient((c) => playAgain(c, code))}
        />
      )}

      {view === 'finished' && total !== null && (
        <div className="card new-total">
          <span>{t.yourTotal}</span>
          <strong className="score">{total.toLocaleString(language)}</strong>
        </div>
      )}

      {me?.isHost && roomState && view !== 'lobby' && (
        <HostControls
          players={roomState.players}
          pickingTeam={view === 'board' && !bonusNext ? (board?.pickingTeam ?? null) : null}
          questionOpen={view === 'question' || bonusNext}
          paused={paused}
          onPause={(next) => withClient((c) => setPaused(c, code, next))}
          onSkipTurn={(team) => withClient((c) => skipTurn(c, code, team))}
          onSkipQuestion={() => withClient((c) => skipQuestion(c, code))}
          onRemove={actions.removePlayer}
        />
      )}

      {playing && hasScreen && (
        <p className="center">
          <button className="link" onClick={() => setShowAll(!showAll)}>
            {showAll ? t.useAsController : t.showAllHere}
          </button>
        </p>
      )}

      <button className="danger" onClick={onLeave}>
        {t.leave}
      </button>
    </main>
  )
}

export default Lobby
