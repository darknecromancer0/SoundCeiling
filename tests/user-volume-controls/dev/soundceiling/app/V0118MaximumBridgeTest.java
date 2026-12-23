package dev.soundceiling.app;
import android.content.Context;

public final class V0118MaximumBridgeTest {
    private static final ControlVolumeCurve CURVE = V011IndependentVolumePureTest.CURVE;

    public static void main(String[] args) {
        Context c = new Context();
        UserVolumeControl.initialize(c,c.audio);
        UserVolumeControl.setEngineActive(true);
        MediaAutoVolumeAuthority authority = StrictSafetyState.mediaAutomation(); authority.start();
        VolumeWriteTracker tracker = new VolumeWriteTracker(300);
        VolumeApplier applier = new VolumeApplier(c.audio);
        SafeVolumeController safe = new SafeVolumeController(applier,tracker,authority);
        UserVolumeActionApplier actions = new UserVolumeActionApplier(applier,safe,authority,0,15);
        c.audio.index=12; tracker.observeInitial(12);
        UserVolumeControl.setPercent(c,70);
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,800);
        long beforeLimit = UserVolumeControl.revision();
        UserVolumeControl.setMaximumPercent(c,40);
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,850);
        check(c.audio.index==6,"12/15 must fall to 6/15 with no PCM");
        check(UserVolumeControl.percent(c)==70,"70% intent survives a 40% physical maximum");
        check(UserVolumeControl.levels(c).nominalIndex(CURVE)==11,"nominal index represents intent");
        check(UserVolumeControl.forRevision(beforeLimit, () -> {
            throw new AssertionError("a prepared Up crossed a newer maximum");
        },6)==6,"a limit edit invalidates pending commands");
        Context reopened = new Context(c.prefs);
        reopened.audio.index=6;
        UserVolumeControl.initialize(reopened,reopened.audio);
        check(UserVolumeControl.percent(reopened)==70 && UserVolumeControl.maximumPercent(reopened)==40,
                "persisted settings survive initialization against another physical level");
        UserVolumeControl.setPercent(c,20);
        UserVolumeControl.setPercent(c,70);
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,900);
        check(UserVolumeControl.percent(c)==70 && c.audio.index==6,"set 70 while already capped at 40");
        int writes=c.audio.writes;
        UserVolumeControl.setMaximumPercent(c,100);
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,950);
        check(UserVolumeControl.percent(c)==70 && c.audio.writes==writes,"lifting cap never forces a jump");
        c.audio.index=12; tracker.observeInitial(12);
        UserVolumeControl.setMaximumPercent(c,60);
        UserVolumeControl.applyLatestTarget(c,V011IndependentVolumePureTest.CURVE,actions,1000);
        check(c.audio.index==9,"lowering maximum must immediately cap physical Media, even without PCM");
        authority.pause("explicit_pause");
        UserVolumeControl.setMaximumPercent(c,39);
        UserVolumeControl.applyLatestTarget(c,V011IndependentVolumePureTest.CURVE,actions,1100);
        check(c.audio.index==5,"fractional maximum must round down, never above 39%");
        check(authority.paused() && "explicit_pause".equals(authority.reason()),
                "a cap-only action cannot cancel an explicit pause");
        UserVolumeControl.setMaximumPercent(c,100);
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,1150);
        check(authority.paused() && c.audio.index==5,"raising maximum also leaves a manual pause intact");
        UserVolumeControl.setMaximumPercent(c,1);
        UserVolumeControl.setPercent(c,1);
        UserVolumeControl.applyLatestTarget(c,V011IndependentVolumePureTest.CURVE,actions,1200);
        check(c.audio.index==0,"unmute must not exceed a sub-step maximum");
        check(UserVolumeControl.percent(c)==1 && authority.paused(),"a sub-step ceiling mutes only the actuator");
        UserVolumeControl.setMaximumPercent(c,60);
        UserVolumeControl.setPercent(c,26);
        UserVolumeControl.applyLatestTarget(c,V011IndependentVolumePureTest.CURVE,actions,1300);
        check(c.audio.index==1,"positive target may resume at the first permitted step");
        c.audio.index=12; tracker.observeInitial(12);
        UserVolumeControl.applyAtStart(c,CURVE,actions,2000);
        check(c.audio.index==4,"Start must lower to the saved target before source discovery");
        c.audio.index=0; UserVolumeControl.applyAtStart(c,CURVE,actions,2100);
        check(c.audio.index==0,"Start must not undo native mute");
        UserVolumeControl.setMaximumPercent(c,100);
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,2200);
        check(c.audio.index==0,"a maximum-only edit cannot unmute native zero");
        UserVolumeControl.setPercent(c,70);
        UserVolumeControl.setMaximumPercent(c,40);
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,2300);
        check(c.audio.index==0,"a pending explicit unmute expires when the revision changes");
        UserVolumeControl.resumeByUser(c);
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,2400);
        check(c.audio.index==1,"Continue above a low cap uses a single permitted step");
        VolumeWriteTracker.Observation continued = tracker.observe(c.audio.index,2401,6);
        check(continued.isTrustedAppAck()
                && continued.writeOrigin==VolumeWriteTracker.WriteOrigin.USER_UNMUTE,
                "an explicit unmute must not be reported as an automatic PCM raise");
        check(safe.unmuteByUser(1,new SafetySettings(0,15,true,6,0,100),2402)==1 && c.audio.index==1,
                "explicit unmute is only valid at the stream minimum");
        c.audio.index=0;
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,2450);
        check(c.audio.index==0,"a duplicated refresh cannot replay unmute");
        UserVolumeControl.setPercent(c,0);
        UserVolumeControl.setMaximumPercent(c,100);
        c.audio.index=4;
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,2500);
        check(authority.paused() && c.audio.index==0,"a limit refresh still applies the latest zero target");
        UserVolumeControl.setPercent(c,70);
        authority.stop();
        UserVolumeControl.setEngineActive(false);
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,2600);
        check(!authority.running() && c.audio.index==0,"late intent cannot undo Stop");
        UserVolumeControl.setMaximumPercent(c,40);
        c.audio.index=12;
        UserVolumeControl.restoreAtStop(c,CURVE,actions,2650);
        check(c.audio.index==6,"Stop restoration must respect a maximum below nominal");
        c.audio.index=2;
        UserVolumeControl.restoreAtStop(c,CURVE,actions,2700);
        check(c.audio.index==2,"Stop may not raise an already quieter actuator");
        UserVolumeControl.setEngineActive(true);
        authority.start();
        c.audio.index=12;
        UserVolumeControl.applyAtStart(c,CURVE,actions,2800);
        check(c.audio.index==6 && UserVolumeControl.percent(c)==70,"Start limits the actuator only");
        c.audio.index=0;
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,2900);
        check(c.audio.index==0,"delayed unmute from an old session cannot revive a new one");
        UserVolumeControl.setMaximumPercent(c,39);
        c.audio.index=12;
        UserVolumeControl.enforceMaximum(c,CURVE,actions,3000);
        check(c.audio.index==5 && UserVolumeControl.percent(c)==70,
                "overshoot latch uses current cap before service refresh");
        c.audio.index=2;
        UserVolumeControl.enforceMaximum(c,CURVE,actions,3050);
        check(c.audio.index==2,"a stale overshoot cannot raise a fresh lower read");
        UserVolumeControl.setRelayBlocksMedia(true);
        c.audio.index=12;
        UserVolumeControl.enforceMaximum(c,CURVE,actions,3100);
        UserVolumeControl.applyLatestTarget(c,CURVE,actions,3150);
        UserVolumeControl.restoreAtStop(c,CURVE,actions,3200);
        check(c.audio.index==12,"ordinary paths stay out of a Relay lease");
        UserVolumeControl.setRelayBlocksMedia(false);
        System.out.println("V0118MaximumBridgeTest PASS");
    }
    private static void check(boolean yes,String message) { if(!yes) throw new AssertionError(message); }
}
