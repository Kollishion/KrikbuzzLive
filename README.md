# Krikbuzz Live

Krikbuzz Live is a real-time cricket match centre. The repository is being built in numbered phases from `SPEC.md`; Phase 2 is complete and Phase 3 is underway.

## Architecture and current phase

```mermaid
flowchart LR
  Browser --> Nginx
  Nginx --> Gateway
  Browser --> Nginx[Nginx WebSocket route]
  Nginx --> Realtime[Realtime instance 1]
  Nginx --> Realtime2[Realtime instance 2]
  Gateway --> Auth[Auth service]
  Auth --> AuthDB[(PostgreSQL auth schema)]
  Gateway --> Match[Match service]
  Match --> MatchDB[(PostgreSQL match_data schema)]
  Match --> Kafka[(Redpanda / Kafka)]
  Kafka --> Realtime
  Kafka --> Realtime2
  Realtime --> Redis[(Redis pub/sub)]
  Realtime2 --> Redis
```

Phase 2 adds the match service, isolated PostgreSQL schema and role, persisted demo match, balls history API, and scheduled simulator. Each delivery and score snapshot is persisted in one transaction. The simulator uses a PostgreSQL advisory lock and persists progress across restarts. Phase 3 adds a transactional match outbox and ordered Kafka publication. A relay locks the earliest unsent event for a match, waits for Kafka acknowledgement, and only then marks the row sent. Kafka events have a stable `eventId` (`matchId:seq`) for downstream idempotency. The realtime service configures three blocking retries, directs invalid events straight to `match.events.v1.DLT`, exposes a dead letter counter, and has an admin-only internal replay endpoint. Its shared Kafka consumer group publishes events to Redis channels; both realtime instances subscribe to Redis and fan out to their own sockets. One atomic Redis script deduplicates and publishes each event. WebSocket sessions register before replay, recover sequence gaps from match history, and poll once per second for a missed final ball. Each client has a 128-message serialized queue and is disconnected when it falls behind. The server sends 20-second pings and disconnects sessions that miss pong for 60 seconds. `scripts/realtime-client.mjs` reconnects with jittered exponential backoff and its last ball sequence. Clients without `since` get the latest 100 balls; `since=0` gets all history.

## Run locally

Requirements: Docker Compose, Java 21, and Maven 3.9 or later. Copy `.env.example` to `.env` and change the local passwords, then run:

```sh
docker compose up --build
```

After the stack is running, check two-instance realtime fan-out with the default 50 clients and 10 balls:

```sh
node scripts/realtime-load.mjs
```

Set `WS_URL`, `HTTP_BASE`, `CLIENTS`, `BALLS`, or `TIMEOUT_MS` to override the defaults. The script injects random disconnects and fails on duplicate, missing, or out-of-order balls and fan-out taking over one second.

The gateway listens at `http://localhost:8080`. Check it with:

```sh
curl http://localhost:8080/api/health
# {"status":"ok"}
```

Auth requests go through the gateway:

```sh
curl -X POST http://localhost:8080/api/auth/signup \
  -H 'Content-Type: application/json' \
  -d '{"email":"fan@example.com","password":"change-this-password","name":"Cricket Fan"}'

curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"fan@example.com","password":"change-this-password"}'
```

Both return `{"token":"...","user":{"id":"...","email":"...","name":"...","role":"fan"}}`. Signup ignores any role supplied by the caller. The current local setup generates an in-memory RSA signing key when auth starts and serves its public JWK to the gateway. Restarting auth invalidates tokens; production deployment must provide stable protected signing-key configuration before Phase 8.

Admin simulator control example (use a token whose user role is `admin`):

```sh
curl -X POST http://localhost:8080/api/matches/demo/simulate \
  -H 'Authorization: Bearer <admin-token>' -H 'Content-Type: application/json' \
  -d '{"action":"NEXT_BALL"}'
```

To seed the optional admin account, set `ADMIN_EMAIL` and `ADMIN_PASSWORD` in `.env` (and optionally `ADMIN_NAME`) before starting Compose. The seed only creates the account when that normalized email is absent.

For a host Maven build, run `mvn verify`. The auth contract tests use an H2 database in PostgreSQL compatibility mode; the Compose runtime uses PostgreSQL. The service database role and `auth` schema are initialized separately from the application migration.

## Environment variables

| Variable | Purpose | Local Compose default |
| --- | --- | --- |
| `POSTGRES_PASSWORD` | PostgreSQL bootstrap role password | `local_postgres_password` |
| `AUTH_DB_PASSWORD` | Auth service database role password | `local_auth_password` |
| `MATCH_DB_PASSWORD` | Match service database role password | `local_match_password` |
| `GATEWAY_PORT` | Published gateway port | `8080` |
| `SIMULATOR_ENABLED` | Start the match simulator in Compose | `true` |
| `SIMULATOR_INTERVAL_MS` | Delay between generated deliveries (maximum 3000) | `2000` |

These defaults are for local development only. `.env` is ignored by Git.

## Phase 0 decisions

The following choices resolve the ambiguities identified in the Phase 0 plan:

