const $ = (selector) => document.querySelector(selector);
const tokenKey = "krikbuzz-token";
let token = localStorage.getItem(tokenKey) ?? "";
let user = JSON.parse(localStorage.getItem("krikbuzz-user") ?? "null");
let matchId = "demo";
let lastSeq = 0;
let socket;
let reconnectAttempt = 0;
let stopped = false;

function showState(selector, message, kind = "") {
  const node = $(selector);
  node.textContent = message;
  node.className = `notice ${kind}`.trim();
}

async function request(path, options = {}) {
  const headers = new Headers(options.headers ?? {});
  if (options.body) headers.set("Content-Type", "application/json");
  if (token) headers.set("Authorization", `Bearer ${token}`);
  const response = await fetch(path, { ...options, headers });
  let body;
  try { body = await response.json(); } catch { body = {}; }
  if (!response.ok) throw new Error(body?.error?.message ?? `Request failed (${response.status})`);
  return body;
}

function setAccount() {
  $("#account-status").textContent = user ? `Welcome, ${user.name}` : "Sign in to join the match";
  $("#auth-toggle").textContent = user ? "Sign out" : "Sign in";
  $("#admin-panel").hidden = user?.role !== "admin";
  $("#auth-panel").hidden = true;
  if (user) {
    showState("#prediction-state", "Pick the next over before its first delivery.");
    showState("#chat-state", "Messages are moderated and limited to five every ten seconds.");
  }
}

function ballLine(ball) {
  const outcome = ball.wicket ? `WICKET · ${ball.wicket.kind.replaceAll("_", " ")}`
    : ball.extras?.type && ball.extras.type !== "none" ? `${ball.totalRuns} run${ball.totalRuns === 1 ? "" : "s"} · ${ball.extras.type.replaceAll("_", " ")}`
      : ball.runsOffBat === 4 ? "FOUR" : ball.runsOffBat === 6 ? "SIX" : `${ball.totalRuns} run${ball.totalRuns === 1 ? "" : "s"}`;
  const row = document.createElement("li");
  row.className = `ball-row ${ball.wicket ? "wicket" : ball.runsOffBat >= 4 ? "boundary" : ""}`;
  const number = document.createElement("span"); number.className = "ball-number"; number.textContent = `${ball.over}.${ball.ball}`;
  const detail = document.createElement("span"); detail.className = "ball-detail";
  const title = document.createElement("strong"); title.textContent = outcome;
  const names = document.createElement("span"); names.textContent = `${ball.striker} · ${ball.bowler}`;
  detail.append(title, names); row.append(number, detail); return row;
}

function appendBall(ball) {
  if (!Number.isInteger(ball.seq) || ball.seq <= lastSeq) return;
  if (lastSeq > 0 && ball.seq !== lastSeq + 1) {
    showState("#live-state", `Catching up from ball ${lastSeq + 1}…`);
    loadHistory();
    return;
  }
  lastSeq = ball.seq;
  $("#ball-list").prepend(ballLine(ball));
  while ($("#ball-list").children.length > 100) $("#ball-list").lastElementChild.remove();
  $("#last-seq").textContent = `Ball ${ball.seq}`;
  $("#score").textContent = `${ball.score.runs}/${ball.score.wickets}`;
  $("#innings").textContent = `Cycle ${ball.cycle} · innings ${ball.innings}`;
  $("#overs").textContent = ball.score.overs;
  $("#run-rate").textContent = `Run rate ${Number(ball.score.runRate).toFixed(2)}`;
  $("#target").textContent = ball.score.target ? `Target ${ball.score.target}` : "";
  const [whole = "0"] = String(ball.score.overs).split(".");
  $("#prediction-innings").value = ball.innings;
  $("#prediction-over").value = Number(whole) + 1;
  showState("#live-state", "Live ball updates are on.");
}

function appendChat(message) {
  const row = document.createElement("li"); row.className = "chat-message";
  const name = document.createElement("strong"); name.textContent = message.name ?? "Fan";
  const text = document.createElement("span"); text.textContent = message.text ?? "";
  row.append(name, text); $("#chat-list").append(row);
  while ($("#chat-list").children.length > 50) $("#chat-list").firstElementChild.remove();
}

