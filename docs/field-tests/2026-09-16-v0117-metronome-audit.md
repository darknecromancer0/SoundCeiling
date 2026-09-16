# v0.11.7 — PCM metronome audit

## Field starting point

The user reports that v0.11.6 is already working much better, with residual unevenness on musical beats.
They proposed testing every metronome tempo and level, then gradual tempo changes and switches
between problematic and stable tempos, including low/high problematic tempos.

The two September 15 logs are from SM-A528B / Android 14, ordinary Media control, Shadow and Relay off.
`SoundCeiling-20260915-151753.log.txt` has no usable audio and no control writes during its short run.
`SoundCeiling-20260915-151923.log.txt` has approximately 126 seconds of Yandex Music playback,
29 ordinary writes with 29 acknowledgements, and five adjacent Up→Down reversals within 700 ms:
25, 386, 212, 107 and 87 ms. The 386 ms reversal follows a recent explicit target increase;
the other four occur with stable user targets. Longer reversals also exist; five is not a count
of all possible listening imperfections. Own target and maximum were intentionally changed during this run.

The panel log now confirms matched native top/height: final native rectangle
`926,587–1027,1178`, own overlay `678,587–903,1178`. No overlay/key changes are part of this release.

## Reproducible experiment

`scripts/run-metronome-lab.sh OUTPUT_DIRECTORY [BPM_STEP=1] [SECONDS=40]` generates mono
48 kHz PCM in 10 ms blocks and feeds the production `LoudnessMeter` and `IndependentMediaController`.
Media writes take effect on the next simulated block. The field route curve is
`[-80,-53,-48,-43,-38,-33,-28,-23,-21,-19,-16.5,-14,-11,-8,-4.5,0]` and the fixed reference is
−16.225512 dB, taken from the working log. Settings are the field defaults: 40/150/300 ms,
1.5 dB tolerance, 6 dB fast threshold and 100% strength. Peak ceiling is −10 dBFS.

- Every integer tempo, 20–300 BPM inclusive.
- 29 target positions, vendor-equivalent 1 through 15 in half-step increments. These are
  fixed target interpolation positions, not fractional Media writes or measured acoustic levels.
- Four signals: 30 ms / 1.2 kHz click, 120 ms / 80 Hz kick, deterministic 60 ms noise burst,
  and isolated click without background. Other signals have a quiet 220 Hz background.
- Two input amplitude scales: −6 and −18 dBFS. `inputScaleDb` describes the oscillator scaling,
  not an exact measured peak of the final pulse/background mixture.
- Each fixed cell lasts 40 seconds, followed by 8 seconds of measurable sustained quiet.
  This is 65,192 fixed cells per version.
- 120-second tempo ramps, 20→300 and 300→20. Alternating tempos change every 15 seconds.
  Bad/good pairs are selected from the baseline: click at nominal9.5 uses 40↔150;
  kick at nominal8.5 uses 50↔150. Low/high problematic pairs are click21↔298 and kick20↔299.
  Both switch directions are tested at all 29 levels. These labels apply to the stated
  reference cells; no BPM is universally bad or good across all levels and pulse shapes.
- Additional 17/113 ms onset offsets and deterministic ±12% beat-interval jitter.

`fixed.csv` and `transitions.csv` record changed writes, up/down counts, adjacent reversals
within 250/700 ms, reversals without a time cutoff, cumulative vendor-curve dB travel and
minimum write gap. `late*` counts exclude the first ten seconds. The quiet tail reports first
raise, start/final index, final target error and the best error achievable with this route's
discrete steps and peak constraint. A first-raise time of −1 can mean no raise was needed.
An unattainable target above the maximum is not labelled a frozen controller.

To compare the same generator against the original controller without changing the worktree:

```sh
SOUNDCEILING_BASELINE_REF=dc63e69448803b65c24103c888a03593a0f383d0 \
  bash scripts/run-metronome-lab.sh /tmp/soundceiling-before 1 40
bash scripts/run-metronome-lab.sh /tmp/soundceiling-after 1 40
```

That local baseline has the same tree as delivered remote v0.11.6 commit
`0b1556618486a33cb1c8aa81cad4c59a9f6f025b`. On a fresh remote clone, use the remote commit instead.
Only `IndependentMediaController` is substituted; the PCM generator, meter and settings are identical.

## Cause and correction

v0.11.6 slows recovery after a quickly cancelled raise. Any positive release rate eventually
permits another raise during a misleading gap, so some regular beats still produce one reversal
per beat. More damping alone does not remove that cycle.

