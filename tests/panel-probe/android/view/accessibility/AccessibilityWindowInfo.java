package android.view.accessibility;
import android.graphics.Rect;
public final class AccessibilityWindowInfo {
 public static final int TYPE_SYSTEM=3;
 public int getId() { return 7766; } public int getType() { return TYPE_SYSTEM; }
 public CharSequence getTitle() { return "VolumeDialog"; }
 public void getBoundsInScreen(Rect r) { r.left=873;r.top=534;r.right=1080;r.bottom=1248; }
 public AccessibilityNodeInfo getRoot() { return android.os.SystemClock.now<300 ? null : new AccessibilityNodeInfo(); }
 public void recycle() {}
}
