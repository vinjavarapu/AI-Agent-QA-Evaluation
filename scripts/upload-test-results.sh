#!/usr/bin/env bash
#
# Upload Surefire JUnit XML to Datadog Test Optimization (CI Visibility).
#
# Safe to call unconditionally: without an API key, without reports, or without
# Node.js it prints why it skipped and exits 0, so the repository stays runnable
# for anyone without Datadog credentials.
#
# Environment:
#   DATADOG_API_KEY  (or DD_API_KEY)  required to upload; a real secret
#   DD_SITE          default datadoghq.com
#   DD_ENV           default local
#   DD_SERVICE       default saucedemo-tests
#   DD_TAGS          e.g. browser:chrome,team:qa
#   REPORTS_DIR      default target/surefire-reports
#   DRY_RUN=1        validate the upload without sending anything
#   STRICT=1         exit non-zero if the upload fails (default: never fail)
#
# Usage:
#   scripts/upload-test-results.sh
#   DD_ENV=ci DD_TAGS=browser:chrome scripts/upload-test-results.sh

set -uo pipefail

REPORTS_DIR="${REPORTS_DIR:-target/surefire-reports}"
SERVICE="${DD_SERVICE:-saucedemo-tests}"
ENVIRONMENT="${DD_ENV:-local}"
SITE="${DD_SITE:-datadoghq.com}"
API_KEY="${DATADOG_API_KEY:-${DD_API_KEY:-}}"

log() { printf '[datadog] %s\n' "$*"; }
skip() { log "skipped: $*"; exit 0; }

[[ -n "$API_KEY" ]] || skip "no API key (set DATADOG_API_KEY)"
[[ -d "$REPORTS_DIR" ]] || skip "no reports at '$REPORTS_DIR' (run 'mvn test' first)"

# Surefire also writes testng-results.xml, which is not JUnit XML and is rejected
# by the uploader. Prefer the TEST-*.xml files; fall back to the directory.
if compgen -G "$REPORTS_DIR/TEST-*.xml" > /dev/null; then
    TARGETS=("$REPORTS_DIR"/TEST-*.xml)
elif compgen -G "$REPORTS_DIR/*.xml" > /dev/null; then
    TARGETS=("$REPORTS_DIR")
else
    skip "no JUnit XML in '$REPORTS_DIR'"
fi

if command -v datadog-ci > /dev/null 2>&1; then
    CLI=(datadog-ci)
elif command -v npx > /dev/null 2>&1; then
    CLI=(npx --yes @datadog/datadog-ci)
else
    skip "datadog-ci not found and npx unavailable (Node.js is required)"
fi

ARGS=(junit upload --service "$SERVICE" --env "$ENVIRONMENT")
[[ -n "${DD_TAGS:-}" ]] && ARGS+=(--tags "$DD_TAGS")
[[ "${DRY_RUN:-0}" == "1" ]] && ARGS+=(--dry-run)

log "service=$SERVICE env=$ENVIRONMENT site=$SITE reports=$REPORTS_DIR dry_run=${DRY_RUN:-0}"

if DATADOG_API_KEY="$API_KEY" DD_API_KEY="$API_KEY" DD_SITE="$SITE" \
        "${CLI[@]}" "${ARGS[@]}" "${TARGETS[@]}"; then
    log "upload complete"
else
    log "upload failed"
    if [[ "${STRICT:-0}" == "1" ]]; then
        exit 1
    fi
    log "build not affected (set STRICT=1 to fail on upload errors)"
fi
