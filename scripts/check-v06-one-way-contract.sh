#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PKG="$ROOT/app/src/main/java/dev/soundceiling/app"
require(){ local file="$1"; local needle="$2"; [[ -f "$file" ]] || { echo "Missing historical v0.6 file: $(basename "$file")" >&2; exit 1; }; grep -Fq "$needle" "$file" || { echo "Missing historical v0.6 regression: $(basename "$file") -> $needle" >&2; exit 1; }; }
reject(){ local file="$1"; local needle="$2"; if [[ -f "$file" ]] && grep -Fq "$needle" "$file"; then echo "Forbidden regression pattern: $(basename "$file") -> $needle" >&2; exit 1; fi; }
require_before(){
  local file="$1" first="$2" second="$3" a b
  a="$(grep -Fn "$first" "$file" | head -1 | cut -d: -f1 || true)"
  b="$(grep -Fn "$second" "$file" | head -1 | cut -d: -f1 || true)"
  [[ -n "$a" && -n "$b" && "$a" -lt "$b" ]] || {
    echo "Wrong historical UI order: $(basename "$file") -> '$first' must precede '$second'" >&2; exit 1;
  }
}

# v0.6 downward safety remains intact. v0.7 recovery is a separate explicit path.
require "$PKG/SafetyGuard.java" 'clampAutomatic'
require "$PKG/SafeVolumeController.java" 'SafetyGuard.clampAutomatic'
require "$PKG/SafetyGuard.java" 'clampRecovery'
require "$PKG/SafeVolumeController.java" 'applyRecovery'
require "$PKG/HybridEngineCoordinator.java" 'v0.6 compatibility overload remains one-way'
require "$PKG/HybridEngineCoordinator.java" 'adaptive_recovery'
require "$PKG/HybridEngineCoordinator.java" 'return new ControlPlan(current, true'

# Write provenance and zero attribution introduced in v0.6 must never regress.
# v0.7 strengthens this with queued writes and stale-ACK quarantine.
require "$PKG/VolumeWriteTracker.java" 'enum WriteOrigin'
require "$PKG/VolumeWriteTracker.java" 'APP_WRITE_ACK'
require "$PKG/VolumeWriteTracker.java" 'APP_WRITE_STALE'
require "$PKG/VolumeWriteTracker.java" 'APP_WRITE_MISMATCH'
require "$PKG/SafeVolumeController.java" 'VolumeWriteTracker.WriteOrigin'
require "$PKG/NormalizerService.java" 'writeTracker.observe(current, now'
reject "$PKG/NormalizerService.java" 'writeTracker.classifyObserved(current, now)'
require "$PKG/NormalizerService.java" 'VolumeWriteTracker.ObservationKind.USER_CHANGE'
require "$PKG/NormalizerService.java" 'APP_WRITE_ACK'
require "$PKG/NormalizerService.java" 'APP_WRITE_STALE'
require "$PKG/NormalizerService.java" 'APP_WRITE_MISMATCH'
require "$PKG/NormalizerService.java" 'external_zero_detected'

# Keep the v0.6 pure helper behavior, but approved v0.7.1 design §§7-9 and Task 5 Steps 3/4
# move live linked-ceiling/user-provenance authority into NormalizerControlCoordinator. A
# service-owned envelope or follower would be a competing runtime controller.
require "$PKG/ManualThresholdFollower.java" 'DECREASE_TAU_MS = 120L'
require "$PKG/ManualThresholdFollower.java" 'RESTORE_TAU_MS = 650L'
require "$PKG/AdaptiveVolumeEnvelope.java" 'MANUAL_DOWN_TAU_MS = 120L'
require "$PKG/AdaptiveVolumeEnvelope.java" 'MANUAL_RESTORE_TAU_MS = 650L'
require "$PKG/NormalizerControlCoordinator.java" 'OutputCeilingState ceilingState'
# v0.7.2 extends this boundary: one authority method now distinguishes USER from app-owned writes
# and owns master-anchor/debt provenance without reintroducing a service-side controller.
require "$PKG/NormalizerControlCoordinator.java" 'applyVolumeAuthority'
require "$PKG/NormalizerControlCoordinator.java" 'MediaAnchorState mediaAnchorState'
require "$PKG/NormalizerControlCoordinator.java" 'consumeCeilingPersistenceRequest()'
require "$PKG/NormalizerControlCoordinator.java" 'VolumeObservation.USER'
require "$PKG/NormalizerService.java" 'coordinatorObservation(observed)'
require "$PKG/NormalizerService.java" 'coordinatorOrigin(observed)'
reject "$PKG/NormalizerService.java" 'AdaptiveVolumeEnvelope'
reject "$PKG/NormalizerService.java" 'volumeEnvelope.'
reject "$PKG/NormalizerService.java" 'ManualThresholdFollower'
reject "$PKG/NormalizerService.java" 'manualSafety.effectiveMax()'
reject "$PKG/NormalizerService.java" 'manualSafety.isManualSafetyPause()'

