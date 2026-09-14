package android.util;
public final class DisplayMetrics {
 public int widthPixels=1080,heightPixels=2400;public float density=2.8125f;
 public void setTo(DisplayMetrics m) { widthPixels=m.widthPixels;heightPixels=m.heightPixels;density=m.density; }
}
