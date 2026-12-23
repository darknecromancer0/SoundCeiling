package dev.soundceiling.app;

import java.util.Locale;

/** Portable, versioned tuning snapshot; no Android permissions or preference writes. */
final class IndependentSettingsSnapshot {
    static String json(String version, int versionCode, String profile,
            IndependentVolumeSettings settings, boolean enabled, UserVolumeLevels levels,
            int physical, int streamMinimum, int streamMaximum, float peakCeiling, long atMs) {
        return String.format(Locale.US,
                "{\n  \"schemaVersion\": 1,\n  \"appVersion\": %s,\n  \"versionCode\": %d,\n"
                + "  \"capturedAtEpochMs\": %d,\n  \"profileName\": %s,\n"
                + "  \"encodedDynamics\": %s,\n  \"normalizationEnabled\": %s,\n"
                + "  \"dynamics\": {\"downwardMs\": %d, \"upwardMs\": %d, \"holdMs\": %d, "
                + "\"toleranceDb\": %.2f, \"fastThresholdDb\": %.2f, \"strength\": %.2f},\n"
                + "  \"desiredPercent\": %d,\n  \"maximumPercent\": %d,\n"
                + "  \"physicalIndex\": %d,\n  \"physicalHardMaximumIndex\": %d,\n"
                + "  \"streamMaximumIndex\": %d,\n  \"peakCeilingDbfs\": %s\n}\n",
                quote(version), versionCode, atMs, quote(profile), quote(settings.encode()), enabled,
                settings.downwardMs, settings.upwardMs, settings.holdMs, settings.toleranceDb,
                settings.fastThresholdDb, settings.strength, levels.desiredPercent, levels.maximumPercent, physical,
                levels.maximumIndex(streamMinimum, streamMaximum), streamMaximum, Float.isFinite(peakCeiling)
                        ? String.format(Locale.US,"%.2f",peakCeiling) : "null");
    }
    private static String quote(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : (value == null ? "" : value).toCharArray()) {
            if (c == '"' || c == '\\') out.append('\\').append(c);
            else if (c < 32) out.append(String.format(Locale.US,"\\u%04x",(int)c));
            else out.append(c);
        }
        return out.append('"').toString();
    }
    private IndependentSettingsSnapshot() {}
}
