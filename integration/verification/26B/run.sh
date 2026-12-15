#!/usr/bin/env bash
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
echo "Historical 26B harness; using current 26C regression suite."
exec bash "$here/../26C/run.sh"
