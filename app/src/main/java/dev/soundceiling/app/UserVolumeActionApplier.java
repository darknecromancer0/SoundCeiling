package dev.soundceiling.app;

/** Explicit user intent at the same acknowledged Android write boundary as automatic steps. */
final class UserVolumeActionApplier {
    private final VolumeApplier applier;
    private final SafeVolumeController safe;
    private final MediaAutoVolumeAuthority authority;
    private final int minimum, streamMaximum;
    UserVolumeActionApplier(VolumeApplier applier, SafeVolumeController safe,
                           MediaAutoVolumeAuthority authority, int minimum, int streamMaximum) {
        this.applier = applier; this.safe = safe; this.authority = authority;
        this.minimum = minimum;
        this.streamMaximum = streamMaximum;
    }
    int currentIndex() { return applier.readIndex(); }

    private SafetySettings bounded(int maximum) {
        return new SafetySettings(minimum, streamMaximum, true, maximum, minimum, 100);
    }

    int enforceMaximum(int maximum, long now) {
        int current = currentIndex();
        return authority.running() ? safe.enforceHardMax(current, bounded(maximum), now) : current;
    }

    int applyAtStart(int nominal, int maximum, long now) {
        // A positive saved target is not permission to undo native mute.
        if (nominal <= minimum || maximum <= minimum) return apply(nominal, maximum, false, now);
        if (!authority.running()) return currentIndex();
        return lowerToNominal(nominal, maximum, now);
    }

    int apply(int nominal, int maximum, boolean unmute, long now) {
        int current = applier.readIndex();
        if (!authority.running()) return current;
        SafetySettings physical = bounded(maximum);
        if (nominal <= minimum) {
            authority.pause("media_auto_paused_user_zero");
            return safe.applyRequested(minimum, current, physical, physical.hardMax(), true,
                    now, VolumeWriteTracker.WriteOrigin.QUIET_NOW);
        }
        // Enforce even during manual pause and while capture is unavailable.
        if (physical.hardMax() <= minimum) authority.pause("media_auto_paused_maximum");
        else if (unmute) authority.resumeByUser();
        if (current > physical.hardMax()) return safe.enforceHardMax(current, physical, now);
        if (unmute && physical.hardMax() > minimum && current <= minimum) {
            return safe.applyRecovery(minimum + 1, current, physical, physical.hardMax(),
                    physical.hardMax(), now);
        }
        return current;
    }
    int restoreNominalAtStop(int nominal, int maximum, long now) {
        return lowerToNominal(nominal, maximum, now);
    }

    private int lowerToNominal(int nominal, int maximum, long now) {
        SafetySettings physical = bounded(maximum);
        int current = applier.readIndex();
        return safe.applyRequested(Math.min(current, nominal), current, physical,
                physical.hardMax(), true, now, VolumeWriteTracker.WriteOrigin.QUIET_NOW);
    }
}
