package dev.soundceiling.app;

import org.junit.Test;
import static org.junit.Assert.*;

/** Reuse the portable regression fixtures from Gradle and Android Studio. */
public final class IndependentVolumeGradleTest {
    @Test public void independentTargets() throws Exception {
        V011IndependentVolumePureTest.main(new String[0]);
        V0113StrengthTest.main(new String[0]);
        V0113LevelTelemetryTest.main(new String[0]);
    }

    @Test public void reactionAndPeakSafety() throws Exception {
        V0111ReactionPureTest.main(new String[0]);
        V0112AdvancedDynamicsTest.main(new String[0]);
        V0114ReactionTest.main(new String[0]);
        V0115RisingAttackTest.main(new String[0]);
    }

    @Test public void recoveryAndRetry() throws Exception {
        V0116RecoveryEnvelopeTest.main(new String[0]);
        V0117RhythmRecoveryTest.main(new String[0]);
        V0118FieldRegressionTest.main(new String[0]);
    }

    @Test public void panelAndKeyPolicy() throws Exception {
        V011VolumeUiPureTest.main(new String[0]);
        V0111OverlayPureTest.main(new String[0]);
        V0114OverlayPlacementTest.main(new String[0]);
        V0115PanelGeometryTest.main(new String[0]);
        V0116WindowFrameTest.main(new String[0]);
    }

    @Test public void stopInvalidatesSession() throws Exception {
        V011EngineSessionGatePureTest.main(new String[0]);
    }

    @Test public void nonZeroRouteMinimumAndFinerSteps() {
        for (int min : new int[] {0, 1, 3}) {
            for (int range : new int[] {1, 15, 25, 100, 150}) {
                ControlVolumeCurve curve = new ControlVolumeCurve(min, min + range);
                int nominal = new UserVolumeLevels(70, 100).nominalIndex(curve);
                for (int maximum = 0; maximum <= 100; maximum++) {
                    UserVolumeLevels levels = new UserVolumeLevels(70, maximum);
                    assertEquals(nominal, levels.nominalIndex(curve));
                    int allowed = levels.maximumIndex(curve) - min;
                    assertTrue(allowed * 100 <= range * maximum);
                    assertTrue((allowed + 1) * 100 > range * maximum);
                }
            }
        }
    }
}
