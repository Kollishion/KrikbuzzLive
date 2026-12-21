# Krikbuzz Live

The official product requirements are in [PROBLEM.md](PROBLEM.md). The backend runs as one modular Spring Boot process. Auth, match persistence, and realtime delivery stay in separate Java modules; Nginx is the public local reverse proxy.

```mermaid
flowchart LR
  Browser --> Nginx
  Nginx --> App[Spring Boot modular app]
  App --> Auth[Auth module]
  App --> Match[Match module and transactional outbox]
  App --> Realtime[WebSocket module]
  App --> Postgres[(PostgreSQL)]
  App --> Redis[(Redis pub/sub)]
  Match -->|outbox event| Redis
  Redis --> Realtime
```

## Run locally

Requirements: Docker Compose, Java 21, Maven 3.9+, and Node.js 20+ for the load check.

```sh
docker compose up --build
curl http://localhost:8080/api/health
node scripts/realtime-load.mjs
```

The simulator starts for match `demo` and emits a ball every two seconds (the maximum accepted interval is three seconds). The Node load script defaults to 50 WebSocket clients, 10 balls, and random disconnects; set `BALLS=100` for a longer run. To stop the stack, run `docker compose down`.

The public contract in PROBLEM.md remains the target: health, signup/login, match list and ball history, `/ws`, predictions, leaderboard, chat, Ask, and admin-only simulation. Internal Spring Actuator endpoints are disabled. PostgreSQL and Redis are only reachable on the Compose network.

## Runtime and memory

Compose runs one application process, PostgreSQL, Redis, and Nginx. The app container is capped at 512 MB and uses a small JVM heap/metaspace configuration. There is no Kafka, DLQ, or gateway. Each ball and outbox row commit together. The relay atomically deduplicates and publishes the ball payload to `match:<id>` through Redis, then marks the outbox row sent. Reconnect replay reads directly from the match module and PostgreSQL.

For Render, deploy the `app/Dockerfile` as one free web service and provide `DB_URL` (JDBC URL with `currentSchema=match_data`), `DB_USERNAME`, `DB_PASSWORD`, and `REDIS_URL`. Render provides TLS at its edge; do not expose PostgreSQL or Redis publicly. Free Render web services can spin down after idle, Free Postgres expires after 30 days, and Free Key Value is in-memory with 25 MB and 50 connections; those limits suit a demo, not durable production use. See [Render free plan limits](https://render.com/docs/free).

## Tests

Run the Maven reactor:

```sh
mvn verify
```

The module tests cover auth contract and roles, ball persistence and replay, simulator locking, Redis outbox publication, WebSocket reconnect ordering, and the single-app health/auth contract. The end-to-end 50-client test is `node scripts/realtime-load.mjs` and needs the Compose stack running.

## Required walkthrough topics

- Reconnects include the last sequence; the socket handler loads later persisted balls before delivering buffered live events.
- Ask and commentary must use structured match data and validate generated output before publication.
- The current load test measures 50 local clients. Performance at 100,000 fans remains an estimate: outbound bandwidth, socket memory/file descriptors, reconnect reads, chat traffic, and Redis fan-out would need measurement at that scale.
