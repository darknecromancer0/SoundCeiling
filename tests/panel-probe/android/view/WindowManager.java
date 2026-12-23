package android.view;
public final class WindowManager {
 public Display getDefaultDisplay() { return new Display(); }
 public static final class Display { public void getRealMetrics(android.util.DisplayMetrics m) {} }
}
