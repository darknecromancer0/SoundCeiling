#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="$(mktemp -d /tmp/soundceiling-v0118.XXXXXX)"
trap 'rm -r "$OUT"' EXIT
javac -Xlint:all -Werror -sourcepath "$ROOT/app/src/main/java:$ROOT/app/src/test/java" -d "$OUT" \
 "$ROOT/app/src/test/java/dev/soundceiling/app/V0118FieldRegressionTest.java"
java -cp "$OUT" dev.soundceiling.app.V0118FieldRegressionTest
javac -Xlint:all,-auxiliaryclass -Werror -sourcepath "$ROOT/app/src/main/java:$ROOT/app/src/test/java" -d "$OUT" \
 "$ROOT/app/src/main/java/dev/soundceiling/app/UserVolumeControl.java" \
 "$ROOT/tests/user-volume-controls/android/content/Context.java" \
 "$ROOT/tests/user-volume-controls/android/content/Intent.java" \
 "$ROOT/tests/user-volume-controls/android/content/SharedPreferences.java" \
 "$ROOT/tests/user-volume-controls/dev/soundceiling/app/ControlFakes.java" \
 "$ROOT/tests/user-volume-controls/dev/soundceiling/app/V0118MaximumBridgeTest.java" \
 "$ROOT/tests/user-volume-controls/dev/soundceiling/app/V0119VolumeLimitsTest.java" \
 "$ROOT/tests/media-bridge/android/media/AudioManager.java" \
 "$ROOT/tests/media-bridge/dev/soundceiling/app/DiagnosticLog.java"
java -cp "$OUT" dev.soundceiling.app.V0118MaximumBridgeTest
java -cp "$OUT" dev.soundceiling.app.V0119VolumeLimitsTest
javac -Xlint:all -Werror -sourcepath "$ROOT/app/src/main/java:$ROOT/app/src/test/java" -d "$OUT" \
 "$ROOT/app/src/test/java/dev/soundceiling/app/V0118SettingsExportTest.java"
java -cp "$OUT" dev.soundceiling.app.V0118SettingsExportTest > "$OUT/settings.json"
java -cp "$OUT" dev.soundceiling.app.V0118SettingsExportTest independent > "$OUT/independent.json"
python3 - "$OUT/settings.json" "$OUT/independent.json" <<'PY'
import json,sys
d=json.load(open(sys.argv[1],encoding='utf-8'))
assert d['schemaVersion']==1 and d['appVersion']=='0.11.8' and d['versionCode']==48
assert d['profileName']=='Бит "A"\n\\test'
assert d['dynamics']==dict(downwardMs=20,upwardMs=850,holdMs=1200,toleranceDb=2.2,fastThresholdDb=4.5,strength=0.65)
assert d['encodedDynamics']=='v2|20|850|1200|2.20|4.50|0.65'
assert d['normalizationEnabled'] is True
assert (d['desiredPercent'],d['maximumPercent'],d['physicalIndex'],d['physicalHardMaximumIndex'],d['streamMaximumIndex'])==(26,60,4,9,15)
assert d['peakCeilingDbfs']==-10 and d['capturedAtEpochMs']==123456789
new=json.load(open(sys.argv[2],encoding='utf-8'))
assert new == dict(d, appVersion='0.11.9', versionCode=49, desiredPercent=70, maximumPercent=40,
                   physicalIndex=6, physicalHardMaximumIndex=6)
print('V0118SettingsExportTest PASS')
PY
