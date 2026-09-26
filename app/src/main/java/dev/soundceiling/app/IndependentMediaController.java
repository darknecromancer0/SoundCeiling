package dev.soundceiling.app;

/** Independent target with immediate downward attack and gradual one-step recovery. */
final class IndependentMediaController {
    static final class Decision {
        final int requestedIndex;
        final boolean shouldWrite;
        final String reason;
        Decision(int index, boolean write, String why) {
            requestedIndex = index; shouldWrite = write; reason = why;
        }
    }
    private int direction;
    private long since = -1L;
    private float previousTarget = Float.NaN;
    private long raiseNotBeforeMs;
    // Sixteen 50 ms buckets retain recent loud blocks for approximately 0.8 seconds.
    // A brief gap between beats must not authorize a boost into the next loud block.
    private final long[] recentBuckets = new long[16];
    private final float[] recentPeaks = new float[16];
    private boolean recentInitialized;
    private float releaseLevel = Float.NaN;
    private long releaseUpdatedMs;
    private long minimumQuietMs;
    private int minimumQuietIndex;
    private long[] quietEvidenceMs = new long[0];
    private long quietUpdatedAt = -1L;
    private long lastRaisedQuietMs;
    private long evidenceClockMs;
    private long lastRaisedEvidenceClockMs;
    private int lastRaisedIndex;
    private long lastRaisedAt = -1L;
    private long recoveryObservedMs;
    private long recoveryObservedAt;

    Decision update(long now, int current, int maximum, float target,
            float loudness, float peak,
            ControlVolumeCurve curve, boolean active, boolean allowRaise, float peakCeiling) {
        return update(now, current, maximum, target, loudness, peak, curve,
                active, allowRaise, peakCeiling, Float.NaN);
    }

    Decision update(long now, int current, int maximum, float target,
            float loudness, float peak, ControlVolumeCurve curve, boolean active,
            boolean allowRaise, float peakCeiling, float attackLoudness) {
        return update(now, current, maximum, target, loudness, peak, curve, active,
                allowRaise, peakCeiling, attackLoudness, IndependentVolumeSettings.DEFAULT);
    }

    Decision update(long now, int current, int maximum, float target,
            float loudness, float peak, ControlVolumeCurve curve, boolean active,
            boolean allowRaise, float peakCeiling, float attackLoudness, IndependentVolumeSettings settings) {
        return update(now, current, maximum, target, loudness, peak, curve, active, allowRaise,
                peakCeiling, attackLoudness, settings, Float.NaN, Float.NaN);
    }

