# Sound Ceiling for Android - v0.11.9

Engineering build 49 for device testing. Target loudness and the system Media maximum
now have independent ranges. A 70% target with a 40% limit stays at 70% on both controls
and in the settings export. On a 0…15 route SoundCeiling can command at most 6/15.
Changing the limit alone never resumes a pause or raises Media. A limit below the first
step mutes the output while preserving the target. After lifting the limit, use
«Продолжить» or a positive target action to resume from mute. If a previous build
already replaced the target, set the intended value once after updating.

## Previous field build 0.11.8

September 23 v0.11.7 field fixes retain the independent volume architecture and immediate
shout attenuation. Ordinary Media still uses discrete Samsung steps; PCM Shadow is diagnostic,
and Relay remains optional and untested in these field logs.

- Retry a silent targeted capture after 2/4/8 seconds instead of suppressing the unchanged app indefinitely.
- Start at or below the saved listening level. The first valid source block can already lower volume;
  automatic raises still wait for reference learning and exact source evidence.
- The visible Maximum now also caps the physical Media index, rounding down. For example,
  60% permits at most 9/15, including startup, changed settings and the final write boundary.
  Very quiet material may remain below the listening target when that cap is reached.
- Preserve learned recovery restraint across brief source gaps; unavailable or disallowed audio
  cannot finish an upward dwell. Keep immediate downward response and editable Advanced dynamics.
- Advanced → Настройка автогромкости → Экспорт настроек shares a JSON snapshot of the active
  reaction settings, desired/maximum volumes, physical cap, peak ceiling and app version.
- Advanced → Закрепить полоски · debug pins the own bars and repeats the native Media panel
  visibility request without writing volume. Stop, disconnect and explicit close clear pinning.
  Samsung controls its own panel lifetime; the in-app current Media readout remains available.

Field evidence and verification: [v0.11.8 audit](docs/field-tests/2026-09-23-v0118-field-audit.md).
A physical Samsung listening test is still required for this APK.

## v0.11.7 rhythm recovery (historical field build)

The September 15 v0.11.6 Samsung test confirms improved operation and aligned capsules.
Five remaining quick upward/downward reversals occur within 25–386 ms. The user's
metronome proposal now has a reproducible PCM lab using the production meter and controller.

- Failed applied raises teach the controller how much continuous quieter audio to require
  before recovering. Each candidate Media step qualifies separately; a safe lower step
  cannot clear the restraint on a failed higher step.
- A small recovery margin handles beats straddling capture blocks. Safe nearest coarse
  steps remain eligible. Immediate reductions and the existing peak ceiling remain.
- Learning is bounded to four seconds of valid quieter evidence; missing audio does not
  become quiet evidence. Sustained successful recovery and explicit target/session resets
  clear the restraint. Saved Advanced settings and own-target-only keys are unchanged.
- The lab sweeps every integer tempo from 20 to 300 BPM, 29 target positions, four pulse
  types and two input scales, then tests ramps, selected bad/good tempo switches and timing jitter.

These are offline controller measurements, with an immediate modeled Media acknowledgement,
not a Samsung listening or latency test. Ordinary Media still has integer vendor steps and
cannot anticipate an unseen transient. Shadow remains diagnostic; Relay remains optional.

Method, measurements and phone check: [v0.11.7 metronome audit](docs/field-tests/2026-09-16-v0117-metronome-audit.md).

## v0.11.6 recovery and panel alignment (historical field build)

The latest v0.11.5 Samsung test confirms improvement, but still contains Media 3→4→3
reversals within 95–156 ms and own capsules above the native panel.

- Recovery now releases the recent loud-level estimate continuously. If an applied upward step
  is quickly reversed, later recovery becomes more conservative. Immediate loud reductions remain;
  sustained quiet and a new user target still recover. No settings or saved profiles are replaced.
- Native geometry is measured again after opening animation. Padded window/container frames cannot
  replace the actual pill dimensions. A manually opened panel also aligns after Stop, with hardware
  key filtering still off. Logs now include the overlay's actual on-screen rectangle.
- Own-target-only keys, zero mute/pause, explicit Pause, compact/expanded controls, two-second idle
  dismissal and five seconds after interaction are retained.

Ordinary Media remains reactive and has integer vendor steps. This reduces repeated recovery
reversals; it cannot predict unseen transients or create fractional Samsung Media steps. Shadow
is diagnostic; Relay remains optional and has no new physical test evidence. Technical field work
continues before product 1.0.

Evidence and next phone check: [v0.11.6 field audit](docs/field-tests/2026-09-14-v0116-recovery-panel-audit.md).

