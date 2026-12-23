package dev.soundceiling.app;

/**
 * Internal timings up to return from the Media write/readback path, all on the
 * monotonic clock. The read call and the age of the captured block may overlap.
 * Neither measures when the speaker actually changed level.
 */
final class CaptureTiming {
    final long readCallMs;
    final long captureToReadMs;
    final long readToApplyMs;
    final long applyCallMs;
    final long readToWriteMs;
    final long captureToWriteMs;

    CaptureTiming(long blockEndNs, long beforeReadNs, long afterReadNs,
                  long beforeApplyNs, long afterApplyNs) {
        boolean aligned = blockEndNs > 0 && blockEndNs <= afterReadNs;
        readCallMs = duration(beforeReadNs, afterReadNs);
        captureToReadMs = aligned ? duration(blockEndNs, afterReadNs) : -1L;
        readToApplyMs = duration(afterReadNs, beforeApplyNs);
        applyCallMs = duration(beforeApplyNs, afterApplyNs);
        readToWriteMs = duration(afterReadNs, afterApplyNs);
        captureToWriteMs = aligned ? duration(blockEndNs, afterApplyNs) : -1L;
    }

    private static long duration(long startNs, long endNs) {
        return endNs < startNs ? -1L : (endNs - startNs) / 1_000_000L;
    }
}
