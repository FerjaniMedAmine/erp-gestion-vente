#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
./start-db.sh
export SALES_DB_PASSWORD="$(cat .local/db-password)"
(cd frontend && npm ci --no-fund --no-audit && npm run build)
mvn -q -DskipTests package
exec java -jar target/sales-demo-0.1.0.jar