## v0.11.5 target-only keys and geometry (historical field build)

The September 12 Samsung log showed that Down still paused ordinary normalization above the
user's chosen zero, native panel geometry was unavailable, and upward recovery could be armed
when the current PCM block was already rising.

- Hardware Up/Down now changes only the independent desired slider while ordinary control owns
  the keys. Positive levels keep normalization running. Own 0% mutes and pauses; raising the own
  level resumes. An explicit Pause button remains available. Lowering the maximum to zero also mutes.
- A target revision at the last write boundary rejects decisions calculated before a newer slider
  action. Physical keys no longer apply a second Media decrement on top of changing the target.
- A rising current-block attack near the selected level cancels upward recovery dwell. The existing fast downward path,
  recent-attack history and one-step quiet recovery remain; 0% leveling strength keeps nominal gain.
- Geometry can now come from the system volume window when its Accessibility event has no source
  node. Matched capsules share its height, width and top, with an 8 dp gap. Native geometry failures
  now log the reason and service capability. Centered vector icons replace overflowing paths.
- The panel retains two-second idle dismissal, five seconds after interaction, outside-tap close,
  expanded controls and the existing off-after-Stop key filter.

Install-over preserves own volume, maximum and Advanced profiles. Ordinary Media remains reactive
and uses integer steps; geometry and listening results need the next Samsung test. PCM Shadow is
diagnostic and Relay remains optional. These are technical field fixes before product 1.0.

Evidence and focused phone check: [v0.11.5 field audit](docs/field-tests/2026-09-12-v0115-target-geometry-audit.md).
The version sections below record historical behavior; the current key contract is described above.

## v0.11.4 reaction and overlay (historical field build)

The latest Samsung test exposed short-gap up/down reversals, a slower intermediate-transient path,
oversized fixed-position capsules and unnecessary Accessibility key work after Stop.

- Current-block attack can lower one step immediately; upward recovery waits for a sustained quieter
  passage using approximately 0.8 seconds of recent attack history. Larger fast reductions remain.
- Key filtering switches off before Stop cleanup. Idle callbacks avoid AudioManager/preferences,
  and owned-key panel creation runs after the callback.
- Smaller capsules align to Samsung volume-node geometry when available, with a compact top-side
  fallback. The bounded query runs off the main thread and reads only the supplied SystemUI volume
  event family. Rotation/keyboard no longer determine the panel center.
- The panel dismisses after two idle seconds, or five seconds after interaction. Outside tap closes
  immediately. The expanded header fits inside the card; the duplicate Simple Advanced button is gone.

Install-over preserves the own volume, maximum and Advanced profiles. The changed Accessibility
geometry capability may need a one-time service off/on after updating. These are technical field
fixes, not a product/monetization release. Ordinary Media still uses integer steps; acoustic latency
and actual Samsung alignment require the next phone test. Shadow is diagnostic; Relay remains optional.

Evidence, implementation limits and next phone test:
[v0.11.4 field audit](docs/field-tests/2026-09-11-v0114-reaction-overlay-audit.md).

## v0.11.3 Advanced strength and measurements

Advanced now includes effective **leveling strength (0–100%)** and **Gentle / Balanced / Strict**
reaction presets. Partial strength preserves a proportion of the original contrast even after the
controller settles; it is not just slower full normalization. The independent maximum and projected
peak constraint still take priority. At 0%, ordinary leveling returns toward the nominal user gain,
subject to those constraints. The full-strength field default remains unchanged.

The live readout shows fast input loudness → estimated output, the independent slider target,
the current partial-strength target, and signed Media correction relative to nominal user volume.
Slow LUFS-like, RMS, input/projected peaks and the spectrum remain available. These are digital
estimates, not room SPL or certified LUFS. Stopped/stale measurements and active Relay output are
not presented as current ordinary output.

Profiles now store strength plus five reaction settings. Saved v0.11.2 profiles load with 100%
strength and their original timings; installing the update preserves the user's volume and maximum.
Legacy Target/Linked Lock, Media caps and calibrated SPL stay in the compatibility section with
clarified labels. Shadow is diagnostic; audible Relay remains untested on the user's phone.

History audit, settings map and next phone check:
[v0.11.3 Advanced audit](docs/field-tests/2026-09-11-v0113-advanced-audit.md).

## v0.11.2 Advanced restoration

