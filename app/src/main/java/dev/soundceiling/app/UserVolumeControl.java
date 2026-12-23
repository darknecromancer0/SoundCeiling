package dev.soundceiling.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import java.util.function.IntSupplier;

/** User intent shared by the in-app card, Accessibility panel and ordinary capture service. */
final class UserVolumeControl {
    static final String ACTION_CHANGED = "dev.soundceiling.app.USER_VOLUME_CHANGED";
    private static final String VOLUME = "independent_user_volume_percent";
    private static final String MAXIMUM = "independent_user_volume_maximum";
    private static final Object TARGET_LOCK = new Object();
    private static volatile long targetRevision;
    // A service intent is a refresh, never independent authority to unmute Media.
    private static long unmuteRevision = -1;
    private static volatile boolean engineActive;
    private static volatile boolean relayBlocksMedia;

    static void initialize(Context context, AudioManager audio) {
        synchronized (TARGET_LOCK) {
            SharedPreferences prefs = Prefs.get(context);
            if (prefs.contains(VOLUME)) return;
            int min = audio.getStreamMinVolume(AudioManager.STREAM_MUSIC);
            int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            int current = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
            ControlProfile old = Prefs.currentControlProfile(context);
            int maximum = old.safetyLockEnabled ? old.safetyLockPercent : 100;
            int percent = Math.round(100f * (current - min) / Math.max(1, max - min));
            prefs.edit().putInt(VOLUME, clamp(percent)).putInt(MAXIMUM, maximum).apply();
        }
    }
    static UserVolumeLevels levels(Context context) {
        synchronized (TARGET_LOCK) {
            ensureInitialized(context);
            SharedPreferences prefs = Prefs.get(context);
            return new UserVolumeLevels(prefs.getInt(VOLUME, 0), prefs.getInt(MAXIMUM, 100));
        }
    }
    static int percent(Context context) {
        return levels(context).desiredPercent;
    }
    static int maximumPercent(Context context) {
        return levels(context).maximumPercent;
    }
    static void setPercent(Context context, int value) {
        setValue(context, value, true);
    }
    static void setMaximumPercent(Context context, int value) {
        synchronized (TARGET_LOCK) {
            UserVolumeLevels old = levels(context);
            int maximum = clamp(value);
            Prefs.get(context).edit().putInt(MAXIMUM, maximum).apply();
            targetRevision++;
            DiagnosticLog.event("user_volume_limit", "from=" + old.maximumPercent + " to=" + maximum
                    + " desiredPercent=" + old.desiredPercent + " revision=" + targetRevision);
            requestRefresh(context);
        }
    }
    static void step(Context context, int direction) {
        AudioManager audio = audio(context);
        int step = Math.max(1, Math.round(100f / Math.max(1,
                audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC))));
        synchronized (TARGET_LOCK) {
            setValue(context, percent(context) + Integer.signum(direction) * step, true);
        }
    }
    /** Observed native movement is a delta of intent, never an absolute user target. */
    static void observeNativeDelta(Context context, int delta, int physicalMaximum) {
        if (delta == 0 || !ownsMedia()) return;
        synchronized (TARGET_LOCK) {
            int wanted = percent(context) + Math.round(100f * delta / Math.max(1, physicalMaximum));
            // Android already moved Media. Never bootstrap a native mute from this observation.
            setValue(context, wanted, false);
        }
    }
    private static void setValue(Context context, int value, boolean explicitAction) {
        synchronized (TARGET_LOCK) {
            ensureInitialized(context);
            int old = Prefs.get(context).getInt(VOLUME, 0);
            int next = clamp(value);
            // A positive desired level always continues ordinary normalization. Physical
            // keys change this target, never a second, independent Media step.
            boolean resume = next > 0;
            if (ownsMedia() && !resume) StrictSafetyState.mediaAutomation().pause("media_auto_paused_user_zero");
            Prefs.get(context).edit().putInt(VOLUME, next).apply();
            targetRevision++;
            if (ownsMedia() && resume) {
                StrictSafetyState.mediaAutomation().resumeByUser();
                if (explicitAction) unmuteRevision = targetRevision;
            }
            DiagnosticLog.event("user_volume_intent", "from=" + old + " to=" + next
                    + " maximum=" + maximumPercent(context) + " resume=" + resume
                    + " explicit=" + explicitAction + " revision=" + targetRevision);
            requestRefresh(context);
        }
    }
    private static void requestRefresh(Context context) {
        if (ownsMedia()) context.startService(new Intent(context, NormalizerService.class).setAction(ACTION_CHANGED));
    }
    static long revision() { return targetRevision; }
    static int forRevision(long expected, IntSupplier action, int fallback) {
        synchronized (TARGET_LOCK) {
            return expected == targetRevision ? action.getAsInt() : fallback;
        }
    }
    /** Called inside the service session gate; delayed intents carry no authority of their own. */
    static int applyLatestTarget(Context context, ControlVolumeCurve curve,
            UserVolumeActionApplier actions, long now) {
        synchronized (TARGET_LOCK) {
            if (!ownsMedia()) return actions.currentIndex();
            UserVolumeLevels current = levels(context);
            boolean unmute = unmuteRevision == targetRevision && !paused();
            unmuteRevision = -1;
            return actions.apply(current.nominalIndex(curve), current.maximumIndex(curve), unmute, now);
        }
    }
    static int applyAtStart(Context context, ControlVolumeCurve curve,
            UserVolumeActionApplier actions, long now) {
        synchronized (TARGET_LOCK) {
            if (!ownsMedia()) return actions.currentIndex();
            UserVolumeLevels current = levels(context);
            return actions.applyAtStart(current.nominalIndex(curve), current.maximumIndex(curve), now);
        }
    }
    /** The overshoot latch must not use a stale settings cache or consume a pending gesture. */
    static int enforceMaximum(Context context, ControlVolumeCurve curve,
            UserVolumeActionApplier actions, long now) {
        synchronized (TARGET_LOCK) {
            if (!ownsMedia()) return actions.currentIndex();
            return actions.enforceMaximum(maximumIndex(context, curve), now);
        }
    }
    static int restoreAtStop(Context context, ControlVolumeCurve curve,
            UserVolumeActionApplier actions, long now) {
        synchronized (TARGET_LOCK) {
            if (relayBlocksMedia()) return actions.currentIndex();
            UserVolumeLevels current = levels(context);
            return actions.restoreNominalAtStop(current.nominalIndex(curve), current.maximumIndex(curve), now);
        }
    }
    static boolean ownsMedia() {
        return engineActive && !relayBlocksMedia();
    }
    static int maximumIndex(Context context, ControlVolumeCurve curve) {
        return levels(context).maximumIndex(curve);
    }
    static boolean relayBlocksMedia() {
        return relayBlocksMedia || StrictSafetyState.relayKeyAuthority().ownsKeys();
    }
    // A Media-zero lease starts before Relay owns keys and can outlive its renderer.
    static void setRelayBlocksMedia(boolean value) {
        synchronized (TARGET_LOCK) {
            if (relayBlocksMedia != value) targetRevision++;
            relayBlocksMedia = value;
        }
    }
    static boolean paused() { return StrictSafetyState.mediaAutomation().paused(); }
    static void setEngineActive(boolean value) {
        synchronized (TARGET_LOCK) {
            if (engineActive != value) targetRevision++;
            engineActive = value;
        }
    }
    static void pauseByUser(Context context) {
        synchronized (TARGET_LOCK) {
            if (!ownsMedia()) return;
            StrictSafetyState.mediaAutomation().pause("media_auto_paused_by_user");
            targetRevision++;
            requestRefresh(context);
        }
    }
    static void resumeByUser(Context context) {
        synchronized (TARGET_LOCK) {
            if (!ownsMedia()) return;
            setValue(context, percent(context), true);
        }
    }
    private static void ensureInitialized(Context context) {
        if (!Prefs.get(context).contains(VOLUME)) initialize(context, audio(context));
    }
    private static AudioManager audio(Context context) {
        return (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
    }
    private static int clamp(int value) { return Math.max(0, Math.min(100, value)); }
    private UserVolumeControl() {}
}
