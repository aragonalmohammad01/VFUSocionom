#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/../.."

frontend_dir="$PWD/next/frontend"
backend_jar="$PWD/next/backend/build/libs/vfu-next-backend.jar"
compose=(docker compose -f next/compose.yaml)
database_started=false
backend_pid=
frontend_pid=

cleanup() {
  trap '' INT TERM
  for pid in "$frontend_pid" "$backend_pid"; do
    if [[ -n "$pid" ]]; then
      kill "$pid" 2>/dev/null || true
      wait "$pid" 2>/dev/null || true
    fi
  done
  if [[ "$database_started" == true ]]; then
    "${compose[@]}" stop db
  fi
}

trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

if [[ ! -x "$frontend_dir/node_modules/.bin/vite" ]]; then
  npm --prefix "$frontend_dir" ci
fi
bash ./gradlew -p next/backend bootJar --console=plain

if [[ -z "${VFU_DB_URL:-}" ]]; then
  if docker compose version >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
    if [[ -z "$("${compose[@]}" ps --status running -q db)" ]]; then
      database_started=true
    fi
    "${compose[@]}" up -d --wait db
  else
    printf '%s\n' 'Docker Compose är inte tillgängligt. Databasfunktioner kräver en lokal PostgreSQL som redan körs.' >&2
  fi
fi

java -jar "$backend_jar" &
backend_pid=$!

(
  cd "$frontend_dir"
  exec ./node_modules/.bin/vite
) &
frontend_pid=$!

# macOS ships Bash 3.2, whose wait command only accepts one PID.
while kill -0 "$frontend_pid" 2>/dev/null && kill -0 "$backend_pid" 2>/dev/null; do
  sleep 1
done

if ! kill -0 "$frontend_pid" 2>/dev/null; then
  wait "$frontend_pid"
else
  wait "$backend_pid"
fi
