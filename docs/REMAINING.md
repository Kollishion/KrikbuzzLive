# 100-ball load results and remaining phases

## 100-ball load run

The Phase 3 gate passed with 50 clients, 100 balls, and random disconnects. The script checked that all clients received every ball within one second and reported no gaps, duplicates, or out-of-order balls.

| Metric | Result |
| --- | ---: |
| p50 fan-out latency | 28.7 ms |
| p95 fan-out latency | 560.7 ms |
| Maximum fan-out latency | 620.7 ms |

The slowest balls were:

| Ball seq | Fan-out span | Slowest client | Observation |
| ---: | ---: | ---: | --- |
| 922 | 620.7 ms | 20 | No reconnect during the event; fan-out/client scheduling spread |
| 842 | 588.6 ms | 33 | No reconnect during the event; fan-out/client scheduling spread |
| 872 | 586.1 ms | 8 | No reconnect during the event; fan-out/client scheduling spread |
| 902 | 568.0 ms | 34 | No reconnect during the event; fan-out/client scheduling spread |
| 857 | 566.9 ms | 14 | No reconnect during the event; fan-out/client scheduling spread |
| 877 | 560.7 ms | 5 | No reconnect during the event; fan-out/client scheduling spread |
| 862 | 555.6 ms | 28 | No reconnect during the event; fan-out/client scheduling spread |
| 917 | 553.2 ms | 5 | No reconnect during the event; fan-out/client scheduling spread |
| 897 | 553.1 ms | 49 | No reconnect during the event; fan-out/client scheduling spread |
| 847 | 552.9 ms | 41 | No reconnect during the event; fan-out/client scheduling spread |

All ten slowest events reached all 50 clients and stayed under the one-second gate. None overlapped a reconnect, so this run did not attribute their latency to disconnect recovery; the measured spread came from delivery and per-client runtime scheduling under the local 50-socket workload.

## Remaining phases

Estimates are approximate single-engineer person-days, assuming the existing services and Phase 3 stack remain usable.

| Phase | Required? | Remaining checklist work | Estimate |
| --- | --- | --- | ---: |
| 4. Predictions and leaderboard | Required | Enforce next-over and current cycle/innings rules; atomically lock prediction eligibility in Redis and fail closed when Redis is unavailable; prevent duplicate predictions; implement isolated 10-point exact and 3-point adjacent scoring; score completed or shortened overs idempotently; use PostgreSQL as source of truth with rebuildable Redis leaderboard and stable ties; add race and duplicate tests. | 3–5 days |
| 5. Chat and moderation | Required | Authenticate and validate messages; implement atomic Redis limit of five messages per user per ten seconds; apply normalized multilingual blocklist then a classifier with a 1.5-second timeout; return abusive messages as 422 without broadcasting; retain blocklist decisions when the classifier fails; test prompt injection and moderation behavior. | 3–5 days |
| 6. AI features | Required | Generate one async commentary per ball from structured input; validate names and numbers and use template fallbacks, circuit breaker, and lag protection; implement typed whitelisted Ask intents with Java-built data answers, honest unsupported responses, and keyword fallback; generate exactly three code-computed innings highlights and validate or template the phrasing; cover injection and fallback tests. | 5–8 days |
| 7. Frontend and accessibility | Required | Finish mobile-first screens and flows, persistent scoreboard, tabs, login/signup, match list and admin controls; dedupe history and socket balls in one score store; show connection, loading, empty and error states; implement semantic and keyboard accessibility, focus, aria-live, reduced motion, contrast and cricket-specific polish; add Playwright signup, live, reconnect, prediction, chat and Ask flows. | 5–8 days |
| 8. Deployment and operations | Required | Deploy on one VM using Compose and a reverse proxy with HTTPS/WSS and per-container memory limits; run the load script against the public URL; add Prometheus/Grafana metrics; harden internal health/metrics, logs, graceful shutdown, CORS, request sizes and outbound timeouts; complete gateway contract tests and GitHub Actions CI; finish the README walkthrough including reconnect, AI grounding, 100,000-fan bottleneck analysis separating measurements from estimates, and microservices tradeoffs. | 5–8 days |
| 9. Bonuses | Optional; only after Phases 1–8 pass | Add a PWA with offline scorecard, Web Push for wickets, and voice input for Ask. | 3–6 days |
