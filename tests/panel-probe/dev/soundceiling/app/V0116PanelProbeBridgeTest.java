package dev.soundceiling.app;
import java.util.ArrayList;
import java.util.List;
import android.os.Handler;
import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
/** Real asynchronous probe + geometry reader, deterministic Android I/O boundaries. */
public final class V0116PanelProbeBridgeTest {
 public static void main(String[] args) {
  Handler.reset();
  AccessibilityService service=new AccessibilityService();
  List<VolumePanelGeometry.Result> answers=new ArrayList<>();
  SystemVolumePanelProbe probe=new SystemVolumePanelProbe(service,answers::add);
  probe.inspectCurrentWindow();
  Handler.advanceTo(0);
  check(answers.size()==1 && answers.get(0).bounds==null,"opening frame is not a capsule");
  Handler.advanceTo(1000);
  check(answers.size()==3 && answers.get(2).precise() && answers.get(2).bounds.top==587,
    "native nodes appearing after animation must settle the same opening without another event");
  Handler.advanceTo(5000);
  check(service.windowReads==3,"settling must stop after the bounded sequence");
  probe.close();

  Handler.reset();answers.clear();service.windowReads=0;
  probe=new SystemVolumePanelProbe(service,answers::add);
  probe.inspect(new AccessibilityEvent());
  probe.cancel(); // Stop before worker has run.
  Handler.advanceTo(1000);
  check(service.windowReads==0 && answers.isEmpty(),"Stop rejects queued geometry before Binder access/publication");
  check(AccessibilityEvent.copies==AccessibilityEvent.recycled,"cancelled event copy is released");
  probe.inspectCurrentWindow(); // A new manual show immediately after Stop is legitimate.
  Handler.advanceTo(1000);
  check(service.windowReads==1 && answers.size()==1,"cancel does not poison a new manual request");
  probe.cancel();
  Handler.advanceTo(2000);
  check(service.windowReads==1 && answers.size()==1,"Stop cancels already scheduled settling reads");
  probe.close();

  Handler.reset();answers.clear();service.windowReads=0;
  probe=new SystemVolumePanelProbe(service,answers::add);
  probe.inspectCurrentWindow();
  probe.inspect(new AccessibilityEvent()); // Stronger event supersedes the window-only request.
  Handler.advanceTo(0);
  check(service.windowReads==1 && answers.size()==1,"native event upgrades, rather than duplicates, opening work");
  probe.close();
  Handler.advanceTo(1000);
  check(service.windowReads==1 && answers.size()==1,"closed probe does not publish delayed work");
  check(AccessibilityEvent.copies==AccessibilityEvent.recycled,"all copied events are released");
  System.out.println("V0116PanelProbeBridgeTest PASS");
 }
 private static void check(boolean ok,String why) { if(!ok)throw new AssertionError(why); }
}
