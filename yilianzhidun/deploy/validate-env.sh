#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${PROJECT_DIR}/.env.production"
[[ -f "${ENV_FILE}" ]] || { echo "Missing .env.production" >&2; exit 1; }

set -a
source "${ENV_FILE}"
set +a

required=(PUBLIC_HOST MYSQL_DATABASE MYSQL_USER MYSQL_PASSWORD MYSQL_ROOT_PASSWORD REDIS_PASSWORD JWT_SECRET MEDICAL_MASTER_KEY CORS_ALLOWED_ORIGINS MINIO_ROOT_USER MINIO_ROOT_PASSWORD STORAGE_ACCESS_KEY STORAGE_SECRET_KEY STORAGE_BUCKET)
for name in "${required[@]}"; do
  [[ -n "${!name:-}" ]] || { echo "Missing required value: ${name}" >&2; exit 1; }
  [[ "${!name}" != *replace-with* && "${!name}" != *change-me* ]] || { echo "Placeholder is not allowed: ${name}" >&2; exit 1; }
done

(( ${#JWT_SECRET} >= 64 )) || { echo "JWT_SECRET must be at least 64 characters" >&2; exit 1; }
(( ${#MYSQL_PASSWORD} >= 16 && ${#REDIS_PASSWORD} >= 16 && ${#STORAGE_SECRET_KEY} >= 16 )) || { echo "Database, Redis and storage secrets must be at least 16 characters" >&2; exit 1; }
case "${CORS_ALLOWED_ORIGINS}" in *'*'*) echo "Wildcard CORS is forbidden" >&2; exit 1;; esac
echo "Environment validation passed. Secret values were not printed."
