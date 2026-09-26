package dev.soundceiling.app;
import android.content.Context;

public final class V0118MaximumBridgeTest {
    public static void main(String[] args) {
        Context c = new Context();
        UserVolumeControl.initialize(c,c.audio);
        UserVolumeControl.setEngineActive(true);
        MediaAutoVolumeAuthority authority = StrictSafetyState.mediaAutomation(); authority.start();
        VolumeWriteTracker tracker = new VolumeWriteTracker(300);
        VolumeApplier applier = new VolumeApplier(c.audio);
        SafeVolumeController safe = new SafeVolumeController(applier,tracker,authority);
        UserVolumeActionApplier actions = new UserVolumeActionApplier(applier,safe,authority,15);
        c.audio.index=12; tracker.observeInitial(12);
        UserVolumeControl.setMaximumPercent(c,60);
        UserVolumeControl.applyLatestTarget(c,V011IndependentVolumePureTest.CURVE,actions,1000);
        check(c.audio.index==9,"lowering maximum must immediately cap physical Media, even without PCM");
        authority.pause("explicit_pause");
        UserVolumeControl.setMaximumPercent(c,39);
        UserVolumeControl.applyLatestTarget(c,V011IndependentVolumePureTest.CURVE,actions,1100);
        check(c.audio.index==5,"fractional maximum must round down, never above 39%");
        UserVolumeControl.setMaximumPercent(c,1);
        UserVolumeControl.setPercent(c,1);
        UserVolumeControl.applyLatestTarget(c,V011IndependentVolumePureTest.CURVE,actions,1200);
        check(c.audio.index==0,"unmute must not exceed a sub-step maximum");
        UserVolumeControl.setMaximumPercent(c,60);
        UserVolumeControl.setPercent(c,26);
        UserVolumeControl.applyLatestTarget(c,V011IndependentVolumePureTest.CURVE,actions,1300);
        check(c.audio.index==1,"positive target may resume at the first permitted step");
        c.audio.index=12; tracker.observeInitial(12);
        actions.applyAtStart(4,2000);
        check(c.audio.index==4,"Start must lower to the saved target before source discovery");
        c.audio.index=0; actions.applyAtStart(4,2100);
        check(c.audio.index==0,"Start must not undo native mute");
        System.out.println("V0118MaximumBridgeTest PASS");
    }
    private static void check(boolean yes,String message) { if(!yes) throw new AssertionError(message); }
}
