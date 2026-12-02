#!/usr/bin/env bash
#
# Run backend NFR tests in backend/tests/nfr/
#
# Usage:
#   ./scripts/run-backend-nfr-tests.sh

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BACKEND_DIR="$ROOT/backend"
NFR_DIR="$BACKEND_DIR/tests/nfr"

info() { printf '\033[34m==>\033[0m %s\n' "$*"; }
warn() { printf '\033[33mWARN:\033[0m %s\n' "$*"; }
die()  { printf '\033[31mERROR:\033[0m %s\n' "$*" >&2; exit 1; }

has_test_files() {
  find "$1" -name "$2" -print -quit 2>/dev/null | grep -q .
}

# ---------------------------------------------------------------------------
# Discover backend NFR tests
# ---------------------------------------------------------------------------
if [[ -d "$NFR_DIR" ]] && has_test_files "$NFR_DIR" '*.test.ts'; then
  :
elif [[ -d "$NFR_DIR" ]]; then
  warn "Skipping backend NFR tests: no *.test.ts files in backend/tests/nfr/ yet."
  exit 0
else
  warn "Skipping backend NFR tests: backend/tests/nfr/ not found yet."
  exit 0
fi

command -v node >/dev/null 2>&1 || die "Node.js not found."
command -v npm  >/dev/null 2>&1 || die "npm not found."

if [[ ! -d "$BACKEND_DIR/node_modules" ]]; then
  info "Installing backend dependencies ..."
  ( cd "$BACKEND_DIR" && npm install )
fi

# ---------------------------------------------------------------------------
# Test database: the NFR tests use a real MongoDB. Unless MONGODB_TEST_URI is
# set (CI provides its own service container), start the docker compose mongo.
# ---------------------------------------------------------------------------
if [[ -z "${MONGODB_TEST_URI:-}" ]]; then
  command -v docker >/dev/null 2>&1 || die "Docker not found (needed for the test MongoDB)."
  docker info >/dev/null 2>&1       || die "Docker is not running."
  info "Starting the mongo container..."
  ( cd "$ROOT" && docker compose up -d --wait mongo )
fi

# Coverage is reported by the interface test runs, so it's off here.
info "Running backend NFR tests (tests/nfr/) ..."
( cd "$BACKEND_DIR" && npm test -- tests/nfr/ --coverage=false )

echo
info "Backend NFR tests finished."
