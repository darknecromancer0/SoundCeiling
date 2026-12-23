#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="$(mktemp -d /tmp/soundceiling-metronome.XXXXXX)"
trap 'rm -r "$OUT"' EXIT
CONTROLLER="$ROOT/app/src/main/java/dev/soundceiling/app/IndependentMediaController.java"
LAB="$ROOT/tests/metronome/dev/soundceiling/app/MetronomeLab.java"
EXTRA=()
if [[ -n "${SOUNDCEILING_BASELINE_REF:-}" ]]; then
 git -C "$ROOT" show "$SOUNDCEILING_BASELINE_REF:app/src/main/java/dev/soundceiling/app/IndependentMediaController.java" > "$OUT/IndependentMediaController.java"
 CONTROLLER="$OUT/IndependentMediaController.java"
 # The v0.11.6–8 controller and settings used an extra dB limit. Keep the
 # same generator and its old neutral argument only for that historical API.
 if grep -q 'float maximumTargetDb' "$CONTROLLER"; then
  git -C "$ROOT" show "$SOUNDCEILING_BASELINE_REF:app/src/main/java/dev/soundceiling/app/IndependentVolumeSettings.java" > "$OUT/IndependentVolumeSettings.java"
  EXTRA+=("$OUT/IndependentVolumeSettings.java")
  sed 's/,REFERENCE);/,REFERENCE,0);/' "$LAB" > "$OUT/MetronomeLab.java"
  LAB="$OUT/MetronomeLab.java"
 fi
fi
javac -Xlint:all -Werror -sourcepath "$ROOT/app/src/main/java" -d "$OUT" \
 "$CONTROLLER" "${EXTRA[@]}" "$LAB"
java -XX:+PerfDisableSharedMem -cp "$OUT" dev.soundceiling.app.MetronomeLab "$@"
