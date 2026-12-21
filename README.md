# Trivia Arena

A Jeopardy-style, real-time multiplayer trivia game. A host runs the game from a shared board; teams join a room, buzz in on questions from a classic, Christmas or year board, and can steal points on missed answers.

## How it works

- **Host** creates a room, choosing the answer time and which categories to include, then organizes players into teams, and starts the game from a lobby.
- **Board** shows the chosen categories x 5 point values (100–500). Players or teams take turns picking a question, one each, whoever won the last one.
- **Question round** reveals a multiple-choice question with a countdown timer.
- **Fun facts** — when a question is over, the answer comes with a short fact. Every question has one in its `fact` field, in both languages.
- **Scoring** — a correct answer awards the team points; a wrong or missed answer opens a steal opportunity for the other team.
- **Boards** — the host picks the classic board, the Christmas board or the year 2026 (what happened that year, for New Year's Eve). Each has its own categories. A square can have several questions; one is picked at random, and "Play again" avoids the ones already played.
- **A new year** — add `2027.json` and `bonus-2027.json` with category names ending in the year ("World 2027"), a `YEAR_2027` in `Board.java` and `api.ts`, its icon in `boards.ts` and its name in `i18n.ts`. New kinds of categories also need an icon in `ui.tsx` and a translation.
- **Joining** — the lobby shows a code, a QR code and a link. The link opens the join page with the code filled in.
- **TV view** — the host's lobby has a "Show on TV" link, or choose "Show on TV" on the front page and enter the code. The TV shows the QR code, board, questions and scores without being a player, and phones become controllers while it is connected.
- **Sounds** — made in code in `frontend/src/sounds.ts`. They play on the TV when one is connected, otherwise on each player's device, and can be muted. With the frontend dev server running, `/sounds.html` plays each one.
- **Double points** — one hidden square per game, or two with six or more categories, is worth double to whoever picks it. A steal gives the normal points, and it is never a 500.
- **Bonus question** — when the board is empty, everyone answers one last question at the same time. Everyone who gets it right wins 300 points, and a wrong answer costs nothing. The questions are in the `bonus-*.json` files.
- **Host controls** — during the game the host can pause, skip a question (the answer is shown, nobody gets points), skip a turn and remove players. Removed players can come back only while joining is open.
- **Ending** — a podium shows the winners, and the host can play again with the same players and settings.
- **Solo** — "Play solo" on the front page goes straight to the board, with three random categories suggested. Records are kept per board and number of categories.
- **My scores** — the front page shows each player their finished games and a personal total. Team members get the whole team's score, and games played alone don't count towards the total. Saved in the browser only, by `frontend/src/history.ts`.
- **Coming back** — the browser remembers its games: a refresh returns to the game, and unfinished games are listed on the front page. Games are kept in memory, so they disappear when the server restarts.
- **Language** — each player picks Norwegian or English on their own device, so one game can mix both. Questions live in `backend/src/main/resources/questions/`; interface text is in `frontend/src/i18n.ts`.
- State (rooms, teams, board, scores) is pushed to all connected clients in real time over WebSocket/STOMP.

Ideas for later are in [BACKLOG.md](BACKLOG.md).

## Stack

- **Backend** — Java 25, Spring Boot 3 (Web + WebSocket), Gradle
- **Frontend** — React 19, TypeScript, Vite, `@stomp/stompjs`
- **Deploy** — single Docker image (frontend built and served as static assets from the Spring Boot backend), configured for Render via `render.yaml`

## Running locally

### Backend

```bash
cd backend
./gradlew bootRun
```

Runs on `http://localhost:8080`.

### Frontend

```bash
cd frontend
npm install
npm run dev
```

Runs on Vite's dev server and connects to the backend over WebSocket at `localhost:8080`.

## Running with Docker

```bash
docker build -t trivia-arena .
docker run -p 8080:8080 trivia-arena
```

This builds the frontend, copies it into the Spring Boot backend's static resources, and serves everything from a single JAR on port 8080.

## Configuration

| Env var | Purpose | Default |
|---|---|---|
| `PORT` | Server port | `8080` |
| `APP_ALLOWED_ORIGIN_PATTERNS` | Allowed CORS/WebSocket origin patterns | `http://localhost:*` |

## License

All rights reserved — see [LICENSE](LICENSE). Source is viewable for portfolio purposes only; no permission is granted to copy, modify, or distribute it.