# Fast measurement and pure transient helper behavior from v0.6 remain required. Approved v0.7.1
# design §11 and Task 4 Step 6 make relative transient diagnostic-only: the coordinator owns
# configured TransientGuard evidence and OutputGainPlanner owns absolute projected-peak safety.
require "$PKG/LoudnessMeter.java" 'CONTROL_ATTACK_MS = 60f'
require "$PKG/LoudnessMeter.java" 'CONTROL_RELEASE_MS = 650f'
require "$PKG/LoudnessMeter.java" 'new AsymmetricLoudnessEnvelope(CONTROL_ATTACK_MS, CONTROL_RELEASE_MS)'
require "$PKG/LoudnessTracker.java" 'FAST_TAU_SECONDS = 0.070'
require "$PKG/NormalizerService.java" 'loud.controlLoudnessDb'
require "$PKG/TransientAttenuationPolicy.java" 'safeTarget'
require "$PKG/NormalizerControlCoordinator.java" 'TransientGuard transientGuard'
require "$PKG/NormalizerControlCoordinator.java" 'transientConfig('
require "$PKG/NormalizerControlCoordinator.java" 'transientSignal('
require "$PKG/NormalizerControlCoordinator.java" 'OutputGainPlanner.plan('
require "$PKG/OutputGainPlanner.java" 'absolutePeakViolation'
require "$PKG/NormalizerService.java" '.transientConfig('
require "$PKG/NormalizerService.java" '.transientSignal('
reject "$PKG/NormalizerService.java" 'TransientAttenuationPolicy.safeTarget'
reject "$PKG/NormalizerService.java" 'TransientAttenuationPolicy'
reject "$PKG/NormalizerService.java" 'int extraSteps = Math.max(2,'
# Keep both downward and upward telemetry. Stop the clock before diagnostics formatting.
require "$PKG/NormalizerService.java" 'if (command.kind() == ControlCommand.Kind.MEDIA_INDEX && applied != current) {'
require "$PKG/NormalizerService.java" 'reactionLatency = timing.readToWriteMs;'
require "$PKG/NormalizerService.java" 'readCallMs=%d captureToReadMs=%d readToApplyMs=%d applyCallMs=%d'
require "$PKG/CaptureTiming.java" 'readToWriteMs = duration(afterReadNs, afterApplyNs);'
require "$PKG/QuietNowPolicy.java" 'return Math.min(current, quiet);'

# v0.7.1 Task 9 supersedes the historical navigation copy and removes Quiet Now from Simple only.
require "$PKG/DrawerLayoutController.java" 'addNav("Простой режим", AppDestination.SIMPLE)'
require "$PKG/DrawerLayoutController.java" 'addNav("Расширенный режим", AppDestination.ADVANCED)'
require "$PKG/SimpleModeView.java" 'text("Простой режим", 28, true)'
require "$PKG/SimpleModeView.java" 'StatusCardView'
reject "$PKG/SimpleModeView.java" 'HelpText.QUIET_NOW'
reject "$PKG/SimpleModeView.java" 'engineStatus'
reject "$PKG/SimpleModeView.java" 'safetyBadge'
require "$PKG/AdvancedModeView.java" 'text("Расширенный режим", 28, true)'
require "$PKG/AdvancedModeView.java" 'HelpText.QUIET_NOW'
require_before "$PKG/AdvancedModeView.java" 'section("Профили")' 'section("Главное")'

# Semantic status palette remains readable in both themes.
require "$PKG/UiTheme.java" 'successSurface(Context context)'
require "$PKG/UiTheme.java" 'successText(Context context)'
require "$PKG/UiTheme.java" 'warningSurface(Context context)'
require "$PKG/UiTheme.java" 'warningText(Context context)'
require "$PKG/UiTheme.java" 'errorSurface(Context context)'
require "$PKG/UiTheme.java" 'errorText(Context context)'
require "$PKG/StatusCardView.java" 'UiTheme.successSurface(getContext())'
reject "$PKG/StatusCardView.java" 'setTextColor(Color.WHITE)'
require "$PKG/DiagnosticsView.java" 'UiTheme.successText(activity)'
reject "$PKG/DiagnosticsView.java" 'Color.rgb(70,190,105)'

