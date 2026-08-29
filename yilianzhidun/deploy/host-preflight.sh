#!/usr/bin/env bash
set -euo pipefail

echo "== Host =="
grep -E '^(NAME|VERSION|VERSION_ID)=' /etc/os-release
arch="$(uname -m)"
[[ "${arch}" == "x86_64" || "${arch}" == "aarch64" ]] || { echo "Unsupported architecture: ${arch}" >&2; exit 1; }

available_kb="$(awk '/MemAvailable/ {print $2}' /proc/meminfo)"
(( available_kb >= 3000000 )) || echo "WARNING: less than 3 GB memory is currently available; build images one at a time or add swap."
available_mb="$(df -Pm . | awk 'NR==2 {print $4}')"
(( available_mb >= 20480 )) || { echo "At least 20 GB free disk space is required" >&2; exit 1; }

for command in docker openssl curl; do
  command -v "${command}" >/dev/null || { echo "Missing command: ${command}" >&2; exit 1; }
done
docker compose version
docker info >/dev/null

for port in 80 443; do
  if ss -lnt "sport = :${port}" | tail -n +2 | grep -q .; then
    echo "WARNING: TCP ${port} is already occupied. Stop the existing service before deployment."
  fi
done

echo "Host preflight passed for deployment target 124.221.246.197."
