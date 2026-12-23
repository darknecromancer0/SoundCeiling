#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="$(mktemp -d /tmp/soundceiling-v0116-field.XXXXXX)"
trap 'rm -r "$OUT"' EXIT
javac -Xlint:all,-auxiliaryclass -Werror -sourcepath "$ROOT/app/src/main/java:$ROOT/app/src/test/java" -d "$OUT" \
 "$ROOT/app/src/test/java/dev/soundceiling/app/V0116RecoveryEnvelopeTest.java" \
 "$ROOT/app/src/test/java/dev/soundceiling/app/V0116WindowFrameTest.java"
java -cp "$OUT" dev.soundceiling.app.V0116RecoveryEnvelopeTest
java -cp "$OUT" dev.soundceiling.app.V0116WindowFrameTest
