package dev.soundceiling.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Pure live-capture state machine. Package candidates remain unconfirmed until targeted PCM proves them. */
final class CaptureRequestCoordinator {
    private static final long INACTIVE_CAPTURE_GRACE_MS = 1500L;
    enum Action { KEEP, OPEN_MIXED, OPEN_TARGETED, CLOSE }
    enum SourceAccessState {
        ACCESS_MISSING, NO_CANDIDATE, CANDIDATE_UNCONFIRMED, MULTIPLE_CANDIDATES,
        TARGET_CONFIRMED, TARGET_SUPPRESSED_SILENT
    }

    static final class Candidate {
        final SourceDescriptor source;
        final AppPolicy policy;
        final long observedAtMs;
        final String evidenceSource;

        Candidate(SourceDescriptor source, AppPolicy policy, long observedAtMs,
                  String evidenceSource) {
            this.source = Objects.requireNonNull(source, "source");
            this.policy = Objects.requireNonNull(policy, "policy");
            this.observedAtMs = Math.max(0L, observedAtMs);
            this.evidenceSource = evidenceSource == null ? "" : evidenceSource;
        }

        String identityKey() {
            return source.packageName + ':' + source.uid + ':' + policy.mode + ':'
                    + policy.dspPreference + ':' + policy.allowsBoundedRecovery();
        }
    }

    static final class Decision {
        final Action action;
        final PcmCaptureRequest request;
        final boolean sourceConfirmed;
        final boolean positiveControlAllowed;
        final boolean globalDspAllowed;
        final String reason;
        final Candidate candidate;

        private Decision(Action action, PcmCaptureRequest request, boolean sourceConfirmed,
                         boolean positiveControlAllowed, boolean globalDspAllowed,
                         String reason, Candidate candidate) {
            this.action = Objects.requireNonNull(action, "action");
            this.request = request;
            this.sourceConfirmed = sourceConfirmed;
            this.positiveControlAllowed = positiveControlAllowed;
            this.globalDspAllowed = globalDspAllowed;
            this.reason = reason == null ? "" : reason;
            this.candidate = candidate;
        }
    }

    private final long coalescingWindowMs;
    private List<Candidate> candidates = Collections.emptyList();
    private boolean mediaSessionAccess;
    private String candidateSignature = "";
    private long candidatesChangedAtMs;
    private int observedTargetUid = PcmCaptureRequest.NO_TARGET_UID;
    private Boolean observedTargetAudible;
    private int suppressedTargetUid = PcmCaptureRequest.NO_TARGET_UID;
    private String suppressedSignature = "";
    private long suppressedUntilMs;
    private int silentProbeFailures;
    private Candidate confirmedCandidate;
    private long inactiveSinceMs = -1L;

    CaptureRequestCoordinator(long coalescingWindowMs) {
        this.coalescingWindowMs = Math.max(0L, coalescingWindowMs);
    }

    void updateCandidates(List<Candidate> next, boolean accessAvailable, long nowMs) {
        ArrayList<Candidate> clean = new ArrayList<>();
        if (next != null) {
            for (Candidate candidate : next) if (candidate != null) clean.add(candidate);
        }
        clean.sort(Comparator.comparing((Candidate c) -> c.source.packageName)
                .thenComparingInt(c -> c.source.uid));
        String nextSignature = signature(clean, accessAvailable);
        boolean changed = !nextSignature.equals(candidateSignature);
        mediaSessionAccess = accessAvailable;
        candidates = Collections.unmodifiableList(clean);
        if (changed) {
            candidateSignature = nextSignature;
            candidatesChangedAtMs = Math.max(0L, nowMs);
            observedTargetUid = PcmCaptureRequest.NO_TARGET_UID;
            observedTargetAudible = null;
            confirmedCandidate = null;
            if (!nextSignature.equals(suppressedSignature)) {
                suppressedTargetUid = PcmCaptureRequest.NO_TARGET_UID;
                suppressedSignature = "";
                silentProbeFailures = 0;
            }
        }
    }

