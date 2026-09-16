package dev.soundceiling.app;

import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Offline PCM -> production meter -> production controller; no Android acoustic claim. */
public final class MetronomeLab {
    static final int RATE=48000, BLOCK=480;
    static final float REFERENCE=-16.225512f;
    static final ControlVolumeCurve CURVE=ControlVolumeCurve.fromVendorRaw(0,15,
            new float[]{-80,-53,-48,-43,-38,-33,-28,-23,-21,-19,-16.5f,-14,-11,-8,-4.5f,0});
    interface Tempo { double bpm(int milliseconds); }
    static final class Voice {
        final String name; final double[] pulse, bed; final double amplitude;
        Voice(String name, int hz, int durationMs, float peakDb, boolean background) {
            this.name=name; amplitude=Math.pow(10,peakDb/20.0);
            pulse=new double[RATE*durationMs/1000]; bed=new double[RATE];
            long noise=1234567;
            for(int i=0;i<pulse.length;i++) {
                noise=(noise*1664525+1013904223)&0xffffffffL;
                double carrier=hz==0 ? (noise/(double)0xffffffffL*2-1) : Math.sin(2*Math.PI*hz*i/RATE);
                double onset=Math.min(1,i/48.0);
                pulse[i]=carrier*onset*Math.exp(-3.0*i/pulse.length);
            }
            for(int i=0;i<bed.length;i++)bed[i]=background?.04*Math.sin(2*Math.PI*220*i/RATE):0;
        }
    }
    static final class Cell {
        final IndependentMediaController controller=new IndependentMediaController();
        final float nominal, target;
        int current, writes, ups, downs, reversals700, reversals250, lateReversals700, lateWrites;
        int reversalsAll, lateReversalsAll, quietStartIndex;
        float quietErrorDb, quietBestErrorDb;
        final IndependentVolumeSettings settings;
        int lastUp=-10000, previousWrite=-10000, minimumGap=999999, quietFirstUp=-1;
        int minIndex=15,maxIndex;
        double variationDb;
        final List<String> trace=new ArrayList<>();
        Cell(float nominal, IndependentVolumeSettings settings) {
            this.settings=settings;
            this.nominal=nominal;current=Math.max(1,Math.round(nominal));
            int lo=(int)nominal,hi=Math.min(15,lo+1);
            target=REFERENCE+CURVE.gainDbForIndex(lo)+(nominal-lo)*CURVE.deltaDb(lo,hi);
        }
        void feed(int now, LoudnessMeter.Reading r, int quietStart, boolean detailed) {
            if(now==quietStart)quietStartIndex=current;
            boolean signal=r.rawPeakDbfs>-58 && r.rmsDbfs>-62;
            IndependentMediaController.Decision d=controller.update(now,current,15,target,
                    r.controlLoudnessDb,r.rawPeakDbfs,CURVE,signal,true,-10,r.momentaryDbfs,
                    settings,REFERENCE,0);
            if(!d.shouldWrite || d.requestedIndex==current)return;
            if(d.requestedIndex<=0 || d.requestedIndex>15)throw new AssertionError("unbounded actuator");
            if(d.requestedIndex>current+1)throw new AssertionError("multi-step recovery");
            if(now<quietStart) {
                writes++;if(now>=10000)lateWrites++;
                if(d.requestedIndex>current) { ups++;lastUp=now; }
                else {
                    downs++;
                    if(lastUp>=0) { reversalsAll++;if(now>=10000)lateReversalsAll++; }
                    if(now-lastUp<=700) { reversals700++;if(now>=10000)lateReversals700++; }
                    if(now-lastUp<=250)reversals250++;
                    lastUp=-10000;
                }
                if(previousWrite>=0)minimumGap=Math.min(minimumGap,now-previousWrite);
                previousWrite=now;
                variationDb+=Math.abs(CURVE.deltaDb(current,d.requestedIndex));
                minIndex=Math.min(minIndex,d.requestedIndex);maxIndex=Math.max(maxIndex,d.requestedIndex);
            } else if(d.requestedIndex>current && quietFirstUp<0)quietFirstUp=now-quietStart;
            if(detailed)trace.add(String.format(Locale.ROOT,"%d,%d,%d,%.3f,%.3f,%.3f,%s",
                    now,current,d.requestedIndex,r.controlLoudnessDb,r.momentaryDbfs,r.rawPeakDbfs,d.reason));
            current=d.requestedIndex;
        }
        void finish(LoudnessMeter.Reading r) {
            float goal=settings.effectiveTargetDb(target,r.controlLoudnessDb,REFERENCE,0);
            quietErrorDb=Math.abs(r.controlLoudnessDb+CURVE.gainDbForIndex(current)-goal);
            quietBestErrorDb=Float.POSITIVE_INFINITY;
            for(int i=1;i<=15;i++)if(r.rawPeakDbfs+CURVE.gainDbForIndex(i)<=-10)
                quietBestErrorDb=Math.min(quietBestErrorDb,Math.abs(r.controlLoudnessDb+CURVE.gainDbForIndex(i)-goal));
        }
    }
    static Cell[] run(Tempo tempo, Voice voice, int durationMs, boolean detailed) {
        return run(tempo,voice,durationMs,detailed,0,0,IndependentVolumeSettings.DEFAULT);
    }
    static Cell[] run(Tempo tempo, Voice voice, int durationMs, boolean detailed,
            int phaseMs, double jitter, IndependentVolumeSettings settings) {
        Cell[] cells=new Cell[29];
        for(int i=0;i<cells.length;i++)cells[i]=new Cell(1+i*.5f,settings);
        LoudnessMeter meter=new LoudnessMeter(RATE,1);
        short[] pcm=new short[BLOCK];
        double nextBeat=phaseMs*RATE/1000.0;long sample=0,lastBeat=-RATE;int beatNumber=0;
        LoudnessMeter.Reading reading=null;
        for(int now=0;now<durationMs+8000;now+=10) {
            double period=RATE*60/tempo.bpm(now);
            for(int i=0;i<pcm.length;i++,sample++) {
                if(sample>=nextBeat) { lastBeat=sample; nextBeat+=period*(1+jitter*Math.sin(++beatNumber*2.399963)); }
                long age=sample-lastBeat;
                double beat=now<durationMs && age<voice.pulse.length?voice.pulse[(int)age]:0;
                // Sustained quiet tail stays measurable even for the isolated-click test.
                double bed=now>=durationMs?.04*Math.sin(2*Math.PI*220*(sample%RATE)/RATE):voice.bed[(int)(sample%RATE)];
                pcm[i]=(short)Math.round(32767*voice.amplitude*(beat+bed));
            }
            reading=meter.update(pcm,pcm.length);
            for(Cell cell:cells)cell.feed(now,reading,durationMs,detailed);
        }
        for(Cell cell:cells)cell.finish(reading);
        return cells;
    }
    static void rows(PrintWriter out,String scenario,String voice,float peak,Cell[] cells) {
        for(Cell c:cells)out.printf(Locale.ROOT,"%s,%s,%.0f,%.1f,%d,%d,%d,%d,%d,%d,%d,%.1f,%d,%d,%d,%d,%d,%d,%.3f,%.3f%n",
                scenario,voice,peak,c.nominal,c.writes,c.ups,c.downs,c.reversals700,c.reversals250,
                c.lateReversals700,c.lateWrites,c.variationDb,c.minimumGap==999999?-1:c.minimumGap,c.quietFirstUp,
                c.reversalsAll,c.lateReversalsAll,c.quietStartIndex,c.current,c.quietErrorDb,c.quietBestErrorDb);
        out.flush();
    }
    public static void main(String[] args) throws Exception {
        Path out=Path.of(args[0]);Files.createDirectories(out);
        if(args.length>1 && args[1].equals("trace")) {
            int bpm=Integer.parseInt(args[2]);String voice=args[3];float nominal=Float.parseFloat(args[4]);
            Voice sound=new Voice(voice,voice.equals("kick")?80:voice.equals("noise")?0:1200,
                    voice.equals("kick")?120:voice.equals("noise")?60:30,-6,!voice.equals("isolated"));
            Cell c=run(t->bpm,sound,40000,true)[Math.round((nominal-1)*2)];
            List<String> lines=new ArrayList<>();lines.add("timeMs,from,to,slowDb,attackDb,peakDb,reason");lines.addAll(c.trace);
            Files.write(out.resolve("trace.csv"),lines);
            System.out.println("target="+c.target+" trace="+out.resolve("trace.csv"));return;
        }
        int step=args.length>1?Integer.parseInt(args[1]):1;
        int seconds=args.length>2?Integer.parseInt(args[2]):40;
        String header="scenario,voice,inputScaleDb,nominalStep,writes,ups,downs,reversals700,reversals250,lateReversals700,lateWrites,variationDb,minWriteGapMs,quietFirstUpMs,reversalsAll,lateReversalsAll,quietStartIndex,quietFinalIndex,quietErrorDb,quietBestErrorDb";
        try(PrintWriter csv=new PrintWriter(Files.newBufferedWriter(out.resolve("fixed.csv")))) {
            csv.println(header);
            for(float peak:new float[]{-6,-18}) {
                Voice[] voices={new Voice("click",1200,30,peak,true),new Voice("kick",80,120,peak,true),
                        new Voice("noise",0,60,peak,true),new Voice("isolated",1200,30,peak,false)};
                for(Voice voice:voices) {
                    for(int bpm=20;bpm<=300;bpm+=step) {
                        final int tempo=bpm;
                        rows(csv,Integer.toString(bpm),voice.name,peak,run(t->tempo,voice,seconds*1000,false));
                    }
                    System.out.println("sweep "+voice.name+" peak="+peak+" step="+step+" complete");
                }
            }
        }
        try(PrintWriter csv=new PrintWriter(Files.newBufferedWriter(out.resolve("transitions.csv")))) {
            csv.println(header);
            for(String voice:new String[]{"click","kick"}) {
                Voice sound=new Voice(voice,voice.equals("click")?1200:80,voice.equals("click")?30:120,-6,true);
                // Selected from the v0.11.6 full sweep at click9.5 / kick8.5.
                int bad=voice.equals("click")?40:50,low=voice.equals("click")?21:20,high=voice.equals("click")?298:299;
                String[] names={"ramp_up","ramp_down","bad_good_"+bad+"_150","good_bad_150_"+bad,
                        "bad_low_high_"+low+"_"+high,"bad_high_low_"+high+"_"+low};
                Tempo[] tempos={t->20+280*Math.min(1,t/120000.0),t->300-280*Math.min(1,t/120000.0),
                        t->(t/15000)%2==0?bad:150,t->(t/15000)%2==0?150:bad,
                        t->(t/15000)%2==0?low:high,t->(t/15000)%2==0?high:low};
                for(int i=0;i<names.length;i++)rows(csv,names[i],voice,-6,run(tempos[i],sound,120000,false));
                rows(csv,"phase17",voice,-6,run(t->bad,sound,40000,false,17,0,IndependentVolumeSettings.DEFAULT));
                rows(csv,"phase113",voice,-6,run(t->bad,sound,40000,false,113,0,IndependentVolumeSettings.DEFAULT));
                rows(csv,"jitter12pct",voice,-6,run(t->bad,sound,40000,false,17,.12,IndependentVolumeSettings.DEFAULT));
            }
        }
        System.out.println("MetronomeLab complete: "+out);
    }
}