Advanced mode again exposes useful controls for the current independent-volume architecture:
ordinary down dwell, one-step recovery dwell, hold after a loud reduction, tolerance and fast-attack
threshold. Defaults preserve v0.11.1 exactly (40 / 150 / 300 ms, 1.5 / 6 dB). The normalization
switch and projected peak ceiling are directly accessible. Changes apply during ordinary playback.

Reaction presets and named profiles save these five settings without changing desired volume or
maximum. Old profiles remain available in the compatibility section. PCM Shadow/Relay retain
their separate controls and current capabilities. Open Advanced from the navigation menu or the expanded capsule panel. Opening Advanced or installing this update does not change dynamics.

Details and next phone check: [v0.11.2 Advanced restoration](docs/field-tests/2026-09-11-v0112-advanced-mode.md).

## v0.11.1 reaction and compact controls

The first v0.11 Samsung listening report confirms the independent-slider approach works.
v0.11.1 retains that model and addresses delayed loud attacks and the oversized overlay.

- A large loudness jump uses the current K-weighted PCM block and immediately selects the nearest
  lower nonzero Media step. The Android write boundary permits that downward jump while preserving
  fresh-read, acknowledgement and user-pause checks. Recovery remains gradual.
- Short playback pauses keep the existing targeted capture for up to 1.5 seconds. Inactive playback
  cannot authorize control, source changes still invalidate the target, and long pauses release it.
- Own-slider movement changes the desired target without applying a whole Media step for each
  percentage callback. This removes the recorded repeated 1→0→1 cycle. Hardware Down still lowers
  immediately and pauses; explicit Up or Continue resumes.
- The overlay uses two compact vertical capsules, speaker/maximum icons and an ellipsis to expand
  the controls. It dismisses about two seconds after interaction and on outside touch, while an
  active drag keeps it open. Expanded controls include an explicit close button.

PCM Shadow remains diagnostic and does not alter audible output. Relay was OFF in both new logs;
its audible effect has not been tested on this phone. Ordinary Media remains reactive: this build
removes known software delays but does not promise to suppress audio before it has been captured.

Evidence and next phone check: [v0.11.1 field audit](docs/field-tests/2026-09-10-v0111-reaction-audit.md).

## v0.11.0 independent-volume baseline

## Independent user volume

Nine v0.10 Samsung logs showed an actuator/target feedback error: automatic Media 4→2 followed by
user 2→3 was interpreted as a lower user anchor, causing 3→2→1. v0.11 replaces that ordinary path.

- **SoundCeiling has its own desired volume and maximum.** The primary card and Accessibility
  overlay share these settings. Samsung Media becomes the full-range actuator while ordinary PCM
  control runs. Old Linked Lock/output sliders no longer drive this path. The visible own maximum
  bounds this target. Historical Media caps remain for fallback/Relay; source exclusions still apply.
- **The initial level comes from the playing audio.** A 1.2-second source-reference window avoids
  treating capture warmup or the old fixed −21 dB source target as the user's listening level.
  Automatic ACKs, Samsung panel changes and capture rebinds never reanchor that reference.
- **Up increases the independent target; Down pauses.** Explicit Continue or an own-slider gesture
  resumes the existing capture. A native Media movement without Accessibility is interpreted as a
  delta of user intent, never as the reduced actuator's absolute index. Zero remains available.
- **Stop invalidates stale work.** Publications and ordinary writes are serialized with session
  invalidation. Boosted ordinary Media is returned no higher than the nominal user level.
- **Relay setup names its prerequisite.** Accessibility output access is needed for the separate
  output stream. Hardware-key filtering alone no longer blocks the user-confirmed experiment.
  Relay remains an experimental field path, built-in speaker only.
- Session DSP remains `field_quarantined_neutral_media_bypass`; PCM Shadow is `SHADOW_ONLY` and
  optional diagnostics. Ordinary normalization does not require Shadow. PR #8 remains draft.

The overlay is shown on intercepted volume keys and identifiable SystemUI volume events, with a
manual Show button. Samsung-specific placement, captured audio behavior, and listening quality
require a real phone check. Media normalization is reactive and limited to the hardware steps.

Design: [v0.11 architecture](docs/superpowers/specs/2026-09-09-v011-independent-volume-design.md).
Phone check: [v0.11 checklist](docs/field-tests/2026-09-09-v011-samsung-checklist.md).
Earlier version sections below are historical, not the current control contract.

## Sound Ceiling for Android - v0.10.0 (historical field build)

## Audible normalization from field evidence

v0.10 rebuilds the two usable output paths after the Samsung log/history audit.
Ordinary Start controls Media one step at a time; explicit Accessibility Relay processes and
renders the captured samples after muting the original. The two paths cannot write together.

