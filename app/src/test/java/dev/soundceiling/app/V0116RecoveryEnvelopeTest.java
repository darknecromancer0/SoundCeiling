package dev.soundceiling.app;

/** Reproduces coarse 3/4 pumping at the source/target levels in the September 14 log. */
public final class V0116RecoveryEnvelopeTest {
    private static final ControlVolumeCurve CURVE = V011IndependentVolumePureTest.CURVE;
    public static void main(String[] args) {
        IndependentMediaController c = new IndependentMediaController();
        int current = 4, raises = 0;
        for (int t = 0; t < 5500; t += 10) {
            boolean beat = t % 1100 < 30;
            IndependentMediaController.Decision d = c.update(t, current, 15, -51.14542f,
                    beat ? -11.56f : -14.62f, beat ? -2.14f : -12.96f,
                    CURVE, true, true, -10f, beat ? -8.91f : -21.97f);
            if (d.shouldWrite) {
                if (d.requestedIndex > current) raises++;
                current = d.requestedIndex;
            }
            if (t == 0) check(current == 3, "the first loud beat still reduces immediately");
        }
        check(raises == 0, "short lulls between repeated beats must not pump Media 3 to 4 and back");
        boolean recovered = false;
        for (int t = 5500; t < 9000; t += 10) {
            IndependentMediaController.Decision d = c.update(t, current, 15, -51.14542f,
                    -18f, -13f, CURVE, true, true, -10f, -22f);
            if (d.shouldWrite) {
                check(d.requestedIndex == current + 1, "quiet recovery remains one step");
                recovered = true; break;
            }
        }
        check(recovered, "a real quiet passage must recover without a restart");
        adaptsAfterReversal(new int[] {1450,1450,1450,1450,1450,1450,1450,1450});
        adaptsAfterReversal(new int[] {1500,1500,1500,1500,1500,1500,1500,1500});
        adaptsAfterReversal(new int[] {2000,2000,2000,2000,2000,2000,2000,2000});
        adaptsAfterReversal(new int[] {1450,1500,1750,1900,1450,2000,1550,1900});
        System.out.println("V0116RecoveryEnvelopeTest PASS");
    }
    private static void adaptsAfterReversal(int[] intervals) {
        IndependentMediaController c = new IndependentMediaController();
        int current=4, at=0, lastUp=-10000, reversals=0;
        for (int interval : intervals) {
            for (int phase=0; phase<interval; phase+=10, at+=10) {
                boolean beat=phase<30;
                IndependentMediaController.Decision d=c.update(at,current,15,-51.14542f,
                        beat?-11.56f:-14.62f,beat?-2.14f:-12.96f,
                        CURVE,true,true,-10f,beat?-8.91f:-21.97f);
                if (d.shouldWrite) {
                    if (d.requestedIndex>current) lastUp=at;
                    else if (at-lastUp<=700) reversals++;
                    current=d.requestedIndex;
                }
            }
        }
        check(reversals<=2,"recovery must learn from failed raises instead of repeating short reversals at "
                + java.util.Arrays.toString(intervals) + "; reversals="+reversals);
        boolean recovered=false;
        for (int quiet=0; quiet<6000; quiet+=10) {
            IndependentMediaController.Decision d=c.update(at+quiet,current,15,-51.14542f,
                    -18f,-13f,CURVE,true,true,-10f,-22f);
            if (d.shouldWrite && d.requestedIndex==current+1) { recovered=true; break; }
        }
        check(recovered,"learned recovery restraint must not freeze a sustained quiet passage");
        c.update(at+6100,3,15,-38,-9,-1,CURVE,true,true,-10,-7);
        IndependentMediaController.Decision explicit=c.update(at+6300,3,15,-38,-9,-1,CURVE,true,true,-10,-7);
        check(explicit.shouldWrite && explicit.requestedIndex==4,"a newer user target clears learned restraint");
    }
    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
}
