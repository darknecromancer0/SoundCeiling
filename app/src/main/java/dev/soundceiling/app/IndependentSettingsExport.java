package dev.soundceiling.app;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.net.Uri;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class IndependentSettingsExport {
    static boolean share(Context context) {
        try {
            AudioManager audio = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            ControlVolumeCurve curve = new ControlVolumeCurve(audio.getStreamMinVolume(AudioManager.STREAM_MUSIC),
                    audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            String json = IndependentSettingsSnapshot.json(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE,
                    IndependentVolumePrefs.activeName(context), IndependentVolumePrefs.current(context),
                    Prefs.normalizationPreset(context) != NormalizationPreset.OFF && Prefs.normalizationStrength(context) > 0f,
                    UserVolumeControl.percent(context), UserVolumeControl.maximumPercent(context),
                    audio.getStreamVolume(AudioManager.STREAM_MUSIC), UserVolumeControl.maximumIndex(context, curve),
                    curve.maxIndex(), Prefs.currentControlProfile(context).sourcePeakThresholdDbfs, System.currentTimeMillis());
            File directory = new File(context.getCacheDir(), "shared_logs");
            if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("cache unavailable");
            File file = new File(directory, "SoundCeiling-settings-"
                    + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date()) + ".json");
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(json.getBytes(StandardCharsets.UTF_8));
            }
            Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
            Intent send = new Intent(Intent.ACTION_SEND).setType("application/json")
                    .putExtra(Intent.EXTRA_STREAM, uri).putExtra(Intent.EXTRA_TEXT, json)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri("SoundCeiling settings", uri));
            context.startActivity(Intent.createChooser(send, "Экспорт настроек SoundCeiling")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            DiagnosticLog.event("independent_settings_export", "settings=" + IndependentVolumePrefs.current(context).encode());
            return true;
        } catch (IOException | RuntimeException error) {
            DiagnosticLog.event("independent_settings_export_failed", "error=" + error.getClass().getSimpleName());
            return false;
        }
    }
    private IndependentSettingsExport() {}
}
