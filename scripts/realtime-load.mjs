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
let completeResolve;
const complete = new Promise((resolve) => { completeResolve = resolve; });
const targetSeq = initialSeq + ballsToObserve;
const expectedSeqs = Array.from({ length: ballsToObserve }, (_, index) => initialSeq + index + 1);

for (let id = 0; id < clientCount; id += 1) {
  const client = connectMatchSocket({
    url: websocketUrl,
    matchId,
    initialSeq,
    onStatus(status) { if (status === "live") connected.add(id); else connected.delete(id); },
    onViolation(reason, ball) { violations.push(`client ${id}: ${reason} at ${ball.seq}`); },
    onBall(ball) {
      if (ball.seq <= initialSeq || ball.seq > targetSeq) return;
      const clientsSeen = arrivals.get(ball.seq) ?? new Map();
      clientsSeen.set(id, performance.now());
      arrivals.set(ball.seq, clientsSeen);
      if (expectedSeqs.every((seq) => arrivals.get(seq)?.size === clientCount)) completeResolve();
    },
  });
  clients.push(client);
}

const started = performance.now();
const dropTimer = setInterval(() => {
  const client = clients[Math.floor(Math.random() * clients.length)];
  client.simulateDrop();
}, 2_500);
const deadline = setTimeout(() => completeResolve(), timeoutMs);
while (connected.size < clientCount && performance.now() - started < 10_000) {
  await new Promise((resolve) => setTimeout(resolve, 25));
}
if (connected.size < clientCount) violations.push(`only ${connected.size}/${clientCount} clients connected initially`);
await complete;
clearTimeout(deadline);
clearInterval(dropTimer);
clients.forEach((client) => client.close());

const spans = expectedSeqs.map((seq) => {
  const times = [...(arrivals.get(seq)?.values() ?? [])];
  if (times.length !== clientCount) {
    violations.push(`ball ${seq} reached ${times.length}/${clientCount} clients`);
    return Infinity;
  }
  return Math.max(...times) - Math.min(...times);
});
if (spans.some((span) => span > maxFanoutMs)) violations.push(`ball fanout exceeded ${maxFanoutMs} ms`);
if (violations.length > 0) {
  console.error(JSON.stringify({ result: "FAIL", clients: clientCount, target: websocketUrl, violations, spansMs: spans }, null, 2));
  process.exitCode = 1;
} else {
  const sorted = [...spans].sort((a, b) => a - b);
  const percentile = (value) => sorted[Math.min(sorted.length - 1, Math.ceil(value * sorted.length) - 1)];
  console.log(JSON.stringify({ result: "PASS", clients: clientCount, balls: ballsToObserve, target: websocketUrl,
    latencyMs: { p50: percentile(0.5), p95: percentile(0.95), max: Math.max(...spans) } }, null, 2));
}
