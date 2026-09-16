package dev.soundceiling.app;

/** Regression from the PCM metronome sweep, not hand-picked controller dB inputs. */
public final class V0117RhythmRecoveryTest {
    public static void main(String[] args) {
        fixed(50,"kick",80,120,8.5f);
        fixed(40,"click",1200,30,9.5f);
        fixed(220,"kick",80,120,9f);
        fixed(20,"click",1200,30,9f);
        fixed(30,"kick",80,120,9.5f);
        fixed(41,"kick",80,120,9.5f);
        fixed(41,"kick",80,120,11.5f);
        coarseStepWithinToleranceRecovers();
        safePeakRecovers();
        phaseAndJitter();
        partialStrength();
        System.out.println("V0117RhythmRecoveryTest PASS");
    }
    private static void coarseStepWithinToleranceRecovers() {
        IndependentMediaController controller=new IndependentMediaController();
        int current=4;
        for(int t=0;t<200;t+=10) {
            IndependentMediaController.Decision d=controller.update(t,current,15,-51,-18,-13,
                    MetronomeLab.CURVE,true,true,-10,-18);
            if(d.shouldWrite)current=d.requestedIndex;
        }
        if(current!=5)throw new AssertionError("fixture must first raise to5");
        IndependentMediaController.Decision loud=controller.update(200,current,15,-51,-7,-1,
                MetronomeLab.CURVE,true,true,-10,-7);
        if(!loud.shouldWrite || loud.requestedIndex>=current)throw new AssertionError("loud onset must reduce");
        current=loud.requestedIndex;
        for(int t=210;t<15000;t+=10) {
            IndependentMediaController.Decision d=controller.update(t,current,15,-51,-17,-13,
                    MetronomeLab.CURVE,true,true,-10,-17);
            if(d.shouldWrite)current=d.requestedIndex;
        }
        if(current!=5)throw new AssertionError("nearest safe coarse step must remain recoverable: "+current);
    }
    private static void phaseAndJitter() {
        for(int phase:new int[]{17,113}) {
            MetronomeLab.Cell c=MetronomeLab.run(t->50,new MetronomeLab.Voice("kick",80,120,-6,true),
                    40000,false,phase,.12,IndependentVolumeSettings.DEFAULT)[15];
            if(c.lateReversals700>2)throw new AssertionError("phase/jitter repeats reversals: "+c.lateReversals700);
            if(c.quietFirstUp<0 || c.quietFirstUp>7000)throw new AssertionError("jitter quiet recovery blocked");
        }
    }
    private static void safePeakRecovers() {
        IndependentMediaController controller=new IndependentMediaController();
        int current=13;
        for(int t=0;t<200;t+=10) {
            IndependentMediaController.Decision d=controller.update(t,current,15,-20.5f,-16,-6,
                    MetronomeLab.CURVE,true,true,-10,-16);
            if(d.shouldWrite)current=d.requestedIndex;
        }
        if(current!=14)throw new AssertionError("peak fixture must first raise to14");
        IndependentMediaController.Decision loud=controller.update(200,current,15,-20.5f,-7,-1,
                MetronomeLab.CURVE,true,true,-10,-7);
        if(!loud.shouldWrite || loud.requestedIndex>=current)throw new AssertionError("peak onset must reduce");
        current=loud.requestedIndex;
        for(int t=210;t<15000;t+=10) {
            IndependentMediaController.Decision d=controller.update(t,current,15,-20.5f,-16,-6,
                    MetronomeLab.CURVE,true,true,-10,-16);
            if(d.shouldWrite)current=d.requestedIndex;
        }
        if(current!=14)throw new AssertionError("safe peak must remain recoverable: "+current);
    }
    private static void partialStrength() {
        for(float strength:new float[]{0f,.5f}) {
            IndependentVolumeSettings settings=new IndependentVolumeSettings(40,150,300,1.5f,6f,strength);
            MetronomeLab.Cell[] cells=MetronomeLab.run(t->50,new MetronomeLab.Voice("kick",80,120,-6,true),
                    40000,false,17,0,settings);
            for(MetronomeLab.Cell c:cells) {
                if(c.lateReversals700>2)throw new AssertionError("partial strength repeats reversals: "+strength+"/"+c.nominal);
                if(c.quietErrorDb>Math.max(settings.toleranceDb+.01f,c.quietBestErrorDb+.76f))
                    throw new AssertionError("partial strength fails quiet recovery: "+strength+"/"+c.nominal);
            }
        }
    }
    private static void fixed(int bpm,String name,int hz,int duration,float nominal) {
        MetronomeLab.Cell c=MetronomeLab.run(t->bpm,
                new MetronomeLab.Voice(name,hz,duration,-6,true),40000,false)[Math.round((nominal-1)*2)];
        if(c.lateReversals700>1)throw new AssertionError(name+" "+bpm+" BPM at "+nominal
                +" continues pumping after warmup: "+c.lateReversals700);
        if(c.quietFirstUp<0 || c.quietFirstUp>7000)throw new AssertionError("sustained quiet must recover: "+c.quietFirstUp);
    }
}
