#!/bin/sh
set -eu
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
  --set auth_password="$AUTH_DB_PASSWORD" <<'SQL'
CREATE ROLE krikbuzz_auth LOGIN PASSWORD :'auth_password';
CREATE SCHEMA auth AUTHORIZATION krikbuzz_auth;
GRANT USAGE, CREATE ON SCHEMA auth TO krikbuzz_auth;
SQL
