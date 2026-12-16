#!/usr/bin/env sh
set -eu

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
LOCK_FILE="/tmp/cuong-cinema-cd.lock"
LOG_FILE="/tmp/cuong-cinema-cd.log"

cd "$SCRIPT_DIR"

# Tranh chay chong cheo giua cac luot cron
exec 9>"$LOCK_FILE"
flock -n 9 || exit 0

IMAGE="$(grep -E '^APP_IMAGE=' .env 2>/dev/null | head -n 1 | cut -d '=' -f 2- | tr -d '\r"' | xargs || true)"
IMAGE="${IMAGE:-ghcr.io/macune/cinema-management:latest}"

OLD_ID="$(docker image inspect -f '{{.Id}}' "$IMAGE" 2>/dev/null || true)"

if ! docker compose pull -q app >> "$LOG_FILE" 2>&1; then
  printf '[%s] Failed to pull %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$IMAGE" >> "$LOG_FILE"
  exit 1
fi

NEW_ID="$(docker image inspect -f '{{.Id}}' "$IMAGE" 2>/dev/null || true)"

# Chua co image moi thi ket thuc im lang (khong xa log)
if [ -n "$NEW_ID" ] && [ "$OLD_ID" = "$NEW_ID" ]; then
  exit 0
fi

docker compose up -d --no-deps app >> "$LOG_FILE" 2>&1
docker image prune -f >/dev/null 2>&1 || true

printf '[%s] Updated cuong-cinema-app (%s -> %s)\n' \
  "$(date '+%Y-%m-%d %H:%M:%S')" \
  "${OLD_ID#sha256:}" \
  "${NEW_ID#sha256:}" >> "$LOG_FILE"
