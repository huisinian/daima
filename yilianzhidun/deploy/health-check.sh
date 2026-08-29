#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
set -a
source "${PROJECT_DIR}/.env.production"
set +a

curl --fail --silent --show-error --insecure "https://${PUBLIC_HOST}/" >/dev/null
curl --fail --silent --show-error --insecure "https://${PUBLIC_HOST}/api/ai/health" >/dev/null || true
docker compose --env-file "${PROJECT_DIR}/.env.production" -f "${PROJECT_DIR}/docker-compose.prod.yml" ps
echo "HTTPS entry point is reachable. API authentication must be verified with a test account."
