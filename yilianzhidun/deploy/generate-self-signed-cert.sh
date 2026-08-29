#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="${PROJECT_DIR}/.env.production"
CERT_DIR="${PROJECT_DIR}/deploy/certs"

if [[ ! -f "${ENV_FILE}" ]]; then
  echo "Missing ${ENV_FILE}. Copy .env.production.example first." >&2
  exit 1
fi

set -a
source "${ENV_FILE}"
set +a
: "${PUBLIC_HOST:?PUBLIC_HOST is required}"

mkdir -p "${CERT_DIR}"
openssl req -x509 -nodes -newkey rsa:3072 -sha256 -days 365 \
  -keyout "${CERT_DIR}/server.key" \
  -out "${CERT_DIR}/server.crt" \
  -subj "/C=CN/O=Medical Emergency Agent/CN=${PUBLIC_HOST}" \
  -addext "subjectAltName=IP:${PUBLIC_HOST}"
chmod 600 "${CERT_DIR}/server.key"
echo "Created a development-only certificate for ${PUBLIC_HOST}."
