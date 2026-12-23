package dev.soundceiling.app;

/** One coherent pair of settings. Only the actuator uses the maximum. */
final class UserVolumeLevels {
    final int desiredPercent;
    final int maximumPercent;

    UserVolumeLevels(int desired, int maximum) {
        desiredPercent = DbMath.clamp(desired, 0, 100);
        maximumPercent = DbMath.clamp(maximum, 0, 100);
    }

    int nominalIndex(ControlVolumeCurve curve) {
        return desiredPercent == 0 ? curve.minIndex()
                : Math.max(curve.minIndex() + 1, curve.capIndexFromPercent(desiredPercent));
    }

    int maximumIndex(ControlVolumeCurve curve) {
        return maximumIndex(curve.minIndex(), curve.maxIndex());
    }

    int maximumIndex(int minimum, int maximum) {
        // A nearest-step rounding here would allow 6/15 at 39%.
        return minimum + (int) ((long) (maximum - minimum) * maximumPercent / 100);
    }
}
