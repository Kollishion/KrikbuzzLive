# KrikbuzzLive Bruno collection

## Import
Open Bruno → Open Collection → select this folder (or extract the ZIP first).

## Local environment
Select the `local` environment. Defaults:
- `baseUrl`: `http://localhost:8080`
- `matchId`: `demo`
- `since`: `600`
- `token`: blank until signup/login succeeds

## Suggested run order
1. `Health / API Health`
2. `Auth / Signup` (or `Auth / Login`)
3. `Match / List Matches`
4. `Match / Get Balls`
5. `AI / Ask`
6. `Chat / Send Message`
7. `Game / Submit Prediction`
8. `Game / Leaderboard`

Signup and Login save the returned `token` to the collection runtime environment. Authenticated requests use `{{token}}`.

## Important
- `Simulate` requires `ADMIN`. The signup response you showed has role `fan`, so that token is expected to receive 403 on this endpoint.
- `since` defaults to 600 as requested.
- The collection uses the request/response shapes visible in the supplied controllers. Service-specific behavior and security rules may still affect results.
- Do not share JWTs in screenshots or chat. If a token was exposed, invalidate it or let it expire.
