#!/usr/bin/env bash
set -Eeuo pipefail
ROOT="$(cd "$(dirname "\${BASH_SOURCE[0]}")/.." && pwd)"
for tool in docker java mvn node npm; do
  command -v "$tool" >/dev/null || { echo "Missing required tool: $tool"; exit 1; }
done
java -version 2>&1 | grep -q '21' || { echo "JDK 21 is required."; exit 1; }
node -e 'process.exit(Number(process.versions.node.split(".")[0]) >= 22 ? 0 : 1)' || { echo "Node.js 22+ is required."; exit 1; }
cd "$ROOT"
docker compose up -d --wait postgres
export SPRING_DATASOURCE_URL="\${SPRING_DATASOURCE_URL:-jdbc:postgresql://localhost:5432/retailiq}"
export SPRING_DATASOURCE_USERNAME="\${SPRING_DATASOURCE_USERNAME:-retailiq}"
export SPRING_DATASOURCE_PASSWORD="\${SPRING_DATASOURCE_PASSWORD:-retailiq_dev}"
export RETAILIQ_JWT_SECRET="\${RETAILIQ_JWT_SECRET:-local-only-retailiq-jwt-secret-change-me-32bytes}"
(cd backend && mvn -B clean verify)
(cd frontend && npm install && npm run build)
echo "RetailIQ local verification completed successfully."
