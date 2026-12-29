#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [[ -f ".env" ]]; then
  set -a
  # shellcheck disable=SC1091
  source ".env"
  set +a
elif [[ -f "atlas-credentials.env" ]]; then
  set -a
  # shellcheck disable=SC1091
  source "atlas-credentials.env"
  set +a
fi

if [[ -z "${MONGODB_URI:-}" ]]; then
  echo "ERROR: MONGODB_URI environment variable is not set."
  echo "Set MONGODB_URI in your shell or create .env based on .env.example."
  exit 1
fi

export MONGODB_DATABASE="${MONGODB_DATABASE:-sams_db}"
MVN_BIN="$(command -v mvn || echo "$HOME/.local/share/apache-maven-3.9.9/bin/mvn")"
if [[ ! -x "$MVN_BIN" ]]; then
  echo "ERROR: Maven not found. Install Maven or add it to PATH."
  exit 1
fi

echo "Starting SAMS connected to MongoDB database: ${MONGODB_DATABASE}"
if [[ "${1:-}" == "--seed" ]]; then
  echo "Running with explicit seed profile enabled..."
  exec "$MVN_BIN" spring-boot:run -Dspring-boot.run.profiles=seed
else
  exec "$MVN_BIN" spring-boot:run
fi