- **Linked Media follows the user's chosen listening level.** The runtime target is the profile's
  source loudness plus the vendor curve at the user anchor. Own volume changes do not move that
  anchor. Public playback capture is used as a source-level estimate, without claiming verified
  PRE_VOLUME evidence. This removes the full PRE/POST ambiguity HOLD that blocked v0.9.2.
- **Relay can reach audible startup.** UNKNOWN reference now permits the muted proof phase. After
  acknowledged Media 0, the capture queue is drained and fresh non-silent PCM must continue for
  500 ms. A five-second preview, capped at -18 dBFS, retains the current Accessibility level;
  an unused Accessibility stream starts near the original Media route gain. Already muted Media
  is never automatically unmuted. The user confirms one clean stream before full processing.
- **Quiet passages can actually gain level.** PCM gain evolves every block without discarding small
  updates. Linked DSP normalizes the source independently of hardware attenuation. Normal mode has
  +24 dB available, Full +30 dB, and final rendered PCM remains at or below -6 dBFS.
- **Volume Down pauses.** A detected hardware down or ordinary external Media decrease latches
  automation off. In Relay it stops the renderer and keeps original Media muted. Explicit Start
  rearms; changes to settings or Volume Up do not. Safety Maximum and source exclusions remain.
- **Limits are explicit.** Ordinary Media is coarse and reactive. Relay is an experimental field
  path, built-in speaker only; public Android capture permissions and source opt-outs still apply.
  Session DSP remains quarantined (`field_quarantined_neutral_media_bypass`), and PCM Shadow remains
  `SHADOW_ONLY`. PR #8 remains draft. Desktop tests and CI are not physical Samsung acceptance.

Evidence: [architecture audit](docs/field-tests/2026-09-08-v010-architecture-audit.md).
Next phone check: [v0.10 checklist](docs/field-tests/2026-09-08-v010-samsung-checklist.md).
Earlier sections below describe their respective historical versions; v0.10 supersedes their
PRE admission, +3/+12 dB pilot caps and full-interval ordinary Media behavior.

## Sound Ceiling for Android - v0.9.2 (historical baseline)

## v0.9.2 Samsung Media Auto Volume

Ordinary Start now uses exact targeted PCM to move Samsung Media one hardware step at a time:
quiet passages may move UP and loud passages DOWN. Every UP is bounded by the effective policy
maximum and Safety Maximum. Enhanced Session DSP stays quarantined and PCM Shadow stays inaudible.

- Hardware Volume Down or an externally observed Media decrease latches ordinary control off.
  Volume Up, settings changes, and source/route churn do not resume it; only Stop then Start does.
- Every ordinary write re-reads Media at the last boundary. A decrease cancels a queued command.
  A confirmed app readback becomes the observation baseline immediately, so app 4→5 followed by
  user 5→4 cannot be hidden as unchanged. Failed or unconfirmed writes pause fail-closed.
- Hard cap and explicit Quiet Now remain active during the pause.
- Before a capture reference is trustworthy, the controller uses the complete PRE/POST interval
  from PCM plus a validated vendor Media curve. It acts only when both interpretations agree and
  worst-case next-step peak/loudness headroom fits; ambiguity is HOLD. This does not fabricate
  PRE/POST evidence and avoids an automatic calibration probe.
- This remains one-step reactive control, not sample-accurate limiting. A field run on Samsung is
  required; PR #8 remains draft and store publication is a later gate.

Checklist: `docs/field-tests/2026-09-03-v0.9.2-samsung-media-checklist.md`.

## Sound Ceiling for Android - v0.9.1 (historical baseline)

SoundCeiling v0.9.1 adds an **experimental field path** for one no-root audible-normalization
feasibility test. It is built-in speaker only, deliberately fail-closed, and not a store release.
PR #8 remains draft until a complete Samsung field log passes the published checklist.

## v0.9.1 Accessibility Relay field experiment

- **The only new audible PCM path is explicit Accessibility Relay.** It accepts one positively
  allowed exact-UID playback capture, requires a proven `PRE_VOLUME` reference and one active
  endpoint, processes PCM locally, and renders the bounded copy with
  `USAGE_ASSISTANCE_ACCESSIBILITY`. No captured PCM is saved or uploaded.
- **Original playback is suppressed only through an acknowledged Media-zero lease.** Relay saves
  recovery state first, temporarily moves original Samsung Media to 0, proves that exact PCM still
  arrives, and only then permits a five-second quiet probe. While Relay is active, the user controls
  the separate Accessibility volume; moving the Samsung Media panel exits Relay instead of being
  counter-written.
