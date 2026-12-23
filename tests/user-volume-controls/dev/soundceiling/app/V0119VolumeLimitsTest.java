package dev.soundceiling.app;

import android.media.AudioManager;

/** Exhaust the two sliders and every possible starting step of the SM-A528B scale. */
public final class V0119VolumeLimitsTest {
    private static final ControlVolumeCurve CURVE = V011IndependentVolumePureTest.CURVE;

    private static final class CheckedAudio extends AudioManager {
        int cap;
        boolean allowUnmute;

        @Override public void setStreamVolume(int stream, int target, int flags) {
            if (target < 0 || target > cap || (target > index && !(allowUnmute && index == 0 && target == 1))) {
                throw new AssertionError("invalid command " + index + " -> " + target + " with cap " + cap);
            }
            super.setStreamVolume(stream, target, flags);
        }
    }

    public static void main(String[] args) {
        CheckedAudio audio = new CheckedAudio();
        MediaAutoVolumeAuthority authority = new MediaAutoVolumeAuthority();
        VolumeWriteTracker tracker = new VolumeWriteTracker(300);
        VolumeApplier device = new VolumeApplier(audio);
        UserVolumeActionApplier actions = new UserVolumeActionApplier(device,
                new SafeVolumeController(device, tracker, authority), authority, 0, 15);
        long now = 0;
        int cases = 0;
        for (int desired = 0; desired <= 100; desired++) {
            int expectedNominal = desired == 0 ? 0 : Math.max(1, (desired * 15 + 50) / 100);
            for (int limit = 0; limit <= 100; limit++) {
                UserVolumeLevels settings = new UserVolumeLevels(desired, limit);
                int nominal = settings.nominalIndex(CURVE);
                int cap = settings.maximumIndex(CURVE);
                audio.cap = 15 * limit / 100;
                check(nominal == expectedNominal && cap == audio.cap, "intent and maximum mapping");
                for (int initial = 0; initial <= 15; initial++) {
                    cases++;
                    int bounded = Math.min(initial, Math.min(expectedNominal, audio.cap));
                    int limited = desired == 0 ? 0 : Math.min(initial, audio.cap);
                    authority.start();
                    tracker.observeInitial(initial);
                    audio.index = initial;
                    actions.applyAtStart(nominal, cap, ++now);
                    check(audio.index == bounded, "start");
                    check(authority.paused() == (desired == 0 || cap == 0), "mute state at start");

                    authority.start();
                    authority.pause("explicit");
                    audio.index = initial;
                    actions.apply(nominal, cap, false, ++now);
                    check(audio.index == limited && "explicit".equals(authority.reason()), "limit during pause");

                    audio.index = initial;
                    audio.allowUnmute = true;
                    actions.apply(nominal, cap, true, ++now);
                    audio.allowUnmute = false;
                    int afterGesture = initial == 0 && desired > 0 && cap > 0 ? 1 : limited;
                    check(audio.index == afterGesture, "explicit bootstrap");
                    check(authority.paused() == (desired == 0 || cap == 0), "mute state after gesture");

                    authority.stop();
                    audio.index = initial;
                    actions.restoreNominalAtStop(nominal, cap, ++now);
                    check(audio.index == bounded && !authority.running(), "stop");
                }
            }
        }
        check(cases == 163216, "incomplete grid");
        System.out.println("V0119VolumeLimitsTest PASS (" + cases + " combinations, 4 paths each)");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
