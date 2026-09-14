package android.accessibilityservice;
import java.util.Collections;
import java.util.List;
import android.view.accessibility.AccessibilityWindowInfo;
public class AccessibilityService {
 public static final String WINDOW_SERVICE="window";
 public int windowReads;
 public List<AccessibilityWindowInfo> getWindows() { windowReads++;return Collections.singletonList(new AccessibilityWindowInfo()); }
 public AccessibilityServiceInfo getServiceInfo() { return new AccessibilityServiceInfo(); }
 public android.content.res.Resources getResources() { return new android.content.res.Resources(); }
 public Object getSystemService(String name) { return new android.view.WindowManager(); }
}
