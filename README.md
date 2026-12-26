# Krikbuzz Live

A real-time cricket match centre: live ball-by-ball scores, over predictions and a leaderboard, AI-moderated fan chat, and "Ask the match".

- **App:** https://krikbuzz-live-orpin-psi.vercel.app/ 
- **API health:** https://krikbuzzlive-ou84.onrender.com/api/health

Built with React and TypeScript (Vite), Spring Boot (Java 21), PostgreSQL, Redis and Groq. See [ARCHITECTURE.md](ARCHITECTURE.md) for the design.

## Run locally

Requirements: Docker Compose and Node.js 22+. Java 21 and Maven 3.9+ are needed to run the backend tests.

Copy `.env.example` to `.env` and fill in the values. Then start the backend:

```sh
docker compose up -d --build
curl http://localhost:8080/api/health
```

Start the frontend:

```sh
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. The demo match has the id `demo`. Set `SIMULATOR_ENABLED=true` and `SIMULATOR_INTERVAL_MS=2000` for a live feed. Stop the backend with `docker compose down`.

## Deployment

The backend runs on Render (Docker, root directory `backend`, Dockerfile `app/Dockerfile`) and the frontend on Vercel (root directory `frontend`).

| Where | Variables |
|---|---|
| Render | `PORT`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`, `REDIS_URL`, `JWT_PRIVATE_KEY`, `CORS_ALLOWED_ORIGINS`, `LLM_API_URL`, `LLM_API_KEY`, `LLM_MODEL`, `LLM_MODERATION_TIMEOUT_MS`, `SIMULATOR_ENABLED`, `SIMULATOR_INTERVAL_MS`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_NAME` |
| Vercel | `VITE_API_BASE_URL` (the Render URL ending in `/api`) |

`DB_URL` is a JDBC URL ending in `?currentSchema=match_data`.

Free-tier limits: the backend sleeps when idle, the database expires after 30 days, and Redis data is not persisted.

## Tests

```sh
cd backend
mvn verify
```

Load check with 50 WebSocket clients, against the local Docker stack:

```sh
node backend/scripts/realtime-load.mjs
```

## Limitations

- Reconnecting clients send their last sequence number and receive missed balls before live ones.
- AI commentary is used for wickets only; other balls use templates.
- The 50-client target has been measured locally only, not on the live deployment.