- **Audible authority requires a manual one-stream confirmation.** The probe is capped at
  `-30 dBFS`; the user must choose `Один чистый тихий поток` for the current epoch. Echo, a loud or
  broken probe, stale confirmation, unknown output domain, route/source/projection change, renderer
  fault, or failed readback stops the renderer before Media cleanup.
- **Gain and output remain bounded.** Safe mode permits at most `+3 dB`; only an already active,
  confirmed Relay exposes explicit Full experimental `+12 dB`. The final PCM boundary stays at or
  below `-6 dBFS`, uses saturating PCM16 conversion, and treats clipping or excessive measured
  latency as an abort.
- **Recovery is durable and visible.** Media/Accessibility ownership is persisted before mute or
  output changes. Process death or an ambiguous restore produces `RECOVERY_REQUIRED`; the UI offers
  an explicit bounded restore and does not silently clear the record.
- **Enhanced Session DSP remains quarantined.** The unsafe Samsung path is still blocked before
  construction with `field_quarantined_neutral_media_bypass`. The v0.9 algorithmic copy remains
  `SHADOW_ONLY`; Shadow never receives renderer authority and cannot claim speaker-applied gain.
- **This repository still produces a field-only engineering APK.** `QUERY_ALL_PACKAGES` and the
  `specialUse` foreground-service type remain for Samsung evidence collection. A separate
  store-clean flavor, policy review, production signing, broader routing, and successful physical
  acceptance are future gates, not v0.9.1 claims.

Field procedure: `docs/field-tests/2026-08-31-v0.9.1-samsung-relay-checklist.md`.

## Sound Ceiling for Android - v0.9.0 (historical baseline)

SoundCeiling is a no-root Android 10+ adaptive audio safety controller. v0.9.0 is an install-over
corrective and PCM feasibility build driven by Samsung v0.8.0 field evidence. Samsung Media remains
the user master; hard Media/Safety actions remain separate from ordinary normalization.

## v0.9.0 PCM shadow feasibility and Session DSP quarantine

- **Enhanced Session DSP is field-quarantined before construction.** The neutral v0.8.0 Samsung
  effect could break physical Media authority even though its custom topology and handshake read
  back correctly. Runtime, facade, manager, and Android factory all reject it with
  `field_quarantined_neutral_media_bypass`. The v0.8 matrix remains only as historical regression
  code and cannot be selected or attached.
- **The obsolete DUMP path is removed from production.** v0.9.0 neither declares
  `android.permission.DUMP`, asks for an ADB grant, constructs a dump-backed discovery backend, nor
  executes `dumpsys`. Historical AudioPolicy fixtures and their parser live only in test source.
  Simple, Advanced, Diagnostics, and logs report the field quarantine directly.
- **PCM normalization now runs in an isolated shadow buffer.** For a positively allowed,
  high-confidence targeted MEDIA source with a known output-domain projection, the processor
  calculates continuous positive gain for quiet material and attenuation for loud material/peaks.
  It enforces the configured output peak ceiling and `-0.5 dBFS` PCM headroom with saturating PCM16
  conversion and lifecycle reset. Rejected/off/unknown/system PCM is not copied into the shadow
  buffer, reports zero processed samples, and exposes no source-derived shadow peaks.
- **PCM DSP is deliberately non-audible in this build.** Public Android playback capture keeps the
  original playback rendered. Starting a normal output track from the processed copy would duplicate
  the sound, so the immutable verdict is `SHADOW_ONLY`, `audibleOutputAllowed=false`, reason
  `public_playback_capture_keeps_original_audio`. No audible PCM renderer is created.
- **The UI and logs do not claim that shadow gain was applied to the speaker.** The old Global DSP
  switch presentation is replaced by `PCM Shadow (без звука)`. Telemetry uses
  `pcm_dsp_feasibility`, `pcm_dsp_shadow`, and `pcm_dsp_runtime`, including requested/shadow gain,
  projected/PCM peaks, clipping count, eligibility, and the blocked-output reason.
- **Safety and user authority are unchanged.** Volume Down wins immediately. Automatic Media UP
  remains limited to acknowledged SoundCeiling-owned attenuation debt. Safety Maximum, hard cap,
  Quiet Now, source exclusions, route/capture reset, and stop/restart fail-closed behavior remain
  active without a Session effect.

This release verifies the PCM algorithm and safe routing boundary; it does **not yet make quiet and
loud content converge audibly**. Audible replacement remains blocked until an exclusive public
route can be proven without duplicating playback or taking authority away from Samsung Media.

