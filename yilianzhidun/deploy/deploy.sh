#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${PROJECT_DIR}"

./deploy/validate-env.sh
[[ -f deploy/certs/server.crt && -f deploy/certs/server.key ]] || ./deploy/generate-self-signed-cert.sh
docker compose --env-file .env.production -f docker-compose.prod.yml config --quiet
docker compose --env-file .env.production -f docker-compose.prod.yml build
docker compose --env-file .env.production -f docker-compose.prod.yml up -d
docker compose --env-file .env.production -f docker-compose.prod.yml ps
echo "Deployment started. Run ./deploy/health-check.sh after containers become healthy."