    Decision update(long now, int current, int maximum, float target,
            float loudness, float peak, ControlVolumeCurve curve, boolean active,
            boolean allowRaise, float peakCeiling, float attackLoudness,
            IndependentVolumeSettings settings, float referenceDb, float maximumTargetDb) {
        if (settings == null) settings = IndependentVolumeSettings.DEFAULT;
        if (!Float.isFinite(target)) return hold(current, "user_volume_learning");
        if (Float.compare(previousTarget, target) != 0) reset();
        previousTarget = target;
        if (!active || !Float.isFinite(loudness) || !Float.isFinite(peak) || peak <= -80f) {
            suspendAudio(now);
            return hold(current, "user_volume_waiting_audio");
        }
        if (current <= curve.minIndex()) return hold(current, "user_volume_muted");
        if (lastRaisedAt >= 0L) {
            if (current == lastRaisedIndex && current >= minimumQuietIndex) {
                recoveryObservedMs += Math.max(0L, Math.min(250L, now - recoveryObservedAt));
                if (recoveryObservedMs >= 5_000L) {
                    minimumQuietMs = 0L; minimumQuietIndex = 0; lastRaisedAt = -1L;
                }
            }
            recoveryObservedAt = now;
        }
        // Dwell tracks the fixed user target above, never this audio-dependent partial goal.
        float goal = settings.effectiveTargetDb(target, loudness, referenceDb, maximumTargetDb);
        if (!Float.isFinite(goal)) return hold(current, "user_volume_learning");
        float output = loudness + curve.gainDbForIndex(current);
        float currentError = Math.abs(output - goal);
        boolean peakViolation = peak + curve.gainDbForIndex(current) > peakCeiling;
        float attack = Float.isFinite(attackLoudness) ? Math.max(loudness, attackLoudness) : loudness;
        float attackGoal = settings.effectiveTargetDb(target, attack, referenceDb, maximumTargetDb);
        float recentAttack = Float.isFinite(attackLoudness) ? rememberAttack(now, attack, settings) : Float.NaN;
        if (Float.isFinite(attackLoudness)) {
            if (quietEvidenceMs.length != curve.maxIndex() + 1) quietEvidenceMs = new long[curve.maxIndex() + 1];
            long elapsed = quietUpdatedAt < 0L ? 0L : Math.max(0L, Math.min(250L, now - quietUpdatedAt));
            evidenceClockMs += elapsed;
            // Evidence that permits one small raise does not permit every later
            // step. Qualify each possible destination against the same PCM blocks.
            for (int candidate = curve.minIndex() + 1; candidate <= curve.maxIndex(); candidate++) {
                // Leave hysteresis below the reduction threshold: a beat landing
                // across different capture blocks is not evidence of a quiet gap.
                float candidateOutput = attack + curve.gainDbForIndex(candidate);
                float lowerError = Math.abs(attack + curve.gainDbForIndex(candidate - 1) - attackGoal);
                // A coarse step can exceed tolerance while still being the closest
                // possible level. Do not permanently disqualify that destination.
                boolean threatened = (candidate > curve.minIndex() + 1
                        && candidateOutput > attackGoal + Math.max(0f, settings.toleranceDb - .75f)
                        && Math.abs(candidateOutput - attackGoal) + .75f >= lowerError)
                        || peak + curve.gainDbForIndex(candidate) > peakCeiling;
                quietEvidenceMs[candidate] = threatened ? 0L : Math.min(4000L, quietEvidenceMs[candidate] + elapsed);
            }
            quietUpdatedAt = now;
        }
        if (attack + curve.gainDbForIndex(current) - attackGoal >= settings.fastThresholdDb || peakViolation) {
            int best = current;
            float error = peakViolation ? Float.POSITIVE_INFINITY
                    : Math.abs(attack + curve.gainDbForIndex(current) - attackGoal);
            for (int i = Math.min(current - 1, maximum); i > curve.minIndex(); i--) {
                if (peakViolation && peak + curve.gainDbForIndex(i) > peakCeiling) continue;
                float candidate = Math.abs(attack + curve.gainDbForIndex(i) - attackGoal);
                if (candidate + .75f < error) { best = i; error = candidate; }
            }
            if (peakViolation && best == current) best = curve.minIndex() + 1;
            if (best < current) {
                noteReduction(now, current);
                clearDwell();
                raiseNotBeforeMs = now + settings.holdMs;
                return new Decision(best, true, "user_volume_fast_down");
            }
        }
        if (attack > loudness + 1f && current > curve.minIndex() + 1) {
            float attackOutput = attack + curve.gainDbForIndex(current);
            float lowerError = Math.abs(attack + curve.gainDbForIndex(current - 1) - attackGoal);
            if (attackOutput - attackGoal > settings.toleranceDb
                    && Math.abs(attackOutput - attackGoal) - lowerError > .75f) {
                noteReduction(now, current);
                clearDwell();
                raiseNotBeforeMs = now + settings.holdMs;
                return new Decision(current - 1, true, "user_volume_attack_down");
            }
        }
        if (currentError <= settings.toleranceDb && !peakViolation) return hold(current, "user_volume_at_target");
        int wantedDirection = output > goal || peakViolation ? -1 : 1;
        int next = current + wantedDirection;
        if (next <= curve.minIndex()) return hold(current, "user_volume_lowest_step");
        if (next > Math.min(curve.maxIndex(), maximum)) return hold(current, "user_volume_highest_step");
        if (wantedDirection > 0 && settings.strength > 0f && Float.isFinite(attackLoudness)
                && attackLoudness > loudness + Math.max(1f, settings.toleranceDb)
                && attackLoudness + curve.gainDbForIndex(next) > attackGoal - settings.toleranceDb) {
            // Do not raise into an onset near the goal. A deliberately higher target
            // still responds while the entire rising block remains well below it.
            return hold(current, "user_volume_rising_attack");
        }
        if (wantedDirection > 0 && !allowRaise) return hold(current, "user_volume_raise_policy_blocked");
        if (wantedDirection > 0 && now < raiseNotBeforeMs) {
            return hold(current, "user_volume_attack_hold");
        }
        if (wantedDirection > 0 && Float.isFinite(attackLoudness) && quietEvidenceMs[next] < minimumQuietMs) {
            return hold(current, "user_volume_recovery_stability");
        }
        if (wantedDirection > 0 && Float.isFinite(recentAttack)) {
            float recentGoal = settings.effectiveTargetDb(target, recentAttack, referenceDb, maximumTargetDb);
            float recentOutput = recentAttack + curve.gainDbForIndex(next);
            if (recentOutput > recentGoal + settings.toleranceDb
                    && Math.abs(recentOutput - recentGoal)
                    >= Math.abs(recentAttack + curve.gainDbForIndex(current) - recentGoal)) {
                return hold(current, "user_volume_recovery_stability");
            }
        }
        float candidateError = Math.abs(loudness + curve.gainDbForIndex(next) - goal);
        if (!peakViolation && currentError - candidateError <= .75f) {
            return hold(current, "user_volume_nearest_step");
        }
        if (wantedDirection > 0 && peak + curve.gainDbForIndex(next) > peakCeiling) {
            return hold(current, "user_volume_peak_limit");
        }
        if (direction != wantedDirection || since < 0L) {
            direction = wantedDirection; since = now;
        }
        long dwell = wantedDirection < 0 ? settings.downwardMs : settings.upwardMs;
        if (now - since < dwell) return new Decision(current, false,
                wantedDirection < 0 ? "user_volume_down_dwell" : "user_volume_up_dwell");
        clearDwell();
        if (wantedDirection < 0) {
            noteReduction(now, current);
            raiseNotBeforeMs = now + settings.holdMs;
        } else {
            lastRaisedIndex = next; lastRaisedAt = now;
            lastRaisedQuietMs = Float.isFinite(attackLoudness) ? quietEvidenceMs[next] : 0L;
            lastRaisedEvidenceClockMs = evidenceClockMs;
            recoveryObservedMs = 0L; recoveryObservedAt = now;
        }
        return new Decision(next, true, wantedDirection < 0 ? "user_volume_loud_down" : "user_volume_quiet_up");
    }

