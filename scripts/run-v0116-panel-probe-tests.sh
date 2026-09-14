#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="$(mktemp -d /tmp/soundceiling-v0116-probe.XXXXXX)"
trap 'rm -r "$OUT"' EXIT
mapfile -t FIXTURES < <(find "$ROOT/tests/panel-probe" -name '*.java' -print)
(( ${#FIXTURES[@]} > 0 )) || { echo 'Missing panel probe test fixtures' >&2; exit 1; }
javac -Xlint:all -Werror -sourcepath "$ROOT/app/src/main/java" -d "$OUT" "${FIXTURES[@]}" \
 "$ROOT/app/src/main/java/dev/soundceiling/app/SystemVolumePanelProbe.java" \
 "$ROOT/app/src/main/java/dev/soundceiling/app/VolumePanelGeometry.java" \
 "$ROOT/app/src/main/java/dev/soundceiling/app/UserVolumeOverlayPlacement.java"
java -cp "$OUT" dev.soundceiling.app.V0116PanelProbeBridgeTest
