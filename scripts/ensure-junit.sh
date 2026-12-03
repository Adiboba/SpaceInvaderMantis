#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
JUNIT_VERSION="${JUNIT_VERSION:-1.10.2}"
JUNIT_JAR="${JUNIT_JAR:-$ROOT/lib/junit-platform-console-standalone-${JUNIT_VERSION}.jar}"

if [[ ! -s "$JUNIT_JAR" ]]; then
  mkdir -p "$(dirname -- "$JUNIT_JAR")"
  URL="https://repo.maven.apache.org/maven2/org/junit/platform/junit-platform-console-standalone/${JUNIT_VERSION}/junit-platform-console-standalone-${JUNIT_VERSION}.jar"
  TEMP_JAR="${JUNIT_JAR}.tmp"
  trap 'rm -f "$TEMP_JAR"' EXIT
  echo "Downloading JUnit 5 Console Standalone ${JUNIT_VERSION}..." >&2
  curl --fail --location --retry 3 --output "$TEMP_JAR" "$URL"
  mv "$TEMP_JAR" "$JUNIT_JAR"
  trap - EXIT
fi

if ! java -jar "$JUNIT_JAR" --help >/dev/null 2>&1; then
  echo "Invalid JUnit JAR: $JUNIT_JAR" >&2
  exit 1
fi

printf '%s\n' "$JUNIT_JAR"
