package android.view.accessibility;
public final class AccessibilityEvent {
 public static int copies,recycled;public int id=7766;
 public CharSequence getPackageName() { return "com.android.systemui"; }
 public int getWindowId() { return id; }
 public AccessibilityNodeInfo getSource() { return null; }
 public static AccessibilityEvent obtain(AccessibilityEvent event) {
  copies++;AccessibilityEvent copy=new AccessibilityEvent();copy.id=event.id;return copy;
 }
 public void recycle() { recycled++; }
}
