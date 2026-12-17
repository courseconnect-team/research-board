#!/usr/bin/env bash
# Runs the Research Board locally: the API and the website, with their output
# in this terminal. Ctrl+C stops everything.
#
#   ./dev.sh             API on the shared dev database in Cloud SQL
#                        (research_board_dev), real Firebase sign-in.
#   ./dev.sh --emulator  Fully offline: throwaway Postgres (data resets each
#                        run) and the Firebase Auth emulator.
#
# The dev database is separate from production's (research_board): nothing
# here reads or writes the live site's data. Local runs send no emails.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
GCP_PROJECT=research-board-prod
DB_INSTANCE="$GCP_PROJECT:us-east1:research-board-db"

MODE=cloud
case "${1:-}" in
  "") ;;
  --emulator) MODE=emulator ;;
  -h|--help) sed -n '2,11p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
  *) echo "Unknown option: $1 (try --help)" >&2; exit 1 ;;
esac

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

if [[ $MODE == cloud ]]; then
  command -v gcloud >/dev/null || die "gcloud not found. Install it: https://cloud.google.com/sdk/docs/install"
  # The API's Cloud SQL connector signs in with these credentials.
  gcloud auth application-default print-access-token >/dev/null 2>&1 \
    || die "No Google credentials for the database connector. Run:  gcloud auth application-default login"
  echo "${yellow}• Fetching the dev database password from Secret Manager${reset}"
  DB_PASSWORD="$(gcloud secrets versions access latest --secret db-password-dev --project "$GCP_PROJECT" 2>/dev/null)" \
    || die "Couldn't read secret db-password-dev in $GCP_PROJECT. Ask an owner for Secret Manager access."
  ports=(8080 3000)
else
  command -v firebase >/dev/null || die "Firebase CLI not found. Install it with: npm i -g firebase-tools"
  ports=(9099 8080 3000)
fi

for port in "${ports[@]}"; do
  if (exec 3<>"/dev/tcp/127.0.0.1/$port") 2>/dev/null; then
    die "Port $port is already in use. Stop whatever is running there (or an earlier ./dev.sh) and try again."
  fi
done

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

echo "${bold}Starting Research Board locally ($MODE)…${reset}"

if [[ $MODE == cloud ]]; then
  # Real sign-in: the research-board-prod Firebase project (localhost is an
  # authorized domain). These env vars override anything in web/.env.local.
  run "api " "$blue" "$ROOT/api" env \
    DB_URL="jdbc:postgresql:///research_board_dev?cloudSqlInstance=$DB_INSTANCE&socketFactory=com.google.cloud.sql.postgres.SocketFactory" \
    DB_USERNAME=research_board_dev DB_PASSWORD="$DB_PASSWORD" \
    SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=3 \
    FIREBASE_PROJECT_ID="$GCP_PROJECT" \
    BOOTSTRAP_ADMIN_EMAIL="${DEV_ADMIN_EMAIL:-cbobda@ece.ufl.edu}" \
    ./gradlew --no-daemon --console=plain bootRun
  run "web " "$green" "$ROOT/web" env \
    NEXT_PUBLIC_FIREBASE_API_KEY=AIzaSyB7HQ4eahTxesL3zW9CKR-Fs-6-wAVYJO8 \
    NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN="$GCP_PROJECT.firebaseapp.com" \
    NEXT_PUBLIC_FIREBASE_PROJECT_ID="$GCP_PROJECT" \
    NEXT_PUBLIC_FIREBASE_APP_ID=1:11895226768:web:1b21a0926123b2fef2b315 \
    NEXT_PUBLIC_FIREBASE_AUTH_EMULATOR_HOST= \
    NEXT_PUBLIC_API_URL=http://localhost:8080/api/v1 \
    npm run dev -- -p 3000
  checks=(http://localhost:8080/actuator/health http://localhost:3000/signin)
else
  run "auth" "$magenta" "$ROOT" firebase emulators:start --only auth --project demo-research-board
  run "api " "$blue" "$ROOT/api" env FIREBASE_PROJECT_ID=demo-research-board BOOTSTRAP_ADMIN_EMAIL=admin@test.edu \
    ./gradlew --no-daemon --console=plain bootTestRun --args='--spring.profiles.active=emulator'
  run "web " "$green" "$ROOT/web" env \
    NEXT_PUBLIC_FIREBASE_API_KEY=fake-api-key \
    NEXT_PUBLIC_FIREBASE_AUTH_DOMAIN=localhost \
    NEXT_PUBLIC_FIREBASE_PROJECT_ID=demo-research-board \
    NEXT_PUBLIC_FIREBASE_APP_ID=demo \
    NEXT_PUBLIC_FIREBASE_AUTH_EMULATOR_HOST=127.0.0.1:9099 \
    NEXT_PUBLIC_API_URL=http://localhost:8080/api/v1 \
    npm run dev -- -p 3000
  checks=(http://127.0.0.1:9099/ http://localhost:8080/actuator/health http://localhost:3000/signin)
fi

# --- Wait until everything answers -------------------------------------------

ready() { curl -sf -o /dev/null --max-time 2 "$1"; }
all_ready() { for url in "${checks[@]}"; do ready "$url" || return 1; done; }

for _ in $(seq 1 180); do
  if all_ready; then
    echo
    echo "${bold}${green}✓ Research Board is running${reset}"
    echo "  Website   ${bold}http://localhost:3000${reset}"
    echo "  API docs  http://localhost:8080/swagger-ui.html"
    echo
    if [[ $MODE == cloud ]]; then
      echo "  • Database: ${bold}research_board_dev${reset} in Cloud SQL (shared dev data, not production)."
      echo "  • Sign-in is real Firebase: use a real email to verify it or reset passwords."
      echo "  • ${bold}${DEV_ADMIN_EMAIL:-cbobda@ece.ufl.edu}${reset} becomes admin once verified (set DEV_ADMIN_EMAIL to change)."
      echo "  • Emails the API sends (decisions, faculty requests) are not delivered locally."
    else
      echo "  • Sign up with any made-up email (no real emails are sent)."
      echo "  • To be admin: sign up as ${bold}admin@test.edu${reset}, open the verification link"
      echo "    printed on an ${magenta}[auth]${reset} line, then sign out and back in."
      echo "  • Data resets every time you restart this script."
    fi
    echo "  • Press ${bold}Ctrl+C${reset} to stop everything."
    echo
    break
  fi
  for pid in ${pids[@]+"${pids[@]}"}; do kill -0 "$pid" 2>/dev/null || die "A server exited during startup; see its output above."; done
  sleep 2
done

wait