# Calibration stays deterministic and volume-neutral. v0.7 will additionally restore protection.
require "$PKG/CalibrationToneStateMachine.java" 'WAITING_STOPPED'
require "$PKG/CalibrationToneStateMachine.java" 'STOP_TIMEOUT_MS'
reject "$PKG/ToneController.java" 'setStreamVolume('
reject "$PKG/ToneController.java" 'restoreVolume()'
require "$PKG/ToneController.java" 'void onStarted(Kind kind, int playbackIndex)'
reject "$PKG/CalibrationView.java" 'pendingTone'
require "$PKG/MainActivity.java" 'CalibrationToneStateMachine toneStateMachine'
require "$PKG/MainActivity.java" 'tone_waiting_engine_stop'

# Logical Logs UX and single-file share remain protected.
require "$PKG/DrawerLayoutController.java" 'addAction("Логи"'
reject "$PKG/DrawerLayoutController.java" 'Открыть папку логов'
reject "$PKG/DrawerLayoutController.java" 'Поделиться последним логом'
require "$PKG/LogSessionsActivity.java" 'button("Открыть папку")'
require "$PKG/LogSessionsActivity.java" 'button("Выбрать папку")'
require "$PKG/LogSessionsActivity.java" 'button("Поделиться последней сессией")'
require "$PKG/LogAccess.java" 'mergeSessionForShare'
require "$PKG/LogAccess.java" 'FileProvider.getUriForFile'
require "$PKG/LogAccess.java" 'Intent.ACTION_SEND'
reject "$PKG/LogAccess.java" 'ACTION_SEND_MULTIPLE'
require "$ROOT/app/src/main/AndroidManifest.xml" 'androidx.core.content.FileProvider'
require "$ROOT/gradle.properties" 'android.useAndroidX=true'

# MediaProjection consent and persistent EQ architecture remain protected.
require "$PKG/MainActivity.java" 'private void showProjectionExplanation()'
require "$PKG/MainActivity.java" 'SoundCeiling не записывает видео экрана'
require "$PKG/MainActivity.java" 'if (pendingStartMatches(request)) requestProjection();'
require "$PKG/MainActivity.java" 'if (pendingStartMatches(request)) startFastFallback();'
fallback_mentions="$(grep -Fo 'startFastFallback()' "$PKG/MainActivity.java" | wc -l | tr -d ' ')"
[[ "$fallback_mentions" -eq 2 ]] || { echo "Only an explicit fallback choice can start limited mode" >&2; exit 1; }
# Losing a session must not hand Media to a different policy. A stale grant cannot even lower Media.
reject "$PKG/NormalizerService.java" 'switchToFallback('
reject "$PKG/NormalizerService.java" 'enterFallback('
python - "$PKG/NormalizerService.java" <<'PY'
from pathlib import Path
import sys
body = Path(sys.argv[1]).read_text(encoding="utf-8").split("int onStartCommand(", 1)[1]
steps = ("!hasPlaybackPermission()", "code != Activity.RESULT_OK || data == null",
         "startForegroundNow();", "if (!limited) bindProjection(code, data);",
         "UserVolumeControl.setEngineActive(!fastOnlyMode);", "UserVolumeControl.applyAtStart(")
positions = [body.index(step) for step in steps]
if positions != sorted(positions):
    raise SystemExit("Validate projection before activating ordinary controls and writing Media")
PY
require "$PKG/MainActivity.java" 'showFallbackExplanation(request)'
require "$PKG/DrawerLayoutController.java" 'listener.onNotificationSettings()'
if sed -n '/void onCreate(Bundle/,/^static void openAdvanced/p' "$PKG/MainActivity.java" | grep -Eq 'requestPermissions|maybeRequestNotificationPermission'; then
  echo "Opening the app must not request permissions" >&2; exit 1
fi
projection_mentions="$(grep -Fo 'requestProjection()' "$PKG/MainActivity.java" | wc -l | tr -d ' ')"
[[ "$projection_mentions" -eq 2 ]] || { echo "Projection consent path regressed; found $projection_mentions requestProjection() mentions" >&2; exit 1; }
require "$PKG/SoundCeilingApplication.java" 'EqController.get(this).applySaved()'
require "$PKG/EqController.java" 'private static volatile EqController instance;'
require "$PKG/EqSettings.java" 'linkStrengthPercent'
reject "$PKG/EqView.java" 'releaseEffect()'

echo "v0.6 historical runtime/UI regressions: PASS"
