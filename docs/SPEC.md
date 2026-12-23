1. Role and working rules
You are a senior full-stack engineer building Krikbuzz Live, a real-time cricket match centre. It is graded by automated contract tests against a live deployment, a 50-client realtime test and a human code walkthrough.
•	Work one phase at a time (section 14). After each phase run all tests, show the results, list what is incomplete and stop for my approval.
•	The public contract (section 4) is fixed. Never rename paths or fields.
•	Make small commits with conventional messages (feat:, fix:, test:, docs:). Never squash everything into one.
•	No stubs, TODOs or fake data presented as finished work. Never commit secrets; keep .env.example current.
•	Verify library versions and APIs against what actually resolves in the build. If something in this spec is wrong or contradictory, say so before coding around it.
•	Create AGENTS.md holding these rules, build commands and conventions.
2. Stack
•	Backend: Java 21, Spring Boot 3.x or newer stable, Maven multi-module, Spring Security, Spring Data JPA, Flyway, Spring Kafka.
•	Gateway: Spring Cloud Gateway (HTTP and WebSocket routing).
•	Data: one PostgreSQL instance with a separate schema and DB user per service. No cross-schema queries.
•	Messaging: Kafka API (Redpanda is acceptable to save memory). Redis for pub/sub, leaderboard, rate limits and prediction locks.
•	Frontend: React, TypeScript (strict), Vite, Tailwind, TanStack Query, React Router.
•	LLM: provider interface with Groq and Gemini adapters, chosen by env var, plus a deterministic fake for tests.
•	Tests: JUnit 5, Testcontainers, Vitest, a k6 or Node realtime load script.
•	Run: Docker Compose for everything, one command.
3. Services
Keep to these. Do not add more.
Service	Owns
gateway	routing, CORS, JWT check, GET /api/health
auth-service	users, roles, signup, login
match-service	matches, balls, scorecard, simulator, outbox
realtime-service	WebSocket hub, chat, moderation
game-service	predictions, scoring, leaderboard
ai-service	commentary, Ask the match, innings summary
A shared common module holds only event DTOs, JWT verification and the error format. Service-to-service reads use internal REST that the gateway never exposes, protected by a service token. Do not add webhooks: all services are ours, so Kafka and internal REST cover it.
4. Public contract
GET  /api/health                      -> {"status":"ok"}
POST /api/auth/signup {email,password,name} -> {"token","user"}
POST /api/auth/login  {email,password}      -> {"token","user"}
GET  /api/matches
GET  /api/matches/:id/balls?since=<seq>     -> {"balls":[...]}
WS   /ws?matchId=<id>&since=<seq>
POST /api/matches/:id/predictions {innings,over,bucket}
GET  /api/matches/:id/leaderboard
POST /api/matches/:id/chat {text}
POST /api/matches/:id/ask  {question}       -> {"answer":"..."}
POST /api/matches/:id/simulate              (admin only)
•	Bearer token auth. The demo match id is the string demo.
•	bucket is exactly "0-5", "6-10" or "11+".
•	Every ball on the socket has "type":"ball" and an integer "seq", strictly increasing per match.
•	Anonymous users may read matches, balls, leaderboard and the WebSocket. Writing needs a token. simulate needs role admin.
•	Errors: {"error":{"code","message"}} with 400, 401, 403, 404, 409 (duplicate or locked prediction), 422 (abusive chat), 429 (rate limit).
5. Auth and roles (M1)
•	BCrypt passwords, unique lower-cased email, input validation.
•	Short-lived JWT signed with RS256; other services hold only the public key.
•	Signup always creates fan and ignores any role in the body. Seed one admin from env vars.
•	Enforce roles inside each service, not only at the gateway.
6. Match engine and simulator (M2)
Ball event fields: type, matchId, cycle, seq, innings, over, ball, legal, striker, nonStriker, bowler, runsOffBat, extras {type, runs}, totalRuns, wicket {kind, playerOut, fielder} or null, score {runs, wickets, overs, runRate, target}, createdAt.
•	T20 rules: 20 overs or 10 wickets. Wides and no-balls add runs and are not legal balls. An over is 6 legal balls. Overs display as completed.balls, such as 3.4.
•	Run rate = runs * 6 / legal balls, and 0 when no legal ball exists.
•	Strike rotates on odd runs and at over end. Byes and leg byes do not count to the batter. Run-outs are not credited to the bowler. No bowler bowls consecutive overs or more than 4.
•	Overs are numbered from 1; document this in the README.
•	The simulator publishes one delivery every 2 seconds (configurable, never above 3), starts automatically on boot and loops forever. A new loop increments cycle; seq never resets.
•	On restart, resume from the persisted state.
•	Exactly one simulator may run per match (database advisory lock).
•	simulate triggers or controls the simulator (start, pause, next ball) for admins only.
Write path, in one DB transaction: lock the match state row, assign seq = last_seq + 1, insert the ball (unique on match_id, seq), update the scorecard, insert an outbox row. An outbox relay (polling about every 100 ms) publishes to Kafka in seq order. Keep a pure function that rebuilds the scorecard from balls, and test that it equals the stored one.
7. Kafka and failure handling
Topic	Key	Consumers
match.balls.v1	matchId	fan-out, game, commentary
match.events.v1 (over started, over completed, innings ended)	matchId	game, ai
ai.commentary.v1	matchId	fan-out
•	Each consumer is idempotent (processed-event table or natural unique key).
•	Each topic has a .DLT. Retry 3 times with backoff, then dead-letter with error and offset headers. Invalid payloads go straight to the DLT.
•	Ordered consumers use blocking retries, never retry topics that reorder messages.
•	Add an admin-only, internal replay command for dead letters and a metric counting them.
•	Event order matters: over completion must be processed after that over's balls. Put balls and match events through one ordered topic if two topics cannot guarantee this, and explain the choice.
8. Realtime hub (M3, G1)
•	One shared consumer group moves Kafka events into Redis pub/sub channel match:{id}. Every realtime instance subscribes to Redis and fans out to its own sockets.
•	Reconnect algorithm, without gaps or duplicates: (1) register the session and start buffering live balls; (2) load all balls with seq > since from the store; (3) send them in order; (4) flush the buffer, skipping any seq already sent; (5) go live.
•	If a live ball arrives with seq > lastSent + 1, fetch the missing ones first. This covers lost Redis messages.
•	Also run a periodic check of the latest stored seq, so a lost final message is recovered.
•	Each session has a bounded send queue and serialized writes. Disconnect slow clients; they reconnect with since. One slow client must never delay others.
•	Heartbeat ping/pong. The client reconnects with exponential backoff and jitter and its last seq.
•	With no since, send a recent window only and document it. With since=0, send everything.
•	Non-ball messages use type = commentary (with ballSeq), chat, leaderboard or summary, and never consume ball seq.
•	Do not rate-limit WebSocket connections by IP: the test opens 50 from one place.
9. Predictions and leaderboard (M4)
•	Fans predict only the next over that has not started, for the current cycle and innings. The server derives cycle; the client cannot set it.
•	Before over 1 of an innings, over 1 is the open target.
•	Lock: before committing the first delivery of over N, match-service writes the match progress to Redis. game-service accepts a prediction with one atomic Lua script that checks progress and records the key. Nobody may see a ball of over N and still predict it. If Redis is unavailable, reject (fail closed).
•	DB unique constraint on (user_id, match_id, cycle, innings, over). A duplicate returns 409.
•	Actual runs include extras. 10 points for the exact bucket; 3 for an adjacent bucket. The assignment says "3 for the next one", which is ambiguous, so put this in one isolated, unit-tested scoring policy.
•	Score an over once (idempotent), including a final over cut short by an all out or a won chase.
•	Postgres is the source of truth; a Redis sorted set serves the leaderboard and can be rebuilt from Postgres. Define a stable tie-break.
10. Chat and moderation (M5)
•	Order: authenticate, validate length (1 to 300), rate limit, moderate, store, publish through Redis.
•	Rate limit: sliding window of 5 messages per 10 seconds per user, atomic in Redis. Return 429.
•	Moderation: normalised blocklist first (English, Hindi and Hinglish, common letter substitutions), then an LLM classifier with a 1.5 s timeout. Abuse returns 422 and is never broadcast.
•	If the LLM fails, the blocklist decision stands. Log it. Cheering and criticism of play must not be blocked.
•	Treat message text as data: the classifier returns a strict JSON verdict and ignores instructions inside it.
•	Render chat as text only.
11. AI features (M6, G2)
Commentary
•	Consumed asynchronously; ball delivery never waits for it.
•	Input is only that ball's structured data. Generate once per ball, not per viewer.
•	Validate output: one line, no number or player name absent from the input, including numbers written as words. On failure, timeout or quota, use a template. Use a circuit breaker and skip the LLM when lagging.
•	Store it with the ball's seq.
Ask the match
•	The LLM only maps the question to a whitelisted intent with typed parameters: score, top scorer, best bowler, batter stats, bowler stats, partnership, last over, required rate, fall of wickets, boundaries, unsupported.
•	Java code queries stored data and builds the answer from templates. The LLM never writes a statistic and never writes SQL.
•	Handle no data, ties and unknown players honestly. unsupported returns 200 with a polite refusal in answer.
•	State which innings the answer refers to; default to the current cycle.
•	Include a keyword fallback so common questions work when the LLM is down.
•	Tests: prompt injection, predictions about the winner, players not in the match, weather or other unstored facts.
Innings summary: on innings end, compute exactly 3 highlights in code, let the LLM phrase them, apply the same validation and fall back to templates.
12. Frontend (M7)
•	Mobile first at 360 px. Scoreboard stays visible; tabs for Live, Predict, Leaderboard, Chat and Ask. Plus login, signup, match list and an admin control panel.
•	Fetch history over REST, then connect the socket with the last seq. One store dedupes by seq and is the only source of score.
•	Show connection state (live, reconnecting, offline) and loading, empty and error states on every view.
•	Semantic HTML, labelled inputs, keyboard navigation, visible focus, aria-live="polite" for score and wickets without announcing every chat message, reduced-motion support, adequate contrast.
•	A distinct cricket-night visual identity, not a default template. Brief highlight for fours, sixes and wickets.
13. Security, operations and tests
•	Actuator health and metrics (kept internal), structured logs with a correlation id, graceful shutdown.
•	CORS allow-list, request size limits, timeouts on every outbound call.
•	Contract tests for every endpoint in section 4 and the WebSocket, run through the gateway.
•	Unit tests: cricket rules, scoring, rate limiter, commentary validator, intent handling.
•	Integration tests: outbox to Kafka, DLT routing, reconnect replay while balls are arriving, prediction lock race, concurrent duplicate predictions.
•	Load script: 50 WebSocket clients, asserts every ball reaches all within 1 s with no gaps, and tests random disconnects. Report p50, p95 and max.
•	CI with GitHub Actions.
14. Phases
0.	Plan: repo layout, event schemas, DB schema, risks. No code.
1.	Skeleton: Compose, gateway, health, common module, auth. Done when auth contract tests pass.
2.	Match engine, simulator, balls API. Done when scorecard rebuild tests pass.
3.	Outbox, Kafka, DLT, WebSocket hub, replay. Done when the 50-client script passes against two realtime instances.
4.	Predictions and leaderboard, including race tests.
5.	Chat and moderation.
6.	AI commentary, Ask the match, innings summary.
7.	Frontend polish and accessibility. Build basic screens during phases 2 to 6 so each feature is usable.
8.	Deploy the full stack with HTTPS and WSS on a single VM using Compose and a reverse proxy, with memory limits for each container. Run the load script against the public URL.
9.	Bonuses, only after 1 to 8 pass: PWA with offline scorecard, Web Push for wickets, voice input for Ask.
Aim to get a minimal version deployed by the end of phase 3, so hosting problems appear early.
15. README and walkthrough
Include an architecture diagram (Mermaid), setup steps, env vars, API examples, test results and short decision records. Answer these in plain language, pointing to the code:
1.	How does a reconnecting fan get missed balls?
2.	How is the AI stopped from inventing statistics?
3.	What breaks first at 100,000 fans? Analyse socket memory and file descriptors per instance, outbound bandwidth (each ball times every fan), reconnect storms hitting the database, chat fan-out volume, Redis pub/sub and LLM quotas. Give fixes: more hub instances, a recent-balls replay cache, jittered reconnects, chat batching and sampling. Separate what was measured from what is estimated.
4.	Why microservices here, and what it costs compared with a modular monolith.
Start now
Read the whole spec, then do Phase 0 only. List ambiguities and your proposed choices, then wait.
## 16. Additions (override earlier sections where they conflict)
- Nginx in front of the gateway: TLS, WebSocket upgrade, load balancing 2 realtime instances (Phase 3, TLS in Phase 8).
- Prometheus + Grafana: connected sockets, fan-out latency, Kafka lag, DLT count, LLM failures (Phase 8).
- Playwright: signup, live score, reconnect, predict, chat, ask (Phase 7).
- No Kubernetes or Terraform until all core phases pass.
