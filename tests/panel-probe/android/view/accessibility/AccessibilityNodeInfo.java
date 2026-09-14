package android.view.accessibility;
import android.graphics.Rect;
public final class AccessibilityNodeInfo {
 public CharSequence getPackageName() { return "com.android.systemui"; }
 public CharSequence getClassName() { return "android.widget.SeekBar"; }
 public String getViewIdResourceName() { return "com.android.systemui:id/volume_media"; }
 public boolean isVisibleToUser() { return true; }
 public void getBoundsInScreen(Rect r) { r.left=926;r.top=587;r.right=1027;r.bottom=1178; }
 public AccessibilityNodeInfo getParent() { return null; } public int getChildCount() { return 0; }
 public AccessibilityNodeInfo getChild(int index) { return null; } public void recycle() {}
}
