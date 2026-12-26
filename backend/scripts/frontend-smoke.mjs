import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";

const base = new URL("../app/src/main/resources/static/", import.meta.url);
const [html, js, css] = await Promise.all([
  readFile(new URL("index.html", base), "utf8"),
  readFile(new URL("app.js", base), "utf8"),
  readFile(new URL("styles.css", base), "utf8"),
]);

for (const label of ["Live", "Predict", "Leaderboard", "Fan chat", "Ask"]) assert.match(html, new RegExp(`>${label}<`));
assert.match(html, /role="tablist"/);
assert.match(html, /aria-live="polite"/);
assert.match(js, /\/api\/matches\/\$\{encodeURIComponent\(matchId\)\}\/predictions/);
assert.match(js, /\/api\/matches\/\$\{encodeURIComponent\(matchId\)\}\/chat/);
assert.match(js, /\/api\/matches\/\$\{encodeURIComponent\(matchId\)\}\/ask/);
assert.match(js, /textContent = message\.text/);
assert.match(css, /prefers-reduced-motion/);
assert.match(css, /max-width: 720px/);
console.log("Frontend smoke checks passed");
