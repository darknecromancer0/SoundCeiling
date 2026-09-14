package android.os;
import java.util.Comparator;
import java.util.PriorityQueue;
/** Deterministic Android queue boundary; tests execute production probe code. */
public final class Handler {
 private static long order;
 private static final PriorityQueue<Item> queue=new PriorityQueue<>(Comparator
   .comparingLong((Item i)->i.due).thenComparingLong(i->i.order));
 private static final class Item {
  final Handler owner; final Runnable work; final long due,order;
  Item(Handler owner,Runnable work,long due) { this.owner=owner;this.work=work;this.due=due;this.order=Handler.order++; }
 }
 public Handler(Looper looper) {}
 public boolean post(Runnable r) { return postDelayed(r,0); }
 public boolean postDelayed(Runnable r,long delay) { queue.add(new Item(this,r,SystemClock.now+delay));return true; }
 public void removeCallbacksAndMessages(Object token) { queue.removeIf(i->i.owner==this); }
 public static void advanceTo(long until) {
  int budget=1000;
  while(!queue.isEmpty() && queue.peek().due<=until) {
   if(--budget==0)throw new AssertionError("unbounded probe queue");
   Item item=queue.remove();SystemClock.now=item.due;item.work.run();
  }
  SystemClock.now=until;
 }
 public static void reset() { queue.clear();SystemClock.now=0; }
}
