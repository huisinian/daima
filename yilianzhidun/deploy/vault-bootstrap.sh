#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE=(docker compose --env-file "${PROJECT_DIR}/.env.production" -f "${PROJECT_DIR}/docker-compose.prod.yml")

status="$(${COMPOSE[@]} exec -T vault vault status -format=json 2>/dev/null || true)"
if grep -q '"initialized":false' <<<"${status}"; then
  umask 077
  ${COMPOSE[@]} exec -T vault vault operator init -key-shares=3 -key-threshold=2 -format=json > "${PROJECT_DIR}/deploy/vault/init-output.json"
  echo "Vault initialized. Move deploy/vault/init-output.json to secure offline storage immediately."
  echo "Unseal with any two keys using: docker compose ... exec vault vault operator unseal"
else
  echo "Vault is already initialized or unavailable. No keys were changed."
fi
