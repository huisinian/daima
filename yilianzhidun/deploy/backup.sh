#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BACKUP_DIR="${BACKUP_DIR:-${PROJECT_DIR}/backups}"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
mkdir -p "${BACKUP_DIR}"
chmod 700 "${BACKUP_DIR}"

set -a
source "${PROJECT_DIR}/.env.production"
set +a

docker compose --env-file "${PROJECT_DIR}/.env.production" -f "${PROJECT_DIR}/docker-compose.prod.yml" \
  exec -T mysql mysqldump --single-transaction --routines --triggers -u"${MYSQL_USER}" -p"${MYSQL_PASSWORD}" "${MYSQL_DATABASE}" \
  | gzip -9 > "${BACKUP_DIR}/mysql-${STAMP}.sql.gz"

docker run --rm -v medical-emergency-agent_minio_data:/source:ro -v "${BACKUP_DIR}:/backup" alpine \
  tar -czf "/backup/minio-${STAMP}.tar.gz" -C /source .
docker run --rm -v medical-emergency-agent_vault_data:/source:ro -v "${BACKUP_DIR}:/backup" alpine \
  tar -czf "/backup/vault-${STAMP}.tar.gz" -C /source .

find "${BACKUP_DIR}" -type f -mtime +7 -delete
echo "Encrypted off-server copy is still required. Local backup created at ${BACKUP_DIR}."
