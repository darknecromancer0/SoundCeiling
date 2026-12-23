package dev.soundceiling.app;
import android.content.Context;
import java.util.function.Consumer;
final class DiagnosticLog {
 static void event(String name,String text) {} static void transition(String name,String key,String text) {}
}
final class Prefs {
 static int reads; static Runnable beforeEdit;
 static final Memory values=new Memory();
 static Memory get(Context c) { reads++; return values; }
 static ControlProfile currentControlProfile(Context c) { reads++; return new ControlProfile(); }
 static final class Memory {
  boolean running;
  Memory edit() { if(beforeEdit!=null)beforeEdit.run(); return this; }
  Memory putBoolean(String name, boolean value) { running=value; return this; }
  boolean getBoolean(String name, boolean fallback) { return running; }
  void apply() {}
 }
}
final class RuntimeStateStore {
 static int reads; static final State value=new State();
 static State get() { reads++; return value; }
 static final class State { boolean running=true; }
}
final class ControlProfile {
 int minMediaIndex=0,maxMediaPercent=100,safetyLockPercent=100,quietIndex=0,recoveryIntervalMs=100;
 boolean safetyLockEnabled;
}
final class UserVolumeControl {
 static boolean owns, pause, relayLease; static int steps;
 static boolean ownsMedia() { return owns; }
 static boolean relayBlocksMedia() { return relayLease; }
 static int maximumIndex(Context c,ControlVolumeCurve curve) { return new UserVolumeLevels(70,40).maximumIndex(curve); }
 static void step(Context c,int direction) { steps+=direction; pause=false; }
 static int percent(Context c) { return 50; }
 static boolean paused() { return pause; }
}
final class UserVolumeOverlay {
 static int shows,hides,boundsReceived; static boolean visible,pinned;
 UserVolumeOverlay(Context c) {}
 void show(boolean explicit) { shows++; visible=true; }
 void hide() { hides++; visible=false; pinned=false; }
 void setDebugPinned(boolean value) { pinned=value; }
 boolean debugPinned() { return pinned; }
 boolean isVisible() { return visible; }
 void setNativeBounds(UserVolumeOverlayPlacement.Box b, boolean precise) { if(b!=null)boundsReceived++; }
}
final class SystemVolumePanelProbe {
 static int inspections; static Consumer<VolumePanelGeometry.Result> callback;
 SystemVolumePanelProbe(Context c, Consumer<VolumePanelGeometry.Result> result) { callback=result; }
 void inspect(android.view.accessibility.AccessibilityEvent e) { inspections++; }
 void inspectCurrentWindow() { inspections++; }
 void cancel() {} void close() {}
}
