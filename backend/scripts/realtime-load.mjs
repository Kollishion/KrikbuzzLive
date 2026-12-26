import { connectMatchSocket } from "./realtime-client.mjs";

const websocketUrl = process.env.WS_URL ?? "ws://localhost:8080/ws";
const httpBase = process.env.HTTP_BASE ?? new URL(websocketUrl).origin.replace(/^ws/, "http");
const matchId = process.env.MATCH_ID ?? "demo";
const clientCount = Number(process.env.CLIENTS ?? 50);
const ballsToObserve = Number(process.env.BALLS ?? 10);
const timeoutMs = Number(process.env.TIMEOUT_MS ?? 120_000);
const maxFanoutMs = 1_000;
if (!Number.isInteger(clientCount) || clientCount < 2 || !Number.isInteger(ballsToObserve) || ballsToObserve < 1) {
  throw new Error("CLIENTS must be >= 2 and BALLS must be >= 1");
}

const historyResponse = await fetch(`${httpBase}/api/matches/${encodeURIComponent(matchId)}/balls?since=0`,
  { signal: AbortSignal.timeout(5_000) });
if (!historyResponse.ok) throw new Error(`Could not read starting sequence: HTTP ${historyResponse.status}`);
const history = await historyResponse.json();
const initialSeq = history.balls.reduce((max, ball) => Math.max(max, ball.seq), 0);
const arrivals = new Map();
const violations = [];
const clients = [];
const connected = new Set();
const clientTransitions = Array.from({ length: clientCount }, () => []);
const forcedDisconnects = [];
let completeResolve;
const complete = new Promise((resolve) => { completeResolve = resolve; });
let measureFromSeq = Number.MAX_SAFE_INTEGER;
let targetSeq = Number.MAX_SAFE_INTEGER;
let expectedSeqs = [];

for (let id = 0; id < clientCount; id += 1) {
  const client = connectMatchSocket({
    url: websocketUrl,
    matchId,
    initialSeq,
    onStatus(status) {
      clientTransitions[id].push({ status, at: performance.now() });
      if (status === "live") connected.add(id); else connected.delete(id);
    },
    onViolation(reason, ball) { violations.push(`client ${id}: ${reason} at ${ball.seq}`); },
    onBall(ball) {
      if (ball.seq <= measureFromSeq || ball.seq > targetSeq) return;
      const clientsSeen = arrivals.get(ball.seq) ?? new Map();
      clientsSeen.set(id, performance.now());
      arrivals.set(ball.seq, clientsSeen);
      if (expectedSeqs.every((seq) => arrivals.get(seq)?.size === clientCount)) completeResolve();
    },
  });
  clients.push(client);
}

const started = performance.now();
while (connected.size < clientCount && performance.now() - started < 10_000) {
  await new Promise((resolve) => setTimeout(resolve, 25));
}
if (connected.size < clientCount) violations.push(`only ${connected.size}/${clientCount} clients connected initially`);
const syncDeadline = performance.now() + 15_000;
let baselineSeq;
let stableSince;
while (performance.now() < syncDeadline) {
  const latestResponse = await fetch(`${httpBase}/api/matches/${encodeURIComponent(matchId)}/balls?since=0`,
    { signal: AbortSignal.timeout(5_000) });
  if (!latestResponse.ok) throw new Error(`Could not sync client cursors: HTTP ${latestResponse.status}`);
  const latest = await latestResponse.json();
  const latestSeq = latest.balls.reduce((max, ball) => Math.max(max, ball.seq), 0);
  if (clients.every((client) => client.getLastSeq() === latestSeq) && baselineSeq === latestSeq) {
    stableSince ??= performance.now();
    if (performance.now() - stableSince >= 300) break;
  } else {
    baselineSeq = latestSeq;
    stableSince = undefined;
  }
  await new Promise((resolve) => setTimeout(resolve, 100));
}
if (baselineSeq === undefined || !clients.every((client) => client.getLastSeq() === baselineSeq)) {
  violations.push("clients did not synchronize to the persisted ball cursor");
}
measureFromSeq = baselineSeq ?? initialSeq;
targetSeq = measureFromSeq + ballsToObserve;
expectedSeqs = Array.from({ length: ballsToObserve }, (_, index) => measureFromSeq + index + 1);
const dropTimer = setInterval(() => {
  const id = Math.floor(Math.random() * clients.length);
  const client = clients[id];
  forcedDisconnects.push({ client: id, at: performance.now() });
  client.simulateDrop();
}, 2_500);
const deadline = setTimeout(() => completeResolve(), timeoutMs);
await complete;
clearTimeout(deadline);
clearInterval(dropTimer);
clients.forEach((client) => client.close());

const perBall = expectedSeqs.map((seq) => {
  const times = [...(arrivals.get(seq)?.values() ?? [])];
  if (times.length !== clientCount) {
    violations.push(`ball ${seq} reached ${times.length}/${clientCount} clients`);
    return { seq, spanMs: Infinity, clientsSeen: times.length };
  }
  const clientsSeen = arrivals.get(seq);
  const firstAt = Math.min(...times);
  const lastAt = Math.max(...times);
  const slowestClient = [...clientsSeen].find(([, at]) => at === lastAt)[0];
  const interrupted = clientTransitions[slowestClient].some((transition) =>
    transition.status !== "live" && transition.at >= firstAt && transition.at <= lastAt);
  const forcedDropDuringFanout = forcedDisconnects.some((drop) => drop.client === slowestClient && drop.at >= firstAt && drop.at <= lastAt);
  return { seq, spanMs: lastAt - firstAt, clientsSeen: times.length, slowestClient,
    reason: interrupted || forcedDropDuringFanout ? "slowest client was reconnecting during fan-out" : "fan-out or client scheduling spread; no reconnect during this ball" };
});
const spans = perBall.map((ball) => ball.spanMs);
if (spans.some((span) => span > maxFanoutMs)) violations.push(`ball fanout exceeded ${maxFanoutMs} ms`);
if (violations.length > 0) {
  console.error(JSON.stringify({ result: "FAIL", clients: clientCount, target: websocketUrl, violations, spansMs: spans }, null, 2));
  process.exitCode = 1;
} else {
  const sorted = [...spans].sort((a, b) => a - b);
  const percentile = (value) => sorted[Math.min(sorted.length - 1, Math.ceil(value * sorted.length) - 1)];
  const slowestBalls = [...perBall].sort((a, b) => b.spanMs - a.spanMs).slice(0, Math.min(10, perBall.length));
  console.log(JSON.stringify({ result: "PASS", clients: clientCount, balls: ballsToObserve, target: websocketUrl,
    latencyMs: { p50: percentile(0.5), p95: percentile(0.95), max: Math.max(...spans) }, slowestBalls }, null, 2));
}
