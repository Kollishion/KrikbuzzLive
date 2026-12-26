export function connectMatchSocket({
  WebSocketImpl = WebSocket,
  url,
  matchId,
  initialSeq = 0,
  onBall = () => {},
  onViolation = () => {},
  onStatus = () => {},
  random = Math.random,
  schedule = setTimeout,
  cancel = clearTimeout,
}) {
  let lastSeq = initialSeq;
  let attempts = 0;
  let socket;
  let reconnectTimer;
  let stopped = false;
  let firstConnection = true;

  const open = () => {
    if (stopped) return;
    const target = new URL(url);
    target.searchParams.set("matchId", matchId);
    if (!firstConnection || initialSeq > 0) target.searchParams.set("since", String(lastSeq));
    else target.searchParams.delete("since");
    firstConnection = false;
    socket = new WebSocketImpl(target);
    socket.addEventListener("open", () => onStatus("live"));
    socket.addEventListener("message", (event) => {
      let ball;
      try { ball = JSON.parse(event.data); } catch { return; }
      if (ball?.type !== "ball" || !Number.isInteger(ball.seq)) return;
      if (ball.seq <= lastSeq) { onViolation(ball.seq < lastSeq ? "out-of-order" : "duplicate", ball); return; }
      if (lastSeq > 0 && ball.seq !== lastSeq + 1) { onViolation("gap", ball); socket.close(); return; }
      attempts = 0;
      lastSeq = ball.seq;
      onBall(ball);
    });
    socket.addEventListener("close", () => {
      if (stopped) return;
      onStatus("reconnecting");
      const base = Math.min(30_000, 500 * (2 ** Math.min(attempts, 6)));
      attempts += 1;
      reconnectTimer = schedule(open, base + random() * base * 0.25);
    });
    socket.addEventListener("error", () => {});
  };

  open();
  return {
    close() {
      stopped = true;
      if (reconnectTimer !== undefined) cancel(reconnectTimer);
      socket?.close();
      onStatus("offline");
    },
    getLastSeq: () => lastSeq,
    simulateDrop: () => socket?.close(),
  };
}
