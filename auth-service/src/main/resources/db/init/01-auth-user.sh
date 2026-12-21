#!/bin/sh
set -eu
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
  --set auth_password="$AUTH_DB_PASSWORD" <<'SQL'
CREATE ROLE krikbuzz_auth LOGIN PASSWORD :'auth_password';
CREATE SCHEMA auth AUTHORIZATION krikbuzz_auth;
GRANT USAGE, CREATE ON SCHEMA auth TO krikbuzz_auth;
SQL
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
  --set match_password="${MATCH_DB_PASSWORD:-local_match_password}" <<'SQL'
CREATE ROLE krikbuzz_match LOGIN PASSWORD :'match_password';
CREATE SCHEMA match_data AUTHORIZATION krikbuzz_match;
GRANT USAGE, CREATE ON SCHEMA match_data TO krikbuzz_match;
SQL