    private float rememberAttack(long now, float value, IndependentVolumeSettings settings) {
        if (!recentInitialized) {
            java.util.Arrays.fill(recentBuckets, Long.MIN_VALUE);
            recentInitialized = true;
        }
        long bucket = Math.max(0L, now) / 50L;
        int slot = (int) (bucket % recentBuckets.length);
        recentPeaks[slot] = recentBuckets[slot] == bucket ? Math.max(recentPeaks[slot], value) : value;
        recentBuckets[slot] = bucket;
        float peak = value;
        for (int i = 0; i < recentBuckets.length; i++) {
            if (recentBuckets[i] <= bucket && recentBuckets[i] > bucket - recentBuckets.length) {
                peak = Math.max(peak, recentPeaks[i]);
            }
        }
        // A bucket expiring is not evidence that the sound suddenly became quiet.
        // Keep the immediate attack, then release continuously at at most 6 dB/s.
        // Slower recovery/hold settings also slow this release. Missing PCM time is
        // not counted as a long quiet passage; a new target resets the envelope.
        float rate = 6000f / Math.max(1000L, 3L * settings.upwardMs + settings.holdMs);
        long elapsed = Math.max(0L, Math.min(250L, now - releaseUpdatedMs));
        releaseLevel = Float.isFinite(releaseLevel)
                ? Math.max(peak, releaseLevel - rate * elapsed / 1000f) : peak;
        releaseUpdatedMs = now;
        return releaseLevel;
    }

    private void noteReduction(long now, int current) {
        // Learn only when the previous upward command reached the observed Media
        // step and had to be reversed quickly. A rejected write cannot train this.
        if (lastRaisedAt >= 0L && now >= lastRaisedAt && now - lastRaisedAt <= 4000L
                && current == lastRaisedIndex) {
            // Learn the false quiet interval, not a fixed release-rate penalty. The
            // next loud beat refreshes quiet evidence even while the lower step holds.
            minimumQuietMs = Math.min(4000L, Math.max(minimumQuietMs,
                    lastRaisedQuietMs + evidenceClockMs - lastRaisedEvidenceClockMs + 250L));
            // A stable lower step cannot clear evidence against a higher one.
            minimumQuietIndex = Math.max(minimumQuietIndex, lastRaisedIndex);
        }
        lastRaisedAt = -1L;
        recoveryObservedMs = 0L;
    }

    void suspendAudio(long now) {
        clearDwell();
        java.util.Arrays.fill(quietEvidenceMs, 0L);
        quietUpdatedAt = -1L;
        releaseUpdatedMs = now;
        recoveryObservedAt = now;
        // Preserve recent loud history and learned failed-raise timing. A missing
        // source is neither a new listening target nor proof of sustained quiet.
    }

    void reset() {
        clearDwell(); raiseNotBeforeMs = 0L; recentInitialized = false;
        releaseLevel = Float.NaN; releaseUpdatedMs = 0L;
        minimumQuietMs = 0L; minimumQuietIndex = 0;
        java.util.Arrays.fill(quietEvidenceMs, 0L); quietUpdatedAt = -1L;
        evidenceClockMs = 0L; lastRaisedEvidenceClockMs = 0L;
        lastRaisedQuietMs = 0L; lastRaisedAt = -1L; recoveryObservedMs = 0L;
    }
    private void clearDwell() { direction = 0; since = -1L; }
    private Decision hold(int current, String why) { clearDwell(); return new Decision(current, false, why); }
}
