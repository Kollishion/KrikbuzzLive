import test from "node:test";
import assert from "node:assert/strict";
import { connectMatchSocket } from "./realtime-client.mjs";

class FakeSocket {
  static instances = [];
  constructor(url) { this.url = url; this.handlers = new Map(); FakeSocket.instances.push(this); }
  addEventListener(name, callback) { this.handlers.set(name, callback); }
  emit(name, event = {}) { this.handlers.get(name)?.(event); }
  close() { this.emit("close"); }
}

test("reconnects with the last ball sequence and ignores duplicates", () => {
  FakeSocket.instances = [];
  const timers = [];
  const balls = [];
  const violations = [];
  const client = connectMatchSocket({ WebSocketImpl: FakeSocket, url: "ws://localhost/ws", matchId: "demo",
    onBall: (ball) => balls.push(ball.seq), onViolation: (reason) => violations.push(reason), random: () => 0,
    schedule: (callback, delay) => { timers.push({ callback, delay }); return timers.length; }, cancel: () => {} });
  const first = FakeSocket.instances[0];
  first.emit("message", { data: JSON.stringify({ type: "ball", seq: 3 }) });
  first.emit("message", { data: JSON.stringify({ type: "ball", seq: 3 }) });
  assert.deepEqual(balls, [3]);
  first.close();
  assert.equal(timers[0].delay, 500);
  timers[0].callback();
  assert.equal(new URL(FakeSocket.instances[1].url).searchParams.get("since"), "3");
  assert.deepEqual(violations, ["duplicate"]);
  assert.equal(new URL(FakeSocket.instances[0].url).searchParams.has("since"), false);
  client.close();
});

test("sends an explicit initial cursor when one is known", () => {
  FakeSocket.instances = [];
  const client = connectMatchSocket({ WebSocketImpl: FakeSocket, url: "ws://localhost/ws", matchId: "demo", initialSeq: 42 });
  assert.equal(new URL(FakeSocket.instances[0].url).searchParams.get("since"), "42");
  client.close();
});
