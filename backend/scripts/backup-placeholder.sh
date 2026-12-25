#!/usr/bin/env bash
# SPENDY weekly backup - DOCUMENTED PLACEHOLDER ONLY (Decision D9).
# The local build does not run backups; in production this job runs weekly
# (GitHub Actions, Sunday 03:00 UTC) per Blueprint Section 12.6:
#   1. pg_dump of the PostgreSQL database
#   2. financial checksums (row counts, per-month paisa sums) -> manifest.json
#   3. encrypt with age (passphrase mode) BEFORE anything leaves the runner
#   4. upload as a private-repository artifact, 90-day retention
#   5. restore drill: age -d -> pg_restore -> four verification gates
#      (integrity, checksums, canonical reconciliation, app smoke)
set -euo pipefail
echo "Backup is out of scope for this local build (Decision D9)."
echo "This placeholder documents the production runbook; nothing is executed."
exit 0