v0.11.7 learns a bounded 0–4 second minimum period of quieter *observed audio* from a failed
applied raise. It tracks evidence separately for every prospective Media step. An accepted lower
step does not establish that the next, louder step is also suitable. Five seconds of successful
observed recovery clears the learned restraint only at or above the failed destination.
Missing/inactive PCM erases quiet evidence and does not train the full missing wall-clock interval.
A changed user target or a session reset clears learning.

Quiet qualification has a 0.75 dB margin below the loudness threshold to reduce capture-block
phase sensitivity. The closest useful coarse step remains eligible even when its error exceeds
tolerance; the recent-attack guard now observes the same quantization constraint. The peak guard
uses the actual ceiling, so a safe destination near that ceiling cannot be held off forever.
Fast and intermediate downward attack paths, one-step recovery, target revisions, own zero mute,
explicit Pause and the existing write bridge stay in place.

Regression coverage includes 50/40/220/20/30/41 BPM failures found in the baseline or intermediate
implementations, onset phase/jitter,
safe peak recovery, safe coarse-step recovery and 0%/50% normalization strength. The full lab is
an offline experiment; CI runs the focused regressions and all previous gates.

## Measured comparison

Completed full sweeps use the same PCM generator and settings. Counts are controller writes,
not measured audible artifacts. All 65,192 fixed cells and all 522 transition/phase cells exist
in both outputs with identical keys.

| Metric | v0.11.6 | v0.11.7 |
|---|---:|---:|
| Fixed-tempo quick reversals, all 40 seconds | 44,244 | 13,739 |
| Fixed-tempo quick reversals after the first 10 seconds | 29,079 | 1,225 |
| Fixed-tempo reversals without a time cutoff, after 10 seconds | 64,693 | 6,305 |
| Fixed-tempo changed writes, all 40 seconds | 270,618 | 139,507 |
| Cells with at least one quick reversal after 10 seconds | 5,705 | 1,077 |
| Transition/phase quick reversals, entire runs | 2,330 | 717 |
| Transition/phase quick reversals after 10 seconds | 1,862 | 308 |
| Fixed cells not yet near the achievable quiet-tail level after 8 seconds | 5,761 | 483 |

Quick means adjacent Up→Down within 700 ms. Fixed-tempo quick reversals fall by 68.9% overall
and 95.8% after ten seconds; this is an equally weighted synthetic grid, not a percentage
estimate of improvement on arbitrary music. Fixed-tail first-raise median is 910→900 ms;
p95 is 1,610→2,140 ms. More conservative recovery can take longer after learned failed raises.

Examples at input scale −6 dBFS, quick reversals during seconds10–40:
kick50 BPM / nominal8.5: 25→0; click40 BPM / nominal9.5: 20→0.
There is no universal problematic BPM boundary. In 538 fixed cells the late quick counter
increases; 817 increase the unrestricted late reversal counter. Among transition/phase cells
these counts are39 and13. Residual cases and regressions are included in the full comparison;
neither zero pumping nor universal improvement is claimed. The four-second learning bound and
reactive coarse actuator still limit what this approach can do.

All 85 workflow scripts pass locally, including the new PCM rhythm regressions. Independent
review findings about lower-step success, near-peak recovery and nearest coarse-step eligibility
were reproduced, corrected and rechecked. APK compilation/signing runs in GitHub Actions.

The delivered `SoundCeiling-v0.11.7-metronome-results.zip` contains the raw before/after CSVs,
paired comparison, Russian report, summary and SHA-256 source/result manifest. Reproduce with
the commands above. The archive preserves residual failures instead of filtering them out.

## Limits and next phone check

The experiment does not model Android capture/write latency, Bluetooth, dropped acknowledgements,
the phone's acoustic output or real music mixtures. It uses one recorded route curve and the
production mono meter. Isolated clicks have signal-free gaps: their small write counts also
reflect the existing no-recovery-without-active-audio policy. They are policy coverage, not
evidence that the algorithm sounds smooth in silence. The separate write-bridge tests remain
responsible for rejected/stale writes and user intent.

Learning requires encountering a failed raise; first onsets and occasional residual reversals
can remain. Ordinary Media is reactive and integer-stepped. This update does not add fractional
Samsung volume or lookahead, and does not establish a Relay/Shadow benefit.

Install over v0.11.6, retain the same settings, then repeat the musical passage that exposed the
issue. Listen for beat-synchronous up/down movement and for recovery during a real quiet passage.
Check an intentional own-volume change and own zero/resume once, then export the log. A physical
Samsung result is still required before calling the new behavior confirmed on device.
