package dev.soundceiling.app;

import android.os.Build;

/** The same terms for the main card, overlay and accessibility services. */
final class UserVolumeLabels {
    private static final boolean SAMSUNG = "samsung".equalsIgnoreCase(Build.MANUFACTURER);
    static final String TARGET = "Целевая громкость";
    static final String MAXIMUM = SAMSUNG ? "Максимум Samsung" : "Максимум системы";
    static final String MEDIA = SAMSUNG ? "Samsung Media" : "Media";

    static String description(boolean maximum, int percent) {
        return (maximum ? MAXIMUM : TARGET) + " " + percent + "%";
    }

    private UserVolumeLabels() {}
}
