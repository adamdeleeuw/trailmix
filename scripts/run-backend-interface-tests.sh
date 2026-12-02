#!/usr/bin/env bash
#
# Run backend interface test suites with coverage, in order:
#   1. tests/mock/
#   2. tests/no-mock/
#   3. tests/mock/ + tests/no-mock/
#
# Assumes a Node.js + TypeScript project using Jest, with this layout:
#   backend/
#   ├── src/              source code
#   └── tests/
#       ├── mock/         interface tests with mocks
#       ├── no-mock/      interface tests without mocks
#       └── ...           other test directories
# The tests use a real MongoDB. Unless MONGODB_TEST_URI is set (CI provides its
# own service container), this starts the docker compose `mongo` container.
# Usage:
#   ./scripts/run-backend-interface-tests.sh

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BACKEND_DIR="$ROOT/backend"
MOCK_DIR="$BACKEND_DIR/tests/mock"
NO_MOCK_DIR="$BACKEND_DIR/tests/no-mock"
# Every Jest worker connects to the test MongoDB in beforeAll. On machines with
# many cores, too many workers connect at once and the hooks time out.
JEST_MAX_WORKERS=4

info()  { printf '\033[34m==>\033[0m %s\n' "$*"; }
warn()  { printf '\033[33mWARN:\033[0m %s\n' "$*"; }
die()   { printf '\033[31mERROR:\033[0m %s\n' "$*" >&2; exit 1; }

require_dir() {
  [[ -d "$1" ]] || die "Missing directory: $1"
}

has_test_files() {
  find "$1" -name "$2" -print -quit 2>/dev/null | grep -q .
}

# Jest's HTML coverage report has no title option, so name the run in each
# page's <title> and heading, so screenshots show which report they are.
label_html_report() {
  local title="$1"
  local coverage_dir="$2"

  find "$coverage_dir" -name '*.html' -exec sed -i.bak     -e "s|<title>Code coverage report|<title>$title: code coverage report|"     -e "s|<h1>|<h1>$title: |" {} +
  find "$coverage_dir" -name '*.html.bak' -delete # -i.bak works with both GNU and BSD sed
}

run_interface_tests() {
  local label="$1"
  local title="$2"
  local coverage_dir="$3"
  shift 3
  local -a test_paths=("$@")

  info "Running $label interface tests with coverage (${test_paths[*]})..."
  npm test -- "${test_paths[@]}" --coverage --coverageDirectory="$coverage_dir" --maxWorkers="$JEST_MAX_WORKERS"
  label_html_report "$title" "$coverage_dir"
  print_coverage_table "$title" "$coverage_dir"
  echo
}

# Prints the run's per-file coverage table (written by jest.config.js) under its
# own heading, away from the test output, so it can be screenshotted.
print_coverage_table() {
  local title="$1"
  local table="$2/coverage-table.txt"

  [[ -f "$table" ]] || { warn "No coverage table at $table."; return; }
  echo
  info "$title: coverage by file ($table)"
  cat "$table"
}

# ---------------------------------------------------------------------------
# Prerequisites
# ---------------------------------------------------------------------------
command -v node >/dev/null 2>&1 || die "Node.js not found."
command -v npm  >/dev/null 2>&1 || die "npm not found."

require_dir "$BACKEND_DIR"
[[ -f "$BACKEND_DIR/package.json" ]] || die "Missing $BACKEND_DIR/package.json"
require_dir "$BACKEND_DIR/src"
require_dir "$BACKEND_DIR/tests"

if ! (cd "$BACKEND_DIR" && node -e "const p=require('./package.json'); process.exit(p.scripts?.test ? 0 : 1)"); then
  die "No \"test\" script found in $BACKEND_DIR/package.json (expected Jest)."
fi

has_mock_tests=false
has_no_mock_tests=false

if [[ -d "$MOCK_DIR" ]] && has_test_files "$MOCK_DIR" '*.test.ts'; then
  has_mock_tests=true
elif [[ -d "$MOCK_DIR" ]]; then
  warn "Skipping mocked tests: no files in tests/mock/ (add *.test.ts when ready)."
else
  warn "Skipping mocked tests: tests/mock/ not found yet."
fi

if [[ -d "$NO_MOCK_DIR" ]] && has_test_files "$NO_MOCK_DIR" '*.test.ts'; then
  has_no_mock_tests=true
elif [[ -d "$NO_MOCK_DIR" ]]; then
  die "No test files found in $NO_MOCK_DIR (expected *.test.ts)."
else
  die "Missing directory: $NO_MOCK_DIR"
fi

if [[ "$has_mock_tests" == false && "$has_no_mock_tests" == false ]]; then
  die "No interface tests found under backend/tests/."
fi

if [[ ! -d "$BACKEND_DIR/node_modules" ]]; then
  info "Installing dependencies..."
  ( cd "$BACKEND_DIR" && npm install )
fi

# ---------------------------------------------------------------------------
# Test database
# ---------------------------------------------------------------------------
if [[ -z "${MONGODB_TEST_URI:-}" ]]; then
  command -v docker >/dev/null 2>&1 || die "Docker not found (needed for the test MongoDB)."
  docker info >/dev/null 2>&1       || die "Docker is not running."
  info "Starting the mongo container..."
  ( cd "$ROOT" && docker compose up -d --wait mongo )
fi

# ---------------------------------------------------------------------------
# Run interface test phases
# ---------------------------------------------------------------------------
(
  cd "$BACKEND_DIR"

  if [[ "$has_mock_tests" == true ]]; then
    run_interface_tests "mocked" "Mocked tests" "coverage/mock" "tests/mock/"
  fi

  if [[ "$has_no_mock_tests" == true ]]; then
    run_interface_tests "no-mock" "No-mock tests" "coverage/no-mock" "tests/no-mock/"
  fi

  if [[ "$has_mock_tests" == true && "$has_no_mock_tests" == true ]]; then
    run_interface_tests "all interface" "All tests (mock + no-mock)" "coverage/interface" "tests/mock/" "tests/no-mock/"
  fi
)

info "All backend interface test suites finished."
