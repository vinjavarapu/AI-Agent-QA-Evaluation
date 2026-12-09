# Upload Surefire JUnit XML to Datadog Test Optimization (CI Visibility).
#
# PowerShell counterpart of upload-test-results.sh, with the same contract:
# without an API key, without reports, or without Node.js it prints why it
# skipped and exits 0, so the repository stays runnable without credentials.
#
# Environment:
#   DATADOG_API_KEY (or DD_API_KEY)  required to upload; a real secret
#   DD_SITE, DD_ENV, DD_SERVICE, DD_TAGS, REPORTS_DIR
#   DRY_RUN=1  validate without sending anything
#   STRICT=1   exit non-zero if the upload fails (default: never fail)
#
# Usage: powershell -File scripts\upload-test-results.ps1

$ErrorActionPreference = 'Continue'

function Write-Log([string]$Message) { Write-Host "[datadog] $Message" }
function Skip([string]$Message) { Write-Log "skipped: $Message"; exit 0 }

$ReportsDir = if ($env:REPORTS_DIR) { $env:REPORTS_DIR } else { 'target/surefire-reports' }
$Service    = if ($env:DD_SERVICE)   { $env:DD_SERVICE }   else { 'saucedemo-tests' }
$Environment = if ($env:DD_ENV)      { $env:DD_ENV }       else { 'local' }
$Site       = if ($env:DD_SITE)      { $env:DD_SITE }      else { 'datadoghq.com' }
$ApiKey     = if ($env:DATADOG_API_KEY) { $env:DATADOG_API_KEY } elseif ($env:DD_API_KEY) { $env:DD_API_KEY } else { '' }

if (-not $ApiKey) { Skip 'no API key (set DATADOG_API_KEY)' }
if (-not (Test-Path $ReportsDir -PathType Container)) { Skip "no reports at '$ReportsDir' (run 'mvn test' first)" }

# Surefire also writes testng-results.xml, which is not JUnit XML and is rejected
# by the uploader. Prefer the TEST-*.xml files; fall back to the directory.
$JUnitFiles = @(Get-ChildItem -Path $ReportsDir -Filter 'TEST-*.xml' -ErrorAction SilentlyContinue)
if ($JUnitFiles.Count -gt 0) {
    $Targets = @($JUnitFiles | ForEach-Object { $_.FullName })
} elseif (Get-ChildItem -Path $ReportsDir -Filter '*.xml' -ErrorAction SilentlyContinue) {
    $Targets = @($ReportsDir)
} else {
    Skip "no JUnit XML in '$ReportsDir'"
}

if (Get-Command datadog-ci -ErrorAction SilentlyContinue) {
    $Exe = 'datadog-ci'; $Prefix = @()
} elseif (Get-Command npx -ErrorAction SilentlyContinue) {
    $Exe = 'npx'; $Prefix = @('--yes', '@datadog/datadog-ci')
} else {
    Skip 'datadog-ci not found and npx unavailable (Node.js is required)'
}

$CliArgs = @('junit', 'upload', '--service', $Service, '--env', $Environment)
if ($env:DD_TAGS) { $CliArgs += @('--tags', $env:DD_TAGS) }
if ($env:DRY_RUN -eq '1') { $CliArgs += '--dry-run' }
$CliArgs += $Targets

Write-Log "service=$Service env=$Environment site=$Site reports=$ReportsDir dry_run=$(if ($env:DRY_RUN) { $env:DRY_RUN } else { '0' })"

$env:DATADOG_API_KEY = $ApiKey
$env:DD_API_KEY = $ApiKey
$env:DD_SITE = $Site

& $Exe @($Prefix + $CliArgs)
if ($LASTEXITCODE -eq 0) {
    Write-Log 'upload complete'
} else {
    Write-Log "upload failed (exit $LASTEXITCODE)"
    if ($env:STRICT -eq '1') { exit $LASTEXITCODE }
    Write-Log 'build not affected (set STRICT=1 to fail on upload errors)'
}
