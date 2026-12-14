#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/../.."

frontend_dir="$PWD/next/frontend"
backend_jar="$PWD/next/backend/build/libs/vfu-next-backend.jar"
compose=(docker compose -f next/compose.yaml)
database_started=false
backend_pid=
frontend_pid=

port_is_open() {
  ( : <"/dev/tcp/127.0.0.1/$1" ) 2>/dev/null
}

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

for port in 5173 "${SERVER_PORT:-8081}"; do
  if port_is_open "$port"; then
    printf 'Port %s används redan. Om portalen redan körs finns den på http://127.0.0.1:5173/. Stoppa den tidigare körningen för att starta om.\n' "$port" >&2
    exit 1
  fi
done

if [[ ! -x "$frontend_dir/node_modules/.bin/vite" ]]; then
  npm --prefix "$frontend_dir" ci
fi
bash ./gradlew -p next/backend bootJar --console=plain

if [[ -z "${VFU_DB_URL:-}" ]]; then
  if port_is_open 5433; then
    printf '%s\n' 'Använder PostgreSQL på 127.0.0.1:5433.'
  elif docker compose version >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
    if [[ -z "$("${compose[@]}" ps --status running -q db)" ]]; then
      database_started=true
    fi
    "${compose[@]}" up -d --wait db
  else
    printf '%s\n' 'Docker Compose är inte tillgängligt. Ange VFU_DB_URL för att använda en PostgreSQL som redan körs.' >&2
    export VFU_DB_MIGRATE="${VFU_DB_MIGRATE:-false}"
  fi
fi

if [[ -z "${VFU_DB_URL:-}" && "${VFU_DB_MIGRATE:-true}" == true ]]; then
  export VFU_DEV_ACCOUNTS=true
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
