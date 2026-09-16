#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="$(mktemp -d /tmp/soundceiling-metronome.XXXXXX)"
trap 'rm -r "$OUT"' EXIT
CONTROLLER="$ROOT/app/src/main/java/dev/soundceiling/app/IndependentMediaController.java"
if [[ -n "${SOUNDCEILING_BASELINE_REF:-}" ]]; then
 git -C "$ROOT" show "$SOUNDCEILING_BASELINE_REF:app/src/main/java/dev/soundceiling/app/IndependentMediaController.java" > "$OUT/IndependentMediaController.java"
 CONTROLLER="$OUT/IndependentMediaController.java"
fi
javac -Xlint:all -Werror -sourcepath "$ROOT/app/src/main/java" -d "$OUT" \
 "$CONTROLLER" "$ROOT/tests/metronome/dev/soundceiling/app/MetronomeLab.java"
java -XX:+PerfDisableSharedMem -cp "$OUT" dev.soundceiling.app.MetronomeLab "$@"
