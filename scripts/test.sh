#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

# Always use a fresh virtual display when xvfb-run is available. This avoids
# failing on hosts with a stale DISPLAY value that points to no X server.
if [[ "${MANTIS_TESTS_IN_XVFB:-0}" != "1" ]] && command -v xvfb-run >/dev/null 2>&1; then
  export MANTIS_TESTS_IN_XVFB=1
  exec xvfb-run -a "$0" "$@"
fi

JUNIT_JAR="$("$ROOT_DIR/scripts/ensure-junit.sh")"
MAIN_OUT="$ROOT_DIR/build/junit/main-classes"
TEST_OUT="$ROOT_DIR/build/junit/test-classes"
RUN_ROOT="$(mktemp -d "${TMPDIR:-/tmp}/mantis-junit-tests.XXXXXX")"
trap 'rm -rf "$RUN_ROOT"' EXIT
rm -rf "$MAIN_OUT" "$TEST_OUT"
mkdir -p "$MAIN_OUT" "$TEST_OUT"

case "${OS:-}:${OSTYPE:-}" in
  Windows_NT:*|*:msys*|*:cygwin*)
    CLASSPATH_SEPARATOR=';'
    # javac/java on Windows require native drive-letter paths in classpaths.
    # Git Bash paths such as /c/Users/... are fine for shell operations but can
    # be misparsed inside a Windows classpath, so convert each entry first.
    java_path() { cygpath -aw "$1"; }
    ;;
  *)
    CLASSPATH_SEPARATOR=':'
    java_path() { printf '%s' "$1"; }
    ;;
esac

MAIN_OUT_JAVA="$(java_path "$MAIN_OUT")"
JUNIT_JAR_JAVA="$(java_path "$JUNIT_JAR")"
RES_DIR_JAVA="$(java_path "$ROOT_DIR/res")"

mapfile -d '' MAIN_SOURCES < <(find "$ROOT_DIR/src" -type f -name '*.java' -print0 | sort -z)
mapfile -d '' TEST_SOURCES < <(find "$ROOT_DIR/tests" -type f -name '*.java' -print0 | sort -z)
if ((${#MAIN_SOURCES[@]} == 0 || ${#TEST_SOURCES[@]} == 0)); then
  echo "Expected Java sources under both src/ and tests/." >&2
  exit 1
fi

printf '\n== Compile production sources ==\n'
javac --release 17 -Xlint:all -d "$MAIN_OUT" "${MAIN_SOURCES[@]}"

printf '\n== Compile all test sources ==\n'
javac --release 17 -Xlint:all \
  -cp "$MAIN_OUT_JAVA$CLASSPATH_SEPARATOR$JUNIT_JAR_JAVA" \
  -d "$TEST_OUT" "${TEST_SOURCES[@]}"

# Keep each suite isolated. Legacy tests read res/graphics by relative path;
# other game resources are loaded from ROOT_DIR/res on the classpath.
prepare_test_workdir() {
  local test_class="$1"
  local safe_name="${test_class//./_}"
  local work_dir="$RUN_ROOT/$safe_name"
  mkdir -p "$work_dir/classes" "$work_dir/res"
  cp -a "$MAIN_OUT/." "$work_dir/classes/"
  cp -a "$TEST_OUT/." "$work_dir/classes/"
  cp "$ROOT_DIR/res/graphics" "$work_dir/res/graphics"
  printf '%s\n' "$work_dir"
}

TOTAL_COUNT=0
PASSED_COUNT=0
FAILED_TESTS=()

run_test_command() {
  local work_dir="$1"
  local log_file="$2"
  shift 2
  if command -v timeout >/dev/null 2>&1; then
    (cd "$work_dir" && timeout 90s "$@") >"$log_file" 2>&1
  else
    (cd "$work_dir" && "$@") >"$log_file" 2>&1
  fi
}

printf '\n== Run Card and Gear tests with JUnit 5 ==\n'
JUNIT_TESTS=(
  cardsystem.tests.CardAdvancedMechanicsTest
  cardsystem.tests.CardEffectTest
  cardsystem.tests.CardLoadoutTest
  cardsystem.tests.CardRewardTest
  cardsystem.tests.CardStatusTest
  cardsystem.tests.CardSystemTest
  GearCatalogTest
  GearEquipTest
  GearSaveTest
  GearSellTest
  GearStatTest
)
for test_class in "${JUNIT_TESTS[@]}"; do
  TOTAL_COUNT=$((TOTAL_COUNT + 1))
  work_dir="$(prepare_test_workdir "$test_class")"
  log_file="$work_dir/test.log"
  echo "Running JUnit 5: $test_class ..."
  if run_test_command "$work_dir" "$log_file" \
      java -jar "$JUNIT_JAR_JAVA" execute \
      --class-path "$(java_path "$work_dir/classes")$CLASSPATH_SEPARATOR$RES_DIR_JAVA" \
      --select-class "$test_class" --fail-if-no-tests --details=tree; then
    PASSED_COUNT=$((PASSED_COUNT + 1))
    printf '  PASS %s\n' "$test_class"
  else
    status=$?
    FAILED_TESTS+=("$test_class (JUnit exit $status)")
    printf '  FAIL %s\n' "$test_class"
    cat "$log_file"
  fi
done

printf '\n== Run remaining legacy main() tests ==\n'
LEGACY_TESTS=(
  AutoPauseTest
  BlockFieldTest
  BossFightTest
  BossIntroTest
  CampaignTest
  CountdownSkipTest
  DreadnoughtTest
  EclipsePrimeTest
  EclipseTest
  EffectIntegrationTest
  EnemyTypeTest
  FinalBossAttackTest
  FixEpicRegressionTest
  GachaTest
  HiveWardenTest
  PauseShootingTest
  SetBonusTest
  StageBackgroundTest
  StatusEffectTest
  TutorialStartTest
  TwoHitEnemyTest
  WardenTest
)
for test_class in "${LEGACY_TESTS[@]}"; do
  TOTAL_COUNT=$((TOTAL_COUNT + 1))
  work_dir="$(prepare_test_workdir "$test_class")"
  log_file="$work_dir/test.log"
  echo "Running legacy test: $test_class ..."
  if run_test_command "$work_dir" "$log_file" \
      java -cp "$(java_path "$work_dir/classes")$CLASSPATH_SEPARATOR$RES_DIR_JAVA$CLASSPATH_SEPARATOR$JUNIT_JAR_JAVA" "$test_class"; then
    PASSED_COUNT=$((PASSED_COUNT + 1))
    result_line="$(grep -E 'checks passed|PASS:' "$log_file" | tail -n 1 || true)"
    printf '  PASS %s\n' "${result_line:-$test_class}"
  else
    status=$?
    FAILED_TESTS+=("$test_class (exit $status)")
    printf '  FAIL %s\n' "$test_class"
    cat "$log_file"
  fi
done

printf '\nTest suites: %s/%s passed.\n' "$PASSED_COUNT" "$TOTAL_COUNT"
if ((${#FAILED_TESTS[@]} > 0)); then
  printf 'Failed test suites:\n'
  printf '  - %s\n' "${FAILED_TESTS[@]}"
  exit 1
fi

printf 'All JUnit 5 and legacy test suites passed.\n'
