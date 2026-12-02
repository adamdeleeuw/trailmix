#!/usr/bin/env pwsh
<#
Run backend interface test suites with coverage, in order:
  1. tests\mock\
  2. tests\no-mock\
  3. tests\mock\ + tests\no-mock\

Assumes a Node.js + TypeScript project using Jest, with this layout:
  backend\
  ├── src\              source code
  └── tests\
      ├── mock\         interface tests with mocks
      ├── no-mock\      interface tests without mocks
      └── ...           other test directories
Usage:
  .\scripts\run-backend-interface-tests.ps1

NOTE ON EXECUTION POLICY:
  Windows blocks script execution by default. If running this script fails
  with a message about execution policies, either:
    - run once: Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
    - or launch with: pwsh -ExecutionPolicy Bypass -File .\scripts\run-backend-interface-tests.ps1
#>

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$Root = (Resolve-Path (Join-Path (Split-Path -Parent $MyInvocation.MyCommand.Path) '..')).Path
$BackendDir = Join-Path $Root 'backend'
$MockDir = Join-Path $BackendDir 'tests\mock'
$NoMockDir = Join-Path $BackendDir 'tests\no-mock'
# Every Jest worker connects to the test MongoDB in beforeAll. On machines with
# many cores, too many workers connect at once and the hooks time out.
$JestMaxWorkers = 4

function Info($msg) { Write-Host "==> $msg" -ForegroundColor Blue }
function Warn($msg) { Write-Host "WARN: $msg" -ForegroundColor Yellow }
function Die($msg)  { Write-Host "ERROR: $msg" -ForegroundColor Red; exit 1 }

function RequireDir($path) {
    if (-not (Test-Path $path -PathType Container)) { Die "Missing directory: $path" }
}

function HasTestFiles($dir, $pattern) {
    if (-not (Test-Path $dir)) { return $false }
    $match = Get-ChildItem -Path $dir -Filter $pattern -Recurse -File -ErrorAction SilentlyContinue |
        Select-Object -First 1
    return [bool]$match
}

# Jest's HTML coverage report has no title option, so name the run in each
# page's <title> and heading, so screenshots show which report they are.
function Set-HtmlReportTitle($title, $coverageDir) {
    foreach ($file in Get-ChildItem $coverageDir -Recurse -Filter '*.html') {
        $html = [IO.File]::ReadAllText($file.FullName)
        $html = $html.Replace('<title>Code coverage report', "<title>${title}: code coverage report")
        $html = $html.Replace('<h1>', "<h1>${title}: ")
        [IO.File]::WriteAllText($file.FullName, $html)
    }
}

function Run-InterfaceTests($label, $title, $coverageDir, [string[]]$testPaths) {
    Info "Running $label interface tests with coverage ($($testPaths -join ' '))..."
    npm test -- @testPaths --coverage "--coverageDirectory=$coverageDir" "--maxWorkers=$JestMaxWorkers"
    if ($LASTEXITCODE -ne 0) { Die "$label interface tests failed." }
    Set-HtmlReportTitle $title $coverageDir
    Show-CoverageTable $title $coverageDir
    Write-Host ""
}

# Prints the run's per-file coverage table (written by jest.config.js) under its
# own heading, away from the test output, so it can be screenshotted.
function Show-CoverageTable($title, $coverageDir) {
    $table = Join-Path $coverageDir 'coverage-table.txt'
    if (-not (Test-Path $table)) { Warn "No coverage table at $table."; return }
    Write-Host ""
    Info "${title}: coverage by file ($table)"
    Get-Content $table | Write-Host
}

# ---------------------------------------------------------------------------
# Prerequisites
# ---------------------------------------------------------------------------

if (-not (Get-Command node -ErrorAction SilentlyContinue)) { Die "Node.js not found." }
if (-not (Get-Command npm -ErrorAction SilentlyContinue))  { Die "npm not found." }

RequireDir $BackendDir
$packageJson = Join-Path $BackendDir 'package.json'
if (-not (Test-Path $packageJson)) { Die "Missing $packageJson" }
RequireDir (Join-Path $BackendDir 'src')
RequireDir (Join-Path $BackendDir 'tests')

$pkg = Get-Content $packageJson -Raw | ConvertFrom-Json
$hasTestScript = $false
if ($null -ne $pkg.scripts) {
    $hasTestScript = $null -ne $pkg.scripts.test
}
if (-not $hasTestScript) {
    Die "No `"test`" script found in $packageJson (expected Jest)."
}

$hasMockTests = $false
$hasNoMockTests = $false

if ((Test-Path $MockDir) -and (HasTestFiles $MockDir '*.test.ts')) {
    $hasMockTests = $true
}
elseif (Test-Path $MockDir) {
    Warn "Skipping mocked tests: no files in tests\mock\ (add *.test.ts when ready)."
}
else {
    Warn "Skipping mocked tests: tests\mock\ not found yet."
}

if ((Test-Path $NoMockDir) -and (HasTestFiles $NoMockDir '*.test.ts')) {
    $hasNoMockTests = $true
}
elseif (Test-Path $NoMockDir) {
    Die "No test files found in $NoMockDir (expected *.test.ts)."
}
else {
    Die "Missing directory: $NoMockDir"
}

if (-not $hasMockTests -and -not $hasNoMockTests) {
    Die "No interface tests found under backend\tests\."
}

if (-not (Test-Path (Join-Path $BackendDir 'node_modules'))) {
    Info "Installing dependencies..."
    Push-Location $BackendDir
    try {
        npm install
        if ($LASTEXITCODE -ne 0) { Die "npm install failed." }
    }
    finally {
        Pop-Location
    }
}

# ---------------------------------------------------------------------------
# Test database
# ---------------------------------------------------------------------------

if (-not $env:MONGODB_TEST_URI) {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { Die "Docker not found (needed for the test MongoDB)." }
    docker info *> $null
    if ($LASTEXITCODE -ne 0) { Die "Docker is not running." }
    Info "Starting the mongo container..."
    Push-Location $Root
    try {
        docker compose up -d --wait mongo
        if ($LASTEXITCODE -ne 0) { Die "Couldn't start the mongo container." }
    }
    finally {
        Pop-Location
    }
}

# ---------------------------------------------------------------------------
# Run interface test phases
# ---------------------------------------------------------------------------

Push-Location $BackendDir
try {
    if ($hasMockTests) {
        Run-InterfaceTests 'mocked' 'Mocked tests' 'coverage/mock' @('tests/mock/')
    }

    if ($hasNoMockTests) {
        Run-InterfaceTests 'no-mock' 'No-mock tests' 'coverage/no-mock' @('tests/no-mock/')
    }

    if ($hasMockTests -and $hasNoMockTests) {
        Run-InterfaceTests 'all interface' 'All tests (mock + no-mock)' 'coverage/interface' @('tests/mock/', 'tests/no-mock/')
    }
}
finally {
    Pop-Location
}

Info "All backend interface test suites finished."