    void recordTargetObservation(int uid, boolean stableProgramAudio, long nowMs) {
        if (uid < 0) return;
        boolean sameFailure = observedTargetUid == uid && Boolean.FALSE.equals(observedTargetAudible)
                && suppressedSignature.equals(candidateSignature);
        observedTargetUid = uid;
        observedTargetAudible = stableProgramAudio;
        Candidate only = uniqueCandidate();
        if (stableProgramAudio && only != null && only.source.uid == uid) {
            confirmedCandidate = only;
            suppressedTargetUid = PcmCaptureRequest.NO_TARGET_UID;
            suppressedSignature = "";
            silentProbeFailures = 0;
        } else if (!stableProgramAudio) {
            confirmedCandidate = null;
            suppressedTargetUid = uid;
            suppressedSignature = candidateSignature;
            if (!sameFailure) {
                silentProbeFailures = Math.min(3, silentProbeFailures + 1);
                suppressedUntilMs = nowMs + (2000L << (silentProbeFailures - 1));
            }
        }
    }

    Decision reconcile(PcmCaptureRequest current, PlaybackSnapshot snapshot, long nowMs) {
        PcmCaptureRequest actual = current == null ? PcmCaptureRequest.mixed() : current;
        PlaybackSnapshot playback = snapshot == null
                ? new PlaybackSnapshot(false, Collections.emptyList(), 0, nowMs, false,
                "snapshot_missing") : snapshot;
        Candidate only = uniqueCandidate();
        boolean single = only != null;
        boolean confirmed = single && confirmedCandidate != null
                && sameCandidate(only, confirmedCandidate)
                && observedTargetUid == only.source.uid
                && Boolean.TRUE.equals(observedTargetAudible);
        boolean positiveAllowed = positiveControlAllowed(playback);
        boolean globalAllowed = globalDspAllowed(playback);

        if (!playback.active || playback.observedPlayers <= 0) {
            confirmedCandidate = null;
            if (actual.targeted()) {
                if (inactiveSinceMs < 0L || nowMs < inactiveSinceMs) inactiveSinceMs = nowMs;
                boolean sameOrAbsentCandidate = candidates.isEmpty()
                        || (single && actual.targetUid == only.source.uid);
                if (mediaSessionAccess && sameOrAbsentCandidate
                        && nowMs - inactiveSinceMs < INACTIVE_CAPTURE_GRACE_MS) {
                    return decision(Action.KEEP, actual, false, false, false,
                            "playback_inactive_keep_warm", only);
                }
                return decision(Action.OPEN_MIXED, PcmCaptureRequest.mixed(), false,
                        false, false, "playback_inactive_return_mixed", only);
            }
            return decision(Action.KEEP, actual, false, positiveAllowed, globalAllowed,
                    "playback_inactive", only);
        }
        inactiveSinceMs = -1L;

        if (actual.targeted()) {
            if (!single || actual.targetUid != only.source.uid) {
                confirmedCandidate = null;
                return decision(Action.OPEN_MIXED, PcmCaptureRequest.mixed(), false,
                        positiveAllowed, globalAllowed, "stale_target_return_mixed", only);
            }
            if (observedTargetUid == actual.targetUid && Boolean.FALSE.equals(observedTargetAudible)) {
                confirmedCandidate = null;
                return decision(Action.OPEN_MIXED, PcmCaptureRequest.mixed(), false,
                        positiveAllowed, globalAllowed, "target_unconfirmed_return_mixed", only);
            }
            return decision(Action.KEEP, actual, confirmed, positiveAllowed, globalAllowed,
                    confirmed ? "targeted_pcm_confirmed" : "target_probe_pending", only);
        }

        if (!mediaSessionAccess) {
            return decision(Action.KEEP, actual, false, false, false,
                    "media_session_access_unavailable", null);
        }
        if (!single) {
            return decision(Action.KEEP, actual, false, positiveAllowed, globalAllowed,
                    candidates.isEmpty() ? "no_package_candidate" : "multiple_package_candidates", null);
        }
        if (suppressedTargetUid == only.source.uid && suppressedSignature.equals(candidateSignature)) {
            if (nowMs < suppressedUntilMs) {
                return decision(Action.KEEP, actual, false, positiveAllowed, globalAllowed,
                        "target_unconfirmed_suppressed", only);
            }
            // A silent intro is not a permanent capture denial. Each retry needs
            // fresh PCM proof; never carry a failed result into the new backend.
            observedTargetUid = PcmCaptureRequest.NO_TARGET_UID;
            observedTargetAudible = null;
            suppressedTargetUid = PcmCaptureRequest.NO_TARGET_UID;
            suppressedSignature = "";
        }
        if (nowMs < candidatesChangedAtMs
                || nowMs - candidatesChangedAtMs < coalescingWindowMs) {
            return decision(Action.KEEP, actual, false, positiveAllowed, globalAllowed,
                    "source_churn_coalescing", only);
        }
        return decision(Action.OPEN_TARGETED, PcmCaptureRequest.targeted(only.source.uid), false,
                positiveAllowed, globalAllowed, "stable_candidate_probe_target", only);
    }

