# Krikbuzz Live: Architecture

A real-time cricket match centre: a React client and a modular Spring Boot monolith.

```mermaid
flowchart LR
  W[React + TypeScript<br/>Vercel] -->|REST + JWT| A[Spring Boot app<br/>Render]
  A <-->|WebSocket /ws| W
  A --> P[(PostgreSQL)]
  A <-->|pub/sub, rate limits| R[(Redis)]
  A -->|chat moderation, commentary| L[Groq LLM]
```

## Backend modules

| Module | Responsibility |
|---|---|
| `app` | Wiring, security, chat, AI features, predictions and leaderboard |
| `auth-service` | Signup, login, users and the admin seed |
| `match-service` | Simulator, ball storage, scorecard and outbox |
| `realtime-service` | WebSocket hub, replay and Redis subscriber |
| `common` | Shared types and JWT keys |

The modules build into one deployable application.

## Ball delivery

1. The simulator creates a ball, using a database advisory lock to guard against duplicate simulators.
2. The ball and an outbox event are stored in PostgreSQL.
3. The outbox relay publishes unsent events, in order per match, to Redis.
4. The WebSocket hub sends each ball to the clients of that match.
5. A reconnecting client passes `since=<seq>` and receives the balls it missed.

## Data

PostgreSQL holds two schemas, both migrated by Flyway:

- `auth`: users
- `match_data`: match state, balls, outbox, predictions, chat messages and AI commentary

## Security

- Passwords are hashed with BCrypt.
- JWTs are signed with RS256, using a key from `JWT_PRIVATE_KEY`. Logout revokes the token.
- Roles are enforced on the server.
- CORS origins come from `CORS_ALLOWED_ORIGINS`.

## Chat

Each message is rate limited in Redis (5 per 10 seconds), checked against a blocklist and then by the LLM, stored, and published. If the LLM is unavailable, only the blocklist applies, so chat keeps working.

## AI features

- **Commentary:** wickets use the LLM (at most 200 calls a day); other balls use templates. LLM output is checked against the ball data before use.
- **Ask the match:** answers a set of supported question types from stored match data and refuses the rest.
- **Innings summary:** generated when an innings ends.

## Trade-offs and next steps

- A monolith is simpler and cheaper to deploy than separate services.
- Free hosting sleeps when idle and has limited CPU. The 50-client, 1-second target still needs verifying on the live deployment.
- AI commentary for every ball needs a higher LLM quota.
- Next: offline PWA scorecard and wicket notifications.
