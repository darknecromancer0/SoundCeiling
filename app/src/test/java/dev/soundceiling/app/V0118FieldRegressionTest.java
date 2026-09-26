package dev.soundceiling.app;

import java.util.Collections;

/** Field failure: one silent probe must not disable unchanged YouTube for the session. */
public final class V0118FieldRegressionTest {
    public static void main(String[] args) {
        retryAfterSilentProbe();
        provisionalReferenceCanReduceBeforeLearning();
        sourceGapPreservesRecoveryHistory(false);
        sourceGapPreservesRecoveryHistory(true);
        disabledSourceCannotFinishAnUpwardDwell();
        pinnedOverlayDoesNotExpireOrTrapClose();
        System.out.println("V0118FieldRegressionTest PASS");
    }
    private static void retryAfterSilentProbe() {
        CaptureRequestCoordinator c = new CaptureRequestCoordinator(250);
        c.updateCandidates(Collections.singletonList(new CaptureRequestCoordinator.Candidate(
                new SourceDescriptor("anddea.youtube",11593,"YouTube",false,false),
                AppPolicy.on(),0,"media_session")),true,0);
        PcmCaptureRequest targeted = PcmCaptureRequest.targeted(11593);
        c.recordTargetObservation(11593,false,1500);
        check(c.reconcile(targeted,playing(1500),1500).action == CaptureRequestCoordinator.Action.OPEN_MIXED,
                "failed probe must leave targeted capture");
        // Polling the same failed backend must not postpone retry forever.
        c.recordTargetObservation(11593,false,1510);
        check(c.reconcile(PcmCaptureRequest.mixed(),playing(2000),2000).action == CaptureRequestCoordinator.Action.KEEP,
                "failed capture must not reopen in a tight loop");
        CaptureRequestCoordinator.Decision retry = c.reconcile(PcmCaptureRequest.mixed(),playing(3500),3500);
        check(retry.action == CaptureRequestCoordinator.Action.OPEN_TARGETED,
                "unchanged silent candidate must retry, not stay suppressed indefinitely");
        check(!retry.sourceConfirmed, "retry must not manufacture PCM proof");
        check(c.reconcile(targeted,playing(3510),3510).action == CaptureRequestCoordinator.Action.KEEP,
                "new retry needs a fresh observation, not the old failed result");
        c.recordTargetObservation(11593,false,5000);
        check(c.reconcile(PcmCaptureRequest.mixed(),playing(8999),8999).action == CaptureRequestCoordinator.Action.KEEP,
                "second failure should back off");
        check(c.reconcile(PcmCaptureRequest.mixed(),playing(9000),9000).action == CaptureRequestCoordinator.Action.OPEN_TARGETED,
                "backoff must remain bounded");
        c.recordTargetObservation(11593,true,9100);
        check(c.reconcile(targeted,playing(9100),9100).sourceConfirmed, "fresh PCM must restore control");
    }
    private static void provisionalReferenceCanReduceBeforeLearning() {
        UserVolumeTarget t = new UserVolumeTarget();
        t.observe(0,-12,true);
        check(!t.ready(), "one block must not finish reference learning");
        check(Float.isFinite(t.targetDb(new ControlVolumeCurve(0,15),30)),
                "first valid block must permit provisional attenuation");
        t.observe(1200,-9,true);
        check(t.ready() && Math.abs(t.referenceDb()+9)<.01, "reference must still settle on observed loud material");
    }
    private static PlaybackSnapshot playing(long t) {
        return new PlaybackSnapshot(true,Collections.singletonList(1),1,t,true,"public_playback_callback");
    }
    private static void pinnedOverlayDoesNotExpireOrTrapClose() {
        UserVolumeOverlayPolicy p = new UserVolumeOverlayPolicy();
        p.show(0); p.setPinned(true,0);
        check(!p.shouldDismiss(60000) && p.dismissDelay(60000)<0,
                "pinned bars must have no idle dismissal callback");
        check(!p.outsideTouch() && p.visible(), "outside taps must keep debug bars visible");
        p.setPinned(false,60000);
        check(!p.shouldDismiss(60001) && p.shouldDismiss(65000), "unpin must restore idle dismissal");
        p.setPinned(true,70000); p.hide(); p.show(71000);
        check(!p.pinned() && p.shouldDismiss(74000), "explicit hide/Stop must clear pin for the next show");
    }
    private static void sourceGapPreservesRecoveryHistory(boolean captureReplaced) {
        NormalizerControlCoordinator c = new NormalizerControlCoordinator();
        int physical=4;
        for(int t=0;t<200;t+=10) {
            ControlCommand d=c.onFrame(frame(t,physical,-18).build());
            if(d.kind()==ControlCommand.Kind.MEDIA_INDEX) physical=d.mediaIndex();
        }
        check(physical==5,"fixture must apply a quiet raise");
        ControlCommand down=c.onFrame(frame(200,physical,-7).build());
        check(down.kind()==ControlCommand.Kind.MEDIA_INDEX && down.mediaIndex()<physical,
                "loud onset must still attenuate immediately");
        physical=down.mediaIndex();
        if (captureReplaced) c.onCaptureReplaced(true,210);
        else c.onFrame(frame(210,physical,-18).mediaAutoVolume(false,false).build());
        for(int t=220;t<650;t+=10) {
            ControlCommand d=c.onFrame(frame(t,physical,-18).build());
            check(d.kind()!=ControlCommand.Kind.MEDIA_INDEX || d.mediaIndex()<=physical,
                    "brief missing source must not erase failed-raise history; early raise at "+t);
        }
        for(int t=650;t<15000;t+=10) {
            ControlCommand d=c.onFrame(frame(t,physical,-18).build());
            if(d.kind()==ControlCommand.Kind.MEDIA_INDEX) physical=d.mediaIndex();
        }
        check(physical==5,"sustained quiet must still recover after a source gap");
    }
    private static NormalizerControlCoordinator.Frame.Builder frame(long t,int physical,float level) {
        return V011IndependentVolumePureTest.frame(t,physical,physical,level,-51,false)
                .independentAttackLoudnessDb(level);
    }
    private static void disabledSourceCannotFinishAnUpwardDwell() {
        NormalizerControlCoordinator c=new NormalizerControlCoordinator();
        c.onFrame(frame(0,4,-13).build());
        c.onFrame(frame(300,4,-18).build());
        c.onFrame(frame(400,4,-18).effectivePolicy("pcm_silent",false,false).build());
        ControlCommand resumed=c.onFrame(frame(800,4,-18).build());
        check(resumed.kind()!=ControlCommand.Kind.MEDIA_INDEX,
                "a disabled source interval must not complete upward dwell");
    }
    private static void check(boolean yes,String message) { if(!yes) throw new AssertionError(message); }
}
