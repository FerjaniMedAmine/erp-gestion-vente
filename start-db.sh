#!/usr/bin/env bash
# Base locale réservée à la démonstration.
set -euo pipefail
cd "$(dirname "$0")"
umask 077
pgbin="$(pg_config --bindir)"
state="$PWD/.local"
mkdir -p "$state/socket"
if [[ ! -s "$state/db-password" ]]; then
    openssl rand -hex 24 > "$state/db-password"
fi
if [[ ! -s "$state/postgres/PG_VERSION" ]]; then
    "$pgbin/initdb" -D "$state/postgres" -U vente_demo --pwfile="$state/db-password" \
        --auth-local=scram-sha-256 --auth-host=scram-sha-256 --encoding=UTF8 --no-locale >/dev/null
fi
if ! "$pgbin/pg_ctl" -D "$state/postgres" status >/dev/null 2>&1; then
    "$pgbin/pg_ctl" -D "$state/postgres" -l "$state/postgres.log" \
        -o "-h 127.0.0.1 -p 55438 -k '$state/socket'" -w start
fi
export PGPASSWORD="$(cat "$state/db-password")"
export PGHOST="$state/socket" PGPORT=55438 PGUSER=vente_demo
if [[ "$(psql -X -v ON_ERROR_STOP=1 -d postgres -Atc "SELECT count(*) FROM pg_database WHERE datname='erp_vente'")" == 0 ]]; then
    createdb erp_vente
fi
