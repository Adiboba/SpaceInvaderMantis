#!/usr/bin/env sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
BUILD="$ROOT/.test-build"
rm -rf "$BUILD"
mkdir -p "$BUILD"
trap 'rm -rf "$BUILD"' EXIT
find "$ROOT" -maxdepth 1 -name '*.java' -print > "$BUILD/main-sources.txt"
find "$ROOT/tests" -name '*.java' -print > "$BUILD/test-sources.txt"
cat "$BUILD/main-sources.txt" "$BUILD/test-sources.txt" > "$BUILD/all-sources.txt"
javac -source 8 -target 8 -d "$BUILD/classes" @"$BUILD/all-sources.txt"
cd "$ROOT"
for suite in CardSystemTest CardLoadoutTest CardRewardTest CardEffectTest CardAdvancedMechanicsTest CardStatusTest; do
  java -Djava.awt.headless=true -cp "$BUILD/classes" "cardsystem.tests.$suite"
done