function connect() {
  if (stopped) return;
  const scheme = location.protocol === "https:" ? "wss:" : "ws:";
  const url = new URL(`${scheme}//${location.host}/ws`);
  url.searchParams.set("matchId", matchId);
  url.searchParams.set("since", String(lastSeq));
  const currentSocket = new WebSocket(url);
  socket = currentSocket;
  currentSocket.addEventListener("open", () => { if (socket !== currentSocket) return; reconnectAttempt = 0; $("#connection").textContent = "Connected"; });
  currentSocket.addEventListener("message", (event) => {
    if (socket !== currentSocket) return;
    let message;
    try { message = JSON.parse(event.data); } catch { return; }
    if (message.type === "ball") appendBall(message);
    else if (message.type === "chat") appendChat(message);
    else if (message.type === "commentary") {
      const line = document.createElement("p"); line.textContent = message.text; $("#commentary-feed").prepend(line);
      while ($("#commentary-feed").children.length > 4) $("#commentary-feed").lastElementChild.remove();
    } else if (message.type === "summary" && Array.isArray(message.highlights)) {
      $("#summary-list").replaceChildren(...message.highlights.map((text) => { const item = document.createElement("li"); item.textContent = text; return item; }));
      $("#summary-panel").hidden = false;
    }
  });
  currentSocket.addEventListener("close", () => {
    if (stopped || socket !== currentSocket) return;
    $("#connection").textContent = "Reconnecting…";
    const delay = Math.min(30000, 500 * (2 ** Math.min(reconnectAttempt, 6))) * (1 + Math.random() * 0.25);
    reconnectAttempt += 1;
    window.setTimeout(connect, delay);
  });
  currentSocket.addEventListener("error", () => currentSocket.close());
}

async function loadHistory() {
  showState("#live-state", "Loading match history…");
  try {
    const response = await request(`/api/matches/${encodeURIComponent(matchId)}/balls?since=0`);
    const balls = response.balls ?? [];
    $("#ball-list").replaceChildren(...balls.slice(-100).map(ballLine));
    if (balls.length) {
      const latest = balls.at(-1); lastSeq = latest.seq;
      $("#score").textContent = `${latest.score.runs}/${latest.score.wickets}`;
      $("#innings").textContent = `Cycle ${latest.cycle} · innings ${latest.innings}`;
      $("#overs").textContent = latest.score.overs;
      $("#run-rate").textContent = `Run rate ${Number(latest.score.runRate).toFixed(2)}`;
      $("#target").textContent = latest.score.target ? `Target ${latest.score.target}` : "";
      $("#last-seq").textContent = `Ball ${lastSeq}`;
      $("#prediction-innings").value = latest.innings;
      $("#prediction-over").value = Number(String(latest.score.overs).split(".")[0]) + 1;
    }
    showState("#live-state", balls.length ? "Live ball updates are on." : "Waiting for the first delivery.");
    if (!socket || socket.readyState > WebSocket.OPEN) connect();
  } catch (error) { showState("#live-state", error.message, "error"); }
}

async function loadMatches() {
  try {
    const matches = await request("/api/matches");
    const select = $("#match-select"); select.replaceChildren();
    for (const match of matches) {
      const option = document.createElement("option"); option.value = match.id;
      option.textContent = `${match.homeTeam} vs ${match.awayTeam}`; select.append(option);
    }
    select.value = matches.some((match) => match.id === "demo") ? "demo" : matches[0]?.id;
  } catch (error) { const option = document.createElement("option"); option.value = "demo"; option.textContent = "Demo match"; $("#match-select").replaceChildren(option); showState("#live-state", error.message, "error"); }
  await loadHistory();
}

async function loadLeaderboard() {
  showState("#leaderboard-state", "Loading leaderboard…");
  try {
    const result = await request(`/api/matches/${encodeURIComponent(matchId)}/leaderboard`);
    const entries = result.entries ?? [];
    $("#leaderboard-list").replaceChildren(...entries.map((entry) => {
      const item = document.createElement("li");
      const name = document.createElement("span"); name.textContent = `${entry.rank}. ${entry.name}`;
      const score = document.createElement("strong"); score.textContent = `${entry.points} pts`;
      item.append(name, score); return item;
    }));
    showState("#leaderboard-state", entries.length ? "Points update after each completed over." : "No scored predictions yet.");
  } catch (error) { showState("#leaderboard-state", error.message, "error"); }
}