- Repository is a Maven multi-module project with one module per specified service and a limited `common` module. Each service owns its own schema and database role; service reads use internal REST and event flow uses Kafka.
- Kafka lifecycle ordering will use one ordered match-event stream keyed by `matchId`, with a `kind` discriminator for balls and lifecycle events. Public ball payloads remain unchanged. This resolves ball/over-event ordering; Phase 3 will document and implement the exact topic mapping.
- A `cycle` is one complete simulator replay of the demo match. It increments after a match finishes; ball `seq` continues increasing. Match completion is 10 wickets, 20 completed overs, or a successful chase. There are no super overs in the demo rules.
- Delivery `ball` counts every delivery attempt in an over, including wides and no-balls; `over` is one-based. Overs shown in score snapshots count legal balls only. First-innings target is null; second-innings target is first-innings runs plus one.
- Extras use `none`, `wide`, `no_ball`, `bye`, and `leg_bye`. Wicket kinds are `bowled`, `caught`, `lbw`, `run_out`, `stumped`, and `hit_wicket`; wicket dismissal may accompany a no-ball only for run out. Wides may be stumped or run out. The simulator generates legal combinations and score rebuild logic treats extras independently from batter runs.
- The demo match and roster are seeded through versioned local seed data in the match phase; no public match-creation endpoint is added. The current Phase 1 does not yet include this seed.
- Simulator starts automatically, persists match progress, and pauses at a completed match for a short configured interval before beginning the next cycle. Admin simulate controls resume/pause/one-delivery step; only one instance holds the per-match PostgreSQL advisory lock.
- Prediction scoring awards 10 for an exact bucket and 3 for either adjacent bucket; `0-5` and `11+` are not adjacent. Leaderboard ties break by earlier time reaching the current score, then ascending stable user ID.
- PostgreSQL is authoritative for predictions and leaderboard totals; Redis sorted sets are rebuildable projections. Scorecard rows are aggregate snapshots validated against a pure replay from stored balls; player statistics remain derivable from balls unless a later query requirement justifies normalized aggregates.
- WebSocket connections without `since` receive the most recent 100 balls. `since=0` receives all persisted balls. Internal REST uses a short-lived service JWT; user identity and roles are forwarded as verified claims for user-specific authorization.
- Error codes are stable machine-readable identifiers, with validation errors using `validation_error`, duplicate email/prediction using conflict codes, and rate limit using `rate_limited`. Status codes and error envelope remain the public contract.
- Nginx sits before the gateway. Public `/api/*` goes to the gateway; `/ws` is routed with upgrade headers to two realtime instances. Nginx is introduced for WebSocket routing in Phase 3; TLS is added in Phase 8. Prometheus and Grafana are deployed in Phase 8 after metrics are exposed by services.
- Playwright browser flows are added in Phase 7 for signup, live score, reconnect, prediction, chat, and Ask. Kubernetes and Terraform are excluded until all core phases pass.

## Planned service boundaries

| Module | Ownership |
| --- | --- |
| `gateway` | Routing, CORS, JWT verification, public health |
| `auth-service` | Users, roles, signup, login |
| `match-service` | Matches, balls, scorecard, simulator, outbox |
| `realtime-service` | WebSocket hub, chat, moderation |
| `game-service` | Predictions, scoring, leaderboard |
| `ai-service` | Commentary, Ask the match, innings summary |
| `common` | Event DTOs, JWT verification helpers, error format only |

## Phase status

- [x] Phase 0 plan approved; decisions recorded above.
- [x] Phase 1 skeleton implemented.
- [x] Phase 2 match persistence, balls API, simulator and scorecard replay checks.
- [ ] Phase 3 in progress; see [PHASE3.md](PHASE3.md) for the approved checklist and plan.
- [ ] Phases 4-9 pending approval and completion.

Phase 1 verification on 2026-12-21: `mvn -B verify` passed on the installed JDK 25 while compiling with `--release 21`. Auth contract tests: 2 passed; gateway health test: 1 passed. `docker-compose config -q` passed. The live gateway-to-auth smoke test could not run because the Docker Desktop engine pipe was unavailable in this environment. Run `docker-compose up --build` on a host with Docker running to verify the full Compose path.


Phase 2 verification on 2026-12-21: `mvn verify` passed on the installed JDK 25 with Java 21 release compilation. Match tests cover wickets, innings/cycle transitions, monotonically increasing sequence, role restricted simulator controls, exclusive simulator lock acquisition, and scorecard rebuild grouped across innings and cycles.

Phase 3 step 1 tests: match module `mvn -pl match-service -am test` passed, including ordered relay, ack-before-sent, crash-window retry identity, and concurrent relay exclusion. Phase 3 step 2 tests: realtime module `mvn -pl realtime-service -am test` passed, including direct DLT routing, three retries for a transient failure, DLT headers, metric increment, admin-only replay, and replaying a selected DLT offset. Step 3 tests passed for Kafka payload validation, Redis channel selection, stable event sequence, and atomic deduplication plus publication. Step 4 tests passed for reconnect history, duplicate suppression, gap recovery, the 100-ball recent window, and client reconnect cursor behavior (`node --test scripts/realtime-client.test.mjs`). Step 5 tests passed for reconnect replay concurrent with a live event and load-script syntax. The 50-client run is pending the Nginx route in Step 6.

Phase 3 Step 6: `docker-compose config -q` passed and root `mvn verify` passed. `docker-compose up --build -d` could not start because Docker Desktop's `dockerDesktopLinuxEngine` pipe was unavailable. Nginx syntax and the 50-client load script therefore remain unverified in this environment; run `docker-compose up --build -d`, then `node scripts/realtime-load.mjs` on a host with Docker Desktop running. Phase 3's load gate is still outstanding.

