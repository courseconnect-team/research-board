#!/usr/bin/env bash
# Runs the whole Research Board locally: Firebase Auth emulator, the API and
# the website, with their output in this terminal. Ctrl+C stops all three.
#
#   ./dev.sh
#
# No real Firebase project or database is used: the API runs on a throwaway
# Postgres (data resets each run) and sign-in goes through the emulator.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ID=demo-research-board
ADMIN_EMAIL=admin@test.edu

red=$'\e[31m'; green=$'\e[32m'; yellow=$'\e[33m'; blue=$'\e[34m'; magenta=$'\e[35m'; bold=$'\e[1m'; reset=$'\e[0m'
die() { echo "${red}✗ $*${reset}" >&2; exit 1; }

# --- Prerequisites ----------------------------------------------------------

# Java 21: use JAVA_HOME if it already points at 21, otherwise look for one.
java_major() { "$1/bin/java" -version 2>&1 | sed -nE 's/.*version "([0-9]+).*/\1/p' | head -1; }
if [[ -z "${JAVA_HOME:-}" || "$(java_major "$JAVA_HOME" 2>/dev/null)" != 21 ]]; then
  JAVA_HOME=""
  for dir in /usr/lib/jvm/java-21-openjdk /usr/lib/jvm/java-21-* /usr/lib/jvm/*21* /Library/Java/JavaVirtualMachines/*21*/Contents/Home; do
    if [[ -x "$dir/bin/java" && "$(java_major "$dir")" == 21 ]]; then JAVA_HOME="$dir"; break; fi
  done
  [[ -n "$JAVA_HOME" ]] || die "Java 21 not found. Install it, or set JAVA_HOME to a Java 21 install."
fi
export JAVA_HOME

command -v node >/dev/null || die "Node.js not found. Install Node 20 or newer."
command -v firebase >/dev/null || die "Firebase CLI not found. Install it with: npm i -g firebase-tools"

for port in 9099 8080 3000; do
  if (exec 3<>"/dev/tcp/127.0.0.1/$port") 2>/dev/null; then
    die "Port $port is already in use. Stop whatever is running there (or an earlier ./dev.sh) and try again."
  fi
done

# --- First-run setup --------------------------------------------------------

if [[ ! -f "$ROOT/web/.env.local" ]]; then
  echo "${yellow}• Creating web/.env.local (emulator settings)${reset}"
  cat > "$ROOT/web/.env.local" <<EOF
NEXT_PUBLIC_FIREBASE_API_KEY=fake-api-key
NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN=localhost
NEXT_PUBLIC_FIREBASE_PROJECT_ID=$PROJECT_ID
NEXT_PUBLIC_FIREBASE_APP_ID=demo
NEXT_PUBLIC_FIREBASE_AUTH_EMULATOR_HOST=127.0.0.1:9099
NEXT_PUBLIC_API_URL=http://localhost:8080/api/v1
EOF
fi

if [[ ! -d "$ROOT/web/node_modules" ]]; then
  echo "${yellow}• Installing web dependencies (first run only)${reset}"
  (cd "$ROOT/web" && npm install --no-audit --no-fund)
fi

# --- Start everything -------------------------------------------------------

pids=()
set -m # each background job gets its own process group, so it can be stopped as a whole
cleanup() {
  trap - INT TERM EXIT
  echo
  echo "${yellow}• Stopping…${reset}"
  for pid in ${pids[@]+"${pids[@]}"}; do kill -TERM -- "-$pid" 2>/dev/null || true; done
  wait 2>/dev/null || true
  echo "${green}✓ Stopped${reset}"
}
trap cleanup INT TERM EXIT

# Runs a command in the background with each output line labelled.
run() {
  local label="$1" color="$2" dir="$3"; shift 3
  ( cd "$dir" && "$@" 2>&1 | awk -v p="$color[$label]$reset " '{ print p $0; fflush() }' ) &
  pids+=("$!")
}

echo "${bold}Starting Research Board locally…${reset}"
run "auth" "$magenta" "$ROOT" firebase emulators:start --only auth --project "$PROJECT_ID"
run "api " "$blue" "$ROOT/api" env FIREBASE_PROJECT_ID="$PROJECT_ID" BOOTSTRAP_ADMIN_EMAIL="$ADMIN_EMAIL" \
  ./gradlew --no-daemon --console=plain bootTestRun --args='--spring.profiles.active=emulator'
run "web " "$green" "$ROOT/web" npm run dev -- -p 3000

# --- Wait until all three answer ---------------------------------------------

ready() { curl -sf -o /dev/null --max-time 2 "$1"; }
for _ in $(seq 1 180); do
  if ready http://127.0.0.1:9099/ && ready http://localhost:8080/actuator/health && ready http://localhost:3000/signin; then
    cat <<EOF

${bold}${green}✓ Research Board is running${reset}
  Website   ${bold}http://localhost:3000${reset}
  API docs  http://localhost:8080/swagger-ui.html

  • Sign up with any made-up email (no real emails are sent).
  • To be admin: sign up as ${bold}$ADMIN_EMAIL${reset}, open the verification link
    printed on an ${magenta}[auth]${reset} line, then sign out and back in.
  • Data resets every time you restart this script.
  • Press ${bold}Ctrl+C${reset} to stop everything.

EOF
    break
  fi
  for pid in ${pids[@]+"${pids[@]}"}; do kill -0 "$pid" 2>/dev/null || die "A server exited during startup; see its output above."; done
  sleep 2
done

wait
