package dev.soundceiling.app;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.media.AudioManager;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/** Exercises the real service's geometry admission independently of key ownership. */
public final class V0116ManualPanelBridgeTest {
 public static void main(String[] args) {
  VolumeKeySafetyService service=new VolumeKeySafetyService();
  AudioManager audio=new AudioManager(); ((android.content.Context)service).audio=audio;
  service.onServiceConnected();
  service.onAccessibilityEvent(new AccessibilityEvent());
  check(UserVolumeOverlay.shows==0 && SystemVolumePanelProbe.inspections==0,
    "an idle service must not show controls or inspect every native panel");
  check(VolumeKeySafetyService.showUserVolumeOverlay(), "manual panel is available while stopped");
  int before=SystemVolumePanelProbe.inspections;
  service.onAccessibilityEvent(new AccessibilityEvent());
  check(SystemVolumePanelProbe.inspections>before,
    "a visible manual panel must receive fresh native geometry even after Stop");
  SystemVolumePanelProbe.callback.accept(new VolumePanelGeometry.Result(
    new UserVolumeOverlayPlacement.Box(935,900,1035,1500), "window_nodes"));
  check(UserVolumeOverlay.boundsReceived==1, "fresh geometry reaches the visible stopped panel");
  check((service.getServiceInfo().flags & AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS)==0,
    "manual panel measurement must not arm hardware key filtering");
  audio.resetCalls(); Prefs.reads=0; RuntimeStateStore.reads=0;
  check(!service.onKeyEvent(new KeyEvent(0,24)), "stopped Up still passes through");
  check(audio.reads==0 && audio.writes==0 && audio.adjusts==0 && Prefs.reads==0 && RuntimeStateStore.reads==0,
    "stopped key callback stays free of slow I/O");
  UserVolumeOverlay.visible=false;
  before=SystemVolumePanelProbe.inspections;
  service.onAccessibilityEvent(new AccessibilityEvent());
  SystemVolumePanelProbe.callback.accept(new VolumePanelGeometry.Result(
    new UserVolumeOverlayPlacement.Box(935,950,1035,1550), "window_nodes"));
  check(SystemVolumePanelProbe.inspections==before && UserVolumeOverlay.boundsReceived==1,
    "dismissed stopped panel must ignore native events and late geometry");
  service.onDestroy();
  System.out.println("V0116ManualPanelBridgeTest PASS");
 }
 private static void check(boolean ok,String why) { if(!ok)throw new AssertionError(why); }
}
