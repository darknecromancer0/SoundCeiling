package dev.soundceiling.app;
import android.media.AudioManager;
import android.os.Handler;

public final class V0118DebugPanelBridgeTest {
 public static void main(String[] args) {
  VolumeKeySafetyService s=new VolumeKeySafetyService();
  AudioManager audio=new AudioManager(); ((android.content.Context)s).audio=audio;
  s.onServiceConnected();
  require(!VolumeKeySafetyService.setDebugPanelsPinned(true),"idle service must not start a persistent native panel");
  UserVolumeControl.owns=true; StrictSafetyState.mediaAutomation().start();
  StrictSafetyState.setEngineRunning(s,true);
  require(VolumeKeySafetyService.setDebugPanelsPinned(true),"active ordinary engine can pin");
  int shown=audio.adjusts;
  Handler.tickDelayed();
  require(audio.adjusts>shown && audio.writes==0 && audio.media==6,
    "debug heartbeat must show Media UI without setting its index");
  require(VolumeKeySafetyService.debugPanelsPinned(),"debug remains pinned while running");
  UserVolumeControl.owns=false; StrictSafetyState.setEngineRunning(s,false);
  shown=audio.adjusts; Handler.flush(); Handler.tickDelayed();
  require(audio.adjusts==shown && !VolumeKeySafetyService.debugPanelsPinned(),"Stop must cancel heartbeat and pin");
  UserVolumeControl.owns=true; StrictSafetyState.setEngineRunning(s,true);
  VolumeKeySafetyService.setDebugPanelsPinned(true);
  VolumeKeySafetyService.setDebugPanelsPinned(false);
  shown=audio.adjusts; Handler.tickDelayed();
  require(audio.adjusts==shown,"manual unpin cancels native heartbeat");
  VolumeKeySafetyService.setDebugPanelsPinned(true); s.onDestroy();
  shown=audio.adjusts; Handler.tickDelayed();
  require(audio.adjusts==shown && !VolumeKeySafetyService.debugPanelsPinned(),"disconnect cancels heartbeat");
  System.out.println("V0118DebugPanelBridgeTest PASS");
 }
 private static void require(boolean yes,String message) { if(!yes)throw new AssertionError(message); }
}
