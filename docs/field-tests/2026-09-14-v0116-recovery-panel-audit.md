# v0.11.6: recovery without repeated reversals and native panel settling

## Factual baseline

User supplied `SoundCeiling-20260914-000343.log.txt` (488 lines, one approximately
61-second run) and `1789333513016.jpeg` (cropped 653×1536 screenshot). Tested build:
v0.11.5/code45, remote commit `92e7d70f4b2782f8f7863dd163a1a8a0ec0e2c09`,
tree `9554aa5b8244cb2cf114b3d05171e2074af37bb8`, APK SHA-256
`5d6538d69f37d6106b9cce83ba8ba49759777e51baeef4b0ed421d51a2683c83`.
That APK was subsequently materialized, checked and delivered directly; the earlier
download-link failure is not an outstanding build failure.

Samsung SM-A528B / Android 14, speaker, Media 0–15. PCM Shadow and Relay are OFF.
Own volume moves 13→6→0, then resumes above zero and eventually reaches 35%; maximum
stays 49%. The new key contract works in this run. No repeat positive-level pause or
post-Stop key delay is established by this log. All 19 volume writes have app ACKs,
including own-zero and resume bootstrap; 17 are ordinary controller writes.

## Evidence and causes

| Observation | Evidence | Cause or limit |
| --- | --- | --- |
| Short recovery reversals | Up at 2245692562, 2245695840 and 2245696975 ms; Down 156, 135 and 95 ms later | Media 3↔4 is a 5 dB step on the recorded route; momentary quieter gaps authorize an audible boost. |
| Recent history loses a peak abruptly | Controller retains sixteen 50 ms peak buckets | When a bucket expires, the recovery estimate jumps down. Rising-block veto cannot predict the next beat. |
| Native coordinates are now available | `window_bounds=873,534,1080,1248`, then `event_nodes=926,587,1027,1178` | The 207 px window is padded around a 101 px capsule. Treating both as equally precise changes width, height and top. |
| Manual stopped display has no fresh geometry | Service event admission and result callback required `ownsMedia()` | Manual Show remains available after Stop, so the old guard leaves that panel at stale/fallback coordinates. Screenshot timing is insufficient to prove which guard caused that exact frame. |
| Only early/later event queries | Three geometry results, no settlement retry | Source-less or mid-animation results persist until another qualifying event. |

The screenshot shows own capsules above the native capsule. Its crop cannot establish
absolute screen coordinates. The old log recorded requested initial position, not the
actual laid-out overlay rectangle. New diagnostics address that evidence gap.
Capture-to-write fields are not acoustic latency. PRE/POST correlation changes are
diagnostic; they do not reinterpret the independent controller's PCM input.

## Implementation and review

The existing recent-peak history now feeds a continuous release envelope. The default
maximum release rate is 6 dB/s; longer user recovery/hold settings slow it. A missing
capture interval contributes at most 250 ms to a single release update. Fast downward
and intermediate attack paths still act immediately from the current block.

Review exposed that fixed release alone moved the failing cadence: 1450/1500 ms beats
still produced seven short reversals in eight beats. An upward decision that actually
reaches its observed Media step and is reversed within 700 ms now halves the subsequent
release rate, up to two reductions (default floor 1.5 dB/s). Five seconds accumulated
at a successfully recovered observed step clears this restraint; elapsed missing PCM
time is capped per update. Explicit target/session resets also clear it. The first
unforeseen transient can still reverse a recovery. Tests cover a bounded beat range,
not all possible music or acoustic outcomes.

Native queries now run an initial read and two fresh window reads 220 ms apart, each
with the existing 64-node/250 ms traversal budget. New requests supersede stale work;
Stop and close cancel publication. Copied events are released, retries retain no source
event, and a new manual Show after Stop can start a new query. A single Android Binder
call remains non-preemptible. No foreground-app root or node text is used.

Capsule candidates, including container nodes and their parents, must be at most 48 dp
wide. Wider eligible system-window frames may locate a window to inspect but cannot
provide capsule dimensions. Review caught the container-node bypass before delivery.
Precise node bounds take priority over later window-only estimates. The own panel keeps
its 8 dp gaps and shares native top/width/height; dragging defers placement updates.
Requested and actual on-screen overlay rectangles are logged after layout. Rotation
invalidates cached native bounds. Manual stopped measurement does not arm hardware-key
filtering or reopen a dismissed stopped panel.

## Verification

- Initial regressions failed for the 1100 ms beat sequence, padded window size and
  stopped manual event admission; review regressions failed for 1450 ms beats and a
  padded `volume_dialog` root. All pass after the respective fixes.
- Recovery scenarios include 1100/1450/1500/2000 ms and jittered intervals, bounded
  initial reversals rather than continuing pumping, eventual quiet recovery and
  responsive explicit target changes. Existing immediate attack and strength tests remain.
- The production Accessibility service is executed against Android I/O fakes to verify
  manual geometry admission, hidden-panel rejection, filter flags and zero stopped-key I/O.
- The production asynchronous probe and geometry reader run against a deterministic
  Android queue/window boundary: delayed node appearance, bounded retries, cancellation,
  new manual requests, request supersession and copied-event release. This is not a
  device UI test or a concurrent Binder timing measurement.
- All 84 workflow check scripts pass locally. Independent review confirmed that both
  reported issues were resolved and found no further actionable defect in the reviewed delta.
  Real SDK 35 APK compilation, stable signer and artifact checksum verification remain
  delivery gates. Build results are recorded with the delivered APK.

## Focused Samsung check

1. Replay the same uneven music with Shadow/Relay off. Listen for repeated short 3↔4
   reversals and recovery during a longer quiet passage; mark the time of any remaining jerk.
2. Show the native slider while running, with/without keyboard, then Stop and use manual
   Show. Both own capsules should settle beside Samsung at matching size and height.
3. Drag either own slider: it should stay stationary under the finger and remain visible
   about five seconds after release. Outside tap closes; ordinary idle dismissal is about two seconds.
4. Check Up/Down changes only the own target while running; own zero mutes/pauses and
   positive target resumes. After Stop ordinary hardware keys remain responsive.

No physical v0.11.6 listening or geometry acceptance is claimed before this test. The
ordinary no-root actuator still has vendor integer steps; this update cannot make those
steps continuous. Shadow does not process audible output. Relay remains optional and
unverified on this device, and Session DSP remains quarantined.