Samsung field acceptance: `docs/field-tests/2026-08-29-v0.9.0-samsung-checklist.md`.

## v0.8.0 safe Samsung Session DSP matrix

- **OEM-default Enhanced Session DSP stays quarantined.** The unsafe one-argument
  `DynamicsProcessing(sessionId)` constructor is never used for third-party sessions. v0.7.7.9
  proved that plausible readback of an unknown Samsung topology was not enough to make it safe.
- **Three explicit stereo candidates are tried in a fixed order.** The first mirrors Android CTS:
  frequency-resolution, 9.5 ms frames, two bands in PreEQ/MBC/PostEQ and a limiter, with every
  optional stage disabled. Two simpler frequency-resolution bypass profiles follow. The historical
  field-rejected time-resolution topology and mono guesses are excluded.
- **Topology identity is part of authority.** Variant, frame duration, channel count, stage-in-use
  flags, band counts, disabled state, control ownership and per-channel gains must all read back
  exactly before the bounded `0 -> -0.5 -> 0 dB` handshake can promote a candidate.
- **Positive gain is a `+3 dB` field pilot.** Attenuation retains the existing range and immediate
  hard-safety path, but quiet-program gain cannot exceed `+3 dB` in this build. Requested and
  actually applied gain remain distinct in telemetry.
- **Contradictory output fails closed.** If a positive Session gain coincides with near-full-scale
  actual output while the PRE_VOLUME projection remains safely below the hard ceiling, the session
  is neutralized, disabled, released and suppressed until the session or route changes.
- **Samsung Media remains untouched by ordinary normalization.** Manual moves rebase the anchor;
  normal Media UP remains debt-only; hard cap and Quiet Now retain their explicit safety authority.
  If all custom candidates fail, ordinary normalization truthfully holds instead of reviving a
  coarse target-chasing fallback.

Samsung physical acceptance: `docs/field-tests/2026-08-29-v0.8.0-samsung-checklist.md`.

## v0.7.7.2 Samsung Session DSP compatibility corrective

- **The Samsung constructor failure is now isolated.** SM-A528B / Android 14 accepted the v0.7.7 architecture when a Limiter stage existed, but rejected the v0.7.7.1 architecture where every optional processing stage was out of use with `dsp_create_failed:custom=IllegalArgumentException`.
- **A disabled limiter compatibility shell is used only for engine creation.** Enhanced Session `DynamicsProcessing` declares Limiter `inUse=true` so the Samsung engine accepts the architecture, but configures that limiter `enabled=false` on every channel. Android documents disabled stages as bypassed, so input gain remains the only active processing control.
- **Readback must prove the shell is still bypassed.** PreEQ, MBC and PostEQ must remain out of use, every limiter channel must read back disabled, `AudioEffect.hasControl()` must be true, and the bounded input-gain handshake remains `0 dB -> -0.5 dB -> 0 dB`.
- **Any active limiter fails closed.** If even one limiter channel reads back enabled, Session DSP authority is rejected. The historical v0.7.7 active 10:1 / -1 dBFS limiter configuration is explicitly regression-locked out.
- **No OEM default topology fallback for Enhanced Session.** If Samsung still rejects the explicit compatibility topology, the session stays unavailable rather than switching to an unknown OEM configuration.
- **Samsung Media remains the user master.** Media **3/15** remains a required acceptance point. Ordinary normalization must use verified non-zero Session DSP and must not move the Samsung slider.

Samsung physical acceptance: `docs/field-tests/2026-08-26-v0.7.7.2-samsung-checklist.md`.

## v0.7.7.1 deterministic Session DSP corrective

- **Enhanced Session verification is deterministic.** Exact non-zero `sessionId + UID + package` ownership establishes which playback session may be controlled. Transport authority is verified through Android `DynamicsProcessing` configuration/readback, not through asynchronous PCM/Visualizer level comparisons.
- **v0.7.7.1 attempted a pure input-gain-only architecture.** PreEQ, MBC, PostEQ and Limiter were all out of use. Samsung field evidence then showed that this all-optional-stages-disabled architecture itself was rejected during engine creation, which v0.7.7.2 corrects with a disabled compatibility shell.
- **The bounded handshake is `0 dB -> -0.5 dB -> 0 dB`.** Every configured channel must read back neutral gain, the requested small probe gain, and the restored neutral gain. Any topology, channel-count, gain-readback or restore mismatch fails closed and the exact session is not promoted.
- **PCM/Visualizer residuals are diagnostics, not the Enhanced Session authority gate.** Samsung field traces showed the same session producing apparent residual shifts from about -16.6 dB to +9.7 dB because targeted PCM and Visualizer are not audio-time synchronized. Those values remain useful for metering/output-domain diagnostics but cannot blacklist an otherwise valid non-zero DSP transport.
- **Samsung Media remains the user master.** Media **3/15** is a required acceptance point. Safety Maximum and Quiet Now retain their explicit Media authority.
- **Debug signing is temporary during development.** Public GitHub Actions currently uses the normal generated debug signing identity. Production/RuStore signing remains a separate release concern.

