package dev.soundceiling.app;

/** The exported artifact is also parsed by Python's independent JSON parser. */
public final class V0118SettingsExportTest {
    public static void main(String[] args) {
        IndependentVolumeSettings settings = new IndependentVolumeSettings(20,850,1200,2.2f,4.5f,.65f);
        System.out.print(IndependentSettingsSnapshot.json("0.11.8",48,"Бит \"A\"\n\\test",settings,
                true,26,60,4,9,15,-10f,123456789L));
    }
}
