# Krikbuzz Live working rules

- Follow `SPEC.md`; the public HTTP and WebSocket contract is fixed.
- Work one numbered phase at a time. Run that phase's required tests, report results and incomplete work, then stop for approval.
- Keep to the six named services and the restricted `common` module responsibilities.
- Use Java 21, Maven, strict TypeScript, and the versions pinned in the root POM/package files.
- Keep service data in its own PostgreSQL schema and use a separate database role. Do not query another service's schema.
- Do not commit secrets. Keep `.env.example` current and do not use real credentials in examples.
- Do not leave TODOs, unfinished stubs, or fake data represented as complete functionality.
- Make focused commits with conventional prefixes (`feat:`, `fix:`, `test:`, `docs:`); do not squash the history.
- Verify dependency versions and APIs with the actual Maven build before relying on them.
- Keep architecture decisions and run instructions in `README.md`.

## Build and run

- Build and test: `mvn verify`
- Start Phase 1 stack: `docker compose up --build`
- Gateway health: `http://localhost:8080/api/health`
- Stop stack: `docker compose down`

## Conventions

- Java packages use `live.krikbuzz.<service>`; Java source and API payload names follow the fixed spec contract.
- Database changes are Flyway migrations owned by the service that owns the data.
- Validate input at service boundaries and return `{"error":{"code":"...","message":"..."}}` for API errors.
- Keep Actuator endpoints internal; only the gateway health route is public.
