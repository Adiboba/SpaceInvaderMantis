#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

# CI uses a virtual display for Swing tests. Re-enter through Bash so the
# script also works when executable-bit metadata is absent (ZIP/Windows).
if [[ "${MANTIS_TESTS_IN_XVFB:-0}" != "1" ]] && command -v xvfb-run >/dev/null 2>&1; then
  export MANTIS_TESTS_IN_XVFB=1
  exec xvfb-run -a bash "$0" "$@"
fi

# Invoke the bootstrap through Bash for Windows Git Bash compatibility.
JUNIT_JAR="$(bash "$ROOT_DIR/scripts/ensure-junit.sh")"
MAIN_OUT="$ROOT_DIR/build/junit/main-classes"
TEST_OUT="$ROOT_DIR/build/junit/test-classes"
RUN_ROOT="$(mktemp -d "${TMPDIR:-/tmp}/mantis-junit-tests.XXXXXX")"
trap 'rm -rf "$RUN_ROOT"' EXIT
rm -rf "$MAIN_OUT" "$TEST_OUT"
mkdir -p "$MAIN_OUT" "$TEST_OUT"

case "${OS:-}:${OSTYPE:-}" in
  Windows_NT:*|*:msys*|*:cygwin*)
    CLASSPATH_SEPARATOR=';'
    # Convert each entry to a native drive-letter path before passing it to
    # the Windows java/javac executables from Git Bash.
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

# Keep each test class isolated in its own working directory and JVM. Existing
# tests exercise global game singletons and some use relative save/resource paths.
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

run_test_command() {
  local work_dir="$1"
  local log_file="$2"
  shift 2
  if command -v timeout >/dev/null 2>&1; then
    (cd "$work_dir" && timeout --kill-after=5s 60s "$@") >"$log_file" 2>&1
  else
    (cd "$work_dir" && "$@") >"$log_file" 2>&1
  fi
}

# All 27 executable test classes in the current branch are JUnit 5 tests. CardTestSupport is a helper,
# not a test class, and is compiled with the rest of tests/.
JUNIT_TESTS=(
  AutoPauseTest
  BlockFieldTest
  BossFightTest
  BossIntroTest
  CampaignTest
  cardsystem.tests.CardAdvancedMechanicsTest
  cardsystem.tests.CardEffectTest
  cardsystem.tests.CardLoadoutTest
  cardsystem.tests.CardRewardTest
  cardsystem.tests.CardStatusTest
  cardsystem.tests.CardSystemTest
  CountdownSkipTest
  DreadnoughtTest
  EffectIntegrationTest
  EnemyTypeTest
  FinalBossAttackTest
  FixEpicRegressionTest
  GachaTest
  GearCatalogTest
  GearEquipTest
  GearSaveTest
  GearSellTest
  PauseShootingTest
  SetBonusTest
  StatusEffectTest
  TutorialStartTest
  TwoHitEnemyTest
)

TOTAL_COUNT=0
PASSED_COUNT=0
FAILED_TESTS=()
printf '\n== Run all test classes with JUnit 5 ==\n'
for test_class in "${JUNIT_TESTS[@]}"; do
  TOTAL_COUNT=$((TOTAL_COUNT + 1))
  work_dir="$(prepare_test_workdir "$test_class")"
  log_file="$work_dir/test.log"
  test_start=$SECONDS
  echo "Running JUnit 5: $test_class ..."
  if run_test_command "$work_dir" "$log_file" \
      java -jar "$JUNIT_JAR_JAVA" execute \
      --class-path "$(java_path "$work_dir/classes")$CLASSPATH_SEPARATOR$RES_DIR_JAVA" \
      --select-class "$test_class" --fail-if-no-tests --details=tree; then
    PASSED_COUNT=$((PASSED_COUNT + 1))
    printf '  PASS %s (%ss)\n' "$test_class" "$((SECONDS - test_start))"
  else
    status=$?
    FAILED_TESTS+=("$test_class (JUnit exit $status)")
    printf '  FAIL %s (%ss)\n' "$test_class" "$((SECONDS - test_start))"
    cat "$log_file"
  fi
done

printf '\nTest classes: %s/%s passed.\n' "$PASSED_COUNT" "$TOTAL_COUNT"
if ((${#FAILED_TESTS[@]} > 0)); then
  printf 'Failed test classes:\n'
  printf '  - %s\n' "${FAILED_TESTS[@]}"
  exit 1
fi

printf 'All 27 JUnit 5 test classes passed.\n'
