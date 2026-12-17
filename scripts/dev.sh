#!/usr/bin/env bash
set -eo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
root=$PWD
usage() { printf 'Usage : %s [all|api|front]\n' "$0"; }
mode=${1:-all}
case "$mode" in
  -h|--help) usage; exit 0 ;;
  all|api|front) ;;
  *) usage >&2; exit 2 ;;
esac

prepare_api() {
  if [[ ! -f .env ]]; then
    printf 'Crée le fichier .env à partir de .env.example et renseigne PostgreSQL.\n' >&2
    exit 1
  fi
  set -a
  . ./.env
  [[ ! -f .env.acc ]] || . ./.env.acc
  set +a
  command -v java >/dev/null || { printf 'Java 21 est requis.\n' >&2; exit 1; }
}

prepare_front() {
  if [[ -s "${NVM_DIR:-$HOME/.nvm}/nvm.sh" ]]; then
    . "${NVM_DIR:-$HOME/.nvm}/nvm.sh"
    nvm use
  fi
  command -v npm >/dev/null || { printf 'Node.js et npm sont requis.\n' >&2; exit 1; }
  if [[ ! -x front/node_modules/.bin/vite ]]; then npm --prefix front ci; fi
}

if [[ "$mode" != front ]]; then prepare_api; fi
if [[ "$mode" != api ]]; then prepare_front; fi

if [[ "$mode" == api ]]; then cd api; exec ./mvnw spring-boot:run; fi
if [[ "$mode" == front ]]; then exec npm --prefix front run dev; fi

# Isolate each process group so Ctrl+C also stops Maven's JVM and Vite's children.
command -v setsid >/dev/null || { printf 'Utilise les modes api et front dans deux terminaux.\n' >&2; exit 1; }
pids=()
stop() {
  local pid
  for pid in "${pids[@]}"; do kill -TERM -- "-$pid" 2>/dev/null || true; done
  wait "${pids[@]}" 2>/dev/null || true
}
trap stop EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
(cd "$root/api"; exec setsid ./mvnw spring-boot:run) &
pids+=("$!")
setsid npm --prefix "$root/front" run dev &
pids+=("$!")
wait -n "${pids[@]}"