$(".tabs").addEventListener("click", (event) => {
  const tab = event.target.closest("[data-panel]"); if (!tab) return;
  document.querySelectorAll(".tab").forEach((button) => { const active = button === tab; button.classList.toggle("active", active); button.setAttribute("aria-selected", String(active)); });
  document.querySelectorAll("[role=tabpanel]").forEach((panel) => { const active = panel.id === `panel-${tab.dataset.panel}`; panel.hidden = !active; });
  if (tab.dataset.panel === "leaderboard") loadLeaderboard();
});

$("#match-select").addEventListener("change", () => {
  matchId = $("#match-select").value; lastSeq = 0; $("#ball-list").replaceChildren();
  stopped = true; socket?.close(); stopped = false; loadHistory();
});

$("#auth-toggle").addEventListener("click", () => {
  if (user) { token = ""; user = null; localStorage.removeItem(tokenKey); localStorage.removeItem("krikbuzz-user"); setAccount(); return; }
  $("#auth-panel").hidden = !$("#auth-panel").hidden;
});
$("#close-auth").addEventListener("click", () => { $("#auth-panel").hidden = true; });
let signupMode = false;
function setAuthMode() {
  $("#auth-heading").textContent = signupMode ? "Create account" : "Sign in";
  $("#auth-submit").textContent = signupMode ? "Create account" : "Sign in";
  $("#auth-mode").textContent = signupMode ? "Already have an account? Sign in" : "Create an account";
  $("#name-label").hidden = !signupMode;
  $("#auth-form").elements.password.autocomplete = signupMode ? "new-password" : "current-password";
}
$("#auth-mode").addEventListener("click", () => { signupMode = !signupMode; setAuthMode(); });
$("#auth-form").addEventListener("submit", async (event) => {
  event.preventDefault(); showState("#auth-state", "Signing in…");
  const form = new FormData(event.currentTarget);
  const body = { email: form.get("email"), password: form.get("password") };
  if (signupMode) body.name = form.get("name");
  try {
    const result = await request(`/api/auth/${signupMode ? "signup" : "login"}`, { method: "POST", body: JSON.stringify(body) });
    token = result.token; user = result.user; localStorage.setItem(tokenKey, token); localStorage.setItem("krikbuzz-user", JSON.stringify(user)); setAccount();
  } catch (error) { showState("#auth-state", error.message, "error"); }
});

$("#prediction-form").addEventListener("submit", async (event) => {
  event.preventDefault(); showState("#prediction-state", "Locking prediction…");
  const form = new FormData(event.currentTarget);
  try {
    const receipt = await request(`/api/matches/${encodeURIComponent(matchId)}/predictions`, { method: "POST", body: JSON.stringify({ innings: Number(form.get("innings")), over: Number(form.get("over")), bucket: form.get("bucket") }) });
    showState("#prediction-state", `Locked for cycle ${receipt.cycle}, innings ${receipt.innings}, over ${receipt.over}.`);
  } catch (error) { showState("#prediction-state", error.message, "error"); }
});
$("#refresh-leaderboard").addEventListener("click", loadLeaderboard);

$("#chat-form").addEventListener("submit", async (event) => {
  event.preventDefault(); const input = $("#chat-text"); showState("#chat-state", "Sending…");
  try { await request(`/api/matches/${encodeURIComponent(matchId)}/chat`, { method: "POST", body: JSON.stringify({ text: input.value }) }); input.value = ""; showState("#chat-state", "Message sent."); }
  catch (error) { showState("#chat-state", error.message, "error"); }
});

$("#ask-form").addEventListener("submit", async (event) => {
  event.preventDefault(); showState("#ask-state", "Checking stored match data…"); $("#ask-answer").textContent = "";
  try { const result = await request(`/api/matches/${encodeURIComponent(matchId)}/ask`, { method: "POST", body: JSON.stringify({ question: $("#ask-question").value }) }); $("#ask-answer").textContent = result.answer; showState("#ask-state", "Answer from the scorecard."); }
  catch (error) { showState("#ask-state", error.message, "error"); }
});

document.querySelectorAll("[data-action]").forEach((button) => button.addEventListener("click", async () => {
  showState("#admin-state", "Sending control…");
  try { await request(`/api/matches/${encodeURIComponent(matchId)}/simulate`, { method: "POST", body: JSON.stringify({ action: button.dataset.action }) }); showState("#admin-state", "Control accepted."); }
  catch (error) { showState("#admin-state", error.message, "error"); }
}));

setAccount();
loadMatches();
