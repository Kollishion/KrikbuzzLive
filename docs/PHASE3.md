# Phase 3: Realtime delivery

## Evaluation checklist

Phase 3 covers the outbox, Kafka, dead letter handling, the WebSocket hub, and replay. The completion gate is the **50-client realtime script passing against two realtime instances**.

- **Outbox and delivery:** Persist match events transactionally with their source data. Only one relay may publish a given match's events at a time. Mark an outbox row sent only after Kafka acknowledges it. Make consumers idempotent.
- **Crash window:** Test a relay crash after Kafka publish succeeds but before the row is marked sent. The subsequent duplicate must be harmless.
- **Kafka and failures:** Key events by `matchId`. Route invalid payloads directly to a dead letter topic; retry other failures three times with backoff, then dead letter them with error and offset headers. Keep ordered consumers on blocking retries. Provide an admin-only internal dead letter replay command and a dead letter count metric.
- **Event ordering:** Preserve ball and over-event ordering. The Phase 0 README decision chooses one ordered match-event stream keyed by `matchId`, with a `kind` discriminator.
- **WebSocket fan-out:** Use one shared Kafka consumer group to publish into Redis channels. Each realtime instance subscribes and fans events out to its own sockets. Chat and other non-ball events must not consume ball sequence numbers.
- **Gap-free reconnect:** Register and buffer live events, fetch stored balls after `since`, send them in order, then flush the buffer while skipping duplicates. Fetch missing sequences when a gap appears and periodically check the latest stored sequence to recover a lost final event.
- **Connection behavior:** Bound and serialize each session's send queue; disconnect slow clients without delaying others. Add ping/pong heartbeats and client reconnects with exponential backoff, jitter, and the last sequence. Without `since`, send a documented recent window; with `since=0`, send all history. Do not rate limit WebSocket connections by IP.
- **Evaluation script:** Run the 50-client load script with two realtime instances; assert each ball reaches every client within one second, with no gaps, duplicates, or out-of-order balls, including random disconnects. Report p50, p95, and maximum latency.
- **Test timeouts:** Put timeouts on every integration test so `mvn verify` cannot hang.
- **Deployment topology:** Put Nginx in front of the gateway and configure WebSocket upgrade and load balancing across two realtime instances. TLS is Phase 8.

## Plan

1. [x] Add the match outbox and ordered Kafka event publishing. Verify per-match single-relay ordering, Kafka-ack-before-sent behavior, and the publish-then-crash duplicate case.
2. [x] Add DLT routing, retry policy, replay command, and dead letter metric.
3. [x] Build the Kafka-to-Redis fan-out and two-instance WebSocket hub.
4. [x] Implement reconnect and gap recovery, bounded per-client writes, heartbeats, and client reconnect behavior.
5. [x] Add the 50-client script and integration tests for outbox delivery, DLT routing, and reconnect replay during live traffic.
6. [x] Add Nginx routing for two realtime instances and record setup and test results in the README.
7. [x] Run the Phase 3 checklist and load script, report results and anything incomplete, then stop for approval.

## Gate result

- Full Compose stack passed with one gateway and two realtime instances running.
- `nginx -t` passed. Nginx uses Docker DNS resolution and `least_conn` across both realtime instances.
- `node scripts/realtime-load.mjs` passed with 50 clients, 10 balls, and random client disconnects. The script checked complete fan-out within one second and rejected gaps, duplicates, and out-of-order balls.
- Measured fan-out latency: p50 25.8 ms, p95 622.4 ms, maximum 622.4 ms.
- Client unit tests passed: `node --test scripts/realtime-client.test.mjs` (2 tests).

### Extended 100-ball run

Ran `BALLS=100 TIMEOUT_MS=360000 node scripts/realtime-load.mjs` with 50 clients and random disconnects. It passed with no gaps, duplicates, or out-of-order deliveries. Fan-out latency was p50 28.7 ms, p95 560.7 ms, maximum 620.7 ms.

| Ball seq | Fan-out span | Slowest client | Observation |
| ---: | ---: | ---: | --- |
| 922 | 620.7 ms | 20 | No reconnect during the event; client scheduling/fan-out spread |
| 842 | 588.6 ms | 33 | No reconnect during the event; client scheduling/fan-out spread |
| 872 | 586.1 ms | 8 | No reconnect during the event; client scheduling/fan-out spread |
| 902 | 568.0 ms | 34 | No reconnect during the event; client scheduling/fan-out spread |
| 857 | 566.9 ms | 14 | No reconnect during the event; client scheduling/fan-out spread |
| 877 | 560.7 ms | 5 | No reconnect during the event; client scheduling/fan-out spread |
| 862 | 555.6 ms | 28 | No reconnect during the event; client scheduling/fan-out spread |
| 917 | 553.2 ms | 5 | No reconnect during the event; client scheduling/fan-out spread |
| 897 | 553.1 ms | 49 | No reconnect during the event; client scheduling/fan-out spread |
| 847 | 552.9 ms | 41 | No reconnect during the event; client scheduling/fan-out spread |

The load client records each recipient's arrival time and whether its slowest recipient was reconnecting during that ball. None of these ten spans overlapped a reconnect, so the run does not attribute them to a disconnect; they reflect delivery plus per-client runtime scheduling spread under the local 50-socket workload.