Historical Samsung acceptance: `docs/field-tests/2026-08-26-v0.7.7.1-samsung-checklist.md`.

## v0.7.7 Enhanced Session DSP

- **Non-zero session authority.** v0.7.7 introduced discovery of exactly one active non-zero audio session owned by the exact playback UID. Its original audible differential verification is retained as historical code/tests; v0.7.7.1 replaced that production verification gate with deterministic Android readback.
- **Samsung Media remains user authority.** Media **3/15** is a first-class user anchor. Ordinary normalization must not pull the Samsung slider away from 3/15, 2/15, or another manual step. With verified Session DSP, correction is continuous DSP gain; without it, ordinary normalization holds.
- **One-time no-root setup.** Enhanced Session DSP discovery requires the Android DUMP permission granted once from ADB: `adb shell pm grant dev.soundceiling.app android.permission.DUMP`. Simple and Advanced modes expose setup status and a copyable command.
- **Fail-closed transport.** A stale, ambiguous, failed or unverified session transport is released. A failed gain apply revokes Session DSP authority and returns ordinary control to HOLD rather than reviving target-chasing Media fallback.
- **Diagnostics expose the real actuator.** Runtime state and logs include session ID, UID, package, requested/applied gain, reason, `session_dsp_readback_result`, and `session_dsp_apply`.
- Historical Safety Maximum, Quiet Now, source-policy gates, user-master anchor, debt-only recovery, stop/restart protection, and v0.7.6.x output-domain safety contracts remain intact.

Historical Samsung acceptance: `docs/field-tests/2026-08-25-v0.7.7-samsung-checklist.md`.

## v0.7.6.3 Samsung DSP attach evidence corrective

- **Retryable neutral-attach evidence.** `attach_insufficient_pairs` and `attach_insufficient_coverage` no longer masquerade as a proven non-neutral session-zero attach. SoundCeiling keeps the transport neutral at 0 dB and continues collecting bounded evidence instead of suppressing Global DSP immediately.
- **The 250 ms proof floor is retained.** This corrective does not lower or bypass the minimum valid paired-evidence coverage required before a neutral attach is accepted.
- **Attach timing uses a post-attach clock.** The 250 ms service-side wait starts after `DynamicsProcessing` has actually been enabled, so effect-construction latency is not incorrectly counted as acoustic evidence.
- **True non-neutral attach remains fail-closed.** A conclusive finite residual shift outside the neutral tolerance still detaches the transport immediately and suppresses it for the route.
- **Probe lifetime remains bounded.** Retryable evidence cannot leave an unverified transport hanging indefinitely; the existing 1.5 s differential-probe timeout remains authoritative.
- Diagnostics expose `retryable`, `coveredMs`, and `dsp_global_attach_wait`, making an inconclusive attach distinguishable from an unsafe attach in Samsung field logs.
- v0.7.6.2 output-domain behavior is preserved: proven `PRE_VOLUME` PCM owns normalizer projection and Visualizer-only UNKNOWN evidence cannot drive ordinary Media normalization.

Historical Samsung acceptance: `docs/field-tests/2026-08-25-v0.7.6.3-samsung-checklist.md`.

## v0.7.6.2 Samsung output-domain corrective

- **PRE_VOLUME PCM outranks Visualizer for normalizer control.** Once targeted playback capture proves that PCM is before Samsung Media attenuation, the output estimate is projected from source level plus the route gain instead of being replaced by a fresh Visualizer frame.
- **Visualizer-only UNKNOWN evidence is fail-closed.** A readable Visualizer frame does not by itself prove post-volume semantics on an OEM route, so ordinary coarse Media normalization cannot use it to walk the Samsung slider downward.
- Coarse Media fallback remains available when the output domain is actually proven. It still moves by at most one step after dwell and recovery remains limited to SoundCeiling-owned attenuation debt.
- Visualizer remains available to the separate paired Global DSP differential-verification path. This corrective does not weaken the v0.7.6.1 neutral-attach and bounded-probe safety sequence.
- The user master anchor, hard Media cap, Quiet Now, source-policy gates, stop/restart lifecycle protection, and all historical contracts remain unchanged.

