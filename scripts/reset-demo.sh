#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

cat <<'NOTICE'
WARNING: This command deletes the local RetailIQ PostgreSQL Docker volume.
ALL data stored in that local volume will be permanently removed.
It does not affect any remote database.
NOTICE

if [[ "${1:-}" != "--confirm" ]]; then
  echo "No changes made. Re-run with --confirm to delete the local database volume."
  exit 1
fi

docker compose down -v
docker compose up -d --wait postgres
cd "$ROOT_DIR/backend"
mvn spring-boot:run -Dspring-boot.run.profiles=demo