    Candidate confirmedCandidate() {
        return confirmedCandidate;
    }

    List<Candidate> candidates() {
        return candidates;
    }

    boolean mediaSessionAccessAvailable() {
        return mediaSessionAccess;
    }

    SourceAccessState sourceAccessState() {
        if (!mediaSessionAccess) return SourceAccessState.ACCESS_MISSING;
        if (confirmedCandidate != null) return SourceAccessState.TARGET_CONFIRMED;
        Candidate only = uniqueCandidate();
        if (only != null && suppressedTargetUid == only.source.uid
                && suppressedSignature.equals(candidateSignature)) {
            return SourceAccessState.TARGET_SUPPRESSED_SILENT;
        }
        if (candidates.size() > 1) return SourceAccessState.MULTIPLE_CANDIDATES;
        if (only != null) return SourceAccessState.CANDIDATE_UNCONFIRMED;
        return SourceAccessState.NO_CANDIDATE;
    }

    String sourceStatusLabel() {
        switch (sourceAccessState()) {
            case ACCESS_MISSING:
                return "Нет доступа: разрешите распознавание активных медиасеансов";
            case TARGET_CONFIRMED:
                return confirmedCandidate == null ? "Источник подтверждён" : confirmedCandidate.source.displayName;
            case TARGET_SUPPRESSED_SILENT: {
                Candidate only = uniqueCandidate();
                return "Кандидат " + (only == null ? "приложения" : only.source.displayName)
                        + " не дал аудио в targeted PCM";
            }
            case MULTIPLE_CANDIDATES:
                return "Не подтверждён: несколько активных источников";
            case CANDIDATE_UNCONFIRMED: {
                Candidate only = uniqueCandidate();
                return "Кандидат: " + (only == null ? "приложение" : only.source.displayName)
                        + " · ждём targeted PCM";
            }
            case NO_CANDIDATE:
            default:
                return "Доступ есть, но нет активного медиасеанса-кандидата";
        }
    }

    private Candidate uniqueCandidate() {
        return candidates.size() == 1 ? candidates.get(0) : null;
    }

    private boolean positiveControlAllowed(PlaybackSnapshot playback) {
        if (!mediaSessionAccess || candidates.isEmpty() || candidates.size() != playback.observedPlayers) {
            return false;
        }
        for (Candidate candidate : candidates) {
            if (!candidate.policy.allowsBoundedRecovery()) return false;
        }
        return true;
    }

    private boolean globalDspAllowed(PlaybackSnapshot playback) {
        if (!positiveControlAllowed(playback)) return false;
        for (Candidate candidate : candidates) {
            if (!candidate.policy.allowsDspControl()) return false;
        }
        return true;
    }

    private static Decision decision(Action action, PcmCaptureRequest request,
                                     boolean sourceConfirmed, boolean positiveControlAllowed,
                                     boolean globalDspAllowed, String reason, Candidate candidate) {
        return new Decision(action, request, sourceConfirmed, positiveControlAllowed,
                globalDspAllowed, reason, candidate);
    }

    private static String signature(List<Candidate> values, boolean accessAvailable) {
        StringBuilder out = new StringBuilder(accessAvailable ? "access:" : "no_access:");
        for (Candidate candidate : values) out.append(candidate.identityKey()).append('|');
        return out.toString();
    }

    private static boolean sameCandidate(Candidate a, Candidate b) {
        return a != null && b != null && a.identityKey().equals(b.identityKey());
    }
}