Historical Samsung acceptance: `docs/field-tests/2026-08-25-v0.7.6.2-samsung-checklist.md`.

## v0.7.6.1 Samsung DSP safety corrective

- Global DSP diagnostics are side-effect free: logging can no longer construct session-zero `DynamicsProcessing`.
- Probe order is **baseline with no DSP → neutral 0 dB attach → attach verification → bounded -0.5 dB differential probe**.
- A neutral attach that changes or loses output is classified unsafe, detached immediately, and suppressed for the route until route change or a deliberate Global DSP toggle.
- A strong/nonlinear response to the small probe is preserved as `RESPONSIVE_NONLINEAR` evidence but never promoted to continuous gain authority.
- Unverified global transports are detached after failed/cancelled probes instead of remaining attached at 0 dB.
- Fresh field-test logs are protected for at least 24 hours and the normal retained budget is 64 MiB.
- Multiband/MBC normalization remains disabled in this corrective build until broadband session-zero attach/gain behavior is proven safe on the Samsung device.

Historical Samsung acceptance: `docs/field-tests/2026-08-24-v0.7.6.1-samsung-checklist.md`.

## v0.7.6 Control Architecture Reset

- **Samsung slider is the user master anchor.** Manual Media movement rebases control immediately. SoundCeiling may never silently redefine the user's chosen Samsung step.
- **Verified DSP is the continuous normalizer.** DSP normalization becomes active only after verification proves that the transport controls the intended output path with the required scope.
- **Historical v0.7.6 scope proof used route-scoped differential verification.** That acoustic proof remains a historical contract; v0.7.7.1+ Enhanced Session production authority uses deterministic Android readback instead.
- **Unverified DSP is reported honestly.** If verification is absent or fails, UI and logs do not claim verified DSP authority.
- **Raw peak is not output authority.** A **source peak alone cannot force Media down**. Ordinary control uses measured/projected output evidence. Hard Media cap and Quiet Now remain separate immediate safety paths.
- **Low-volume authority is explicit.** Media 1/15 and 2/15 are valid user anchors, not automatic normalization destinations. Manual 1→2, 2→3 and 3→2 changes must not snap back.
- **Diagnostics expose actual control.** Rate-limited summaries include actuator tier, meter domain, DSP state, requested/applied DSP gain, source/output levels, Media anchor/debt/dwell, and decision reason.

Historical v0.7.6 acceptance: `docs/field-tests/2026-08-24-v0.7.6-samsung-checklist.md`.

## v0.7.4 corrective highlights

- **Global DSP probe no longer cancels itself.** The bounded verification probe is held for measurement rather than being mistaken for stale DSP state.
- **Silence is not PRE/POST evidence.** Silent before/after samples never establish capture-reference proof.

## v0.7.3 corrective highlights

- **Media UP is debt-only.** Ordinary recovery can repay only attenuation previously created by SoundCeiling and cannot exceed the latest user anchor.

## v0.7.2 corrective highlights

- **Samsung Media is the user anchor.** Real user volume moves rebase the anchor; app-owned attenuation debt is tracked separately.
- Yandex Music and YouTube source recognition remains evidence-based rather than package-name proof.

## Safety and historical compatibility

The v0.7 **Adaptive Envelope** invariant remains `automatic target <= User ceiling <= Safety ceiling`. Historical compatibility from **v0.5.1** onward is retained, including **volume-neutral calibration**, **non-raising Quiet Now**, transient safety, user-authority semantics, route-bound calibration, and repeated stop/restart lifecycle protection.

Historical acceptance examples remain explicit:
- **Auto down 7 -> 5:** recovery may repay only SoundCeiling-owned attenuation debt.
- **User manual down 7 -> 4:** the manual user choice wins immediately.

Playback-capture/log persistence continues to use the existing **MediaStore**/SAF reconciliation model. No production analysis is taken from microphone/call audio.

## Build and verification

Requires JDK 17 and Android SDK 35. The release workflow runs the full pure suite, every historical behavior/source contract, Samsung 3/15/telemetry/wiring contracts, the v0.7.7.2 disabled-limiter compatibility topology contract, deterministic readback pure/wiring contracts, Android `:app:assembleDebug`, SHA-256 generation, and artifact upload on the same immutable head.

Release artifact: **`SoundCeiling-v0.9.1-debug-apk`**, containing `app-debug.apk`; the paired
**`SoundCeiling-v0.9.1-debug-apk-checksum`** artifact contains its SHA-256 file.
