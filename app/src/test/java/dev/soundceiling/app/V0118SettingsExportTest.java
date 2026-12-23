package dev.soundceiling.app;

/** The exported artifact is also parsed by Python's independent JSON parser. */
public final class V0118SettingsExportTest {
    public static void main(String[] args) {
        IndependentVolumeSettings settings = new IndependentVolumeSettings(20,850,1200,2.2f,4.5f,.65f);
        boolean legacy = args.length == 0;
        UserVolumeLevels levels = legacy ? new UserVolumeLevels(26, 60) : new UserVolumeLevels(70, 40);
        System.out.print(IndependentSettingsSnapshot.json(legacy ? "0.11.8" : "0.11.9", legacy ? 48 : 49,
                "Бит \"A\"\n\\test", settings, true, levels, legacy ? 4 : 6, 0, 15, -10f, 123456789L));
    }
}
