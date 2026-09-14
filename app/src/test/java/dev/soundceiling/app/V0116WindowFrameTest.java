package dev.soundceiling.app;

import java.util.Collections;

public final class V0116WindowFrameTest {
    public static void main(String[] args) {
        V0115PanelGeometryTest.FakeWindow window = new V0115PanelGeometryTest.FakeWindow(7766, true,
                new UserVolumeOverlayPlacement.Box(873, 534, 1080, 1248));
        window.node = null;
        VolumePanelGeometry.Access access = new VolumePanelGeometry.Access() {
            public VolumePanelGeometry.Node source() { return null; }
            public java.util.List<VolumePanelGeometry.Window> windows() { return Collections.singletonList(window); }
        };
        VolumePanelGeometry.Result first = V0115PanelGeometryTest.reader().find(access, 7766);
        check(first.bounds == null, "207 px Samsung window frame must not be used as the 101 px capsule");
        window.node = new PaddedRoot(false);
        first = V0115PanelGeometryTest.reader().find(access, 7766);
        check(first.bounds == null, "a volume_dialog root frame is not a precise capsule node either");
        window.node = new PaddedRoot(true);
        first = V0115PanelGeometryTest.reader().find(access, 7766);
        check(first.bounds != null && first.bounds.width()==100 && first.precise(),
                "a later capsule child inside the padded root becomes the precise anchor");
        window.node = new V0115PanelGeometryTest.FakeNode(true);
        VolumePanelGeometry.Result settled = V0115PanelGeometryTest.reader().find(access, 7766);
        check(settled.bounds != null && settled.bounds.width() == 100 && settled.reason.equals("window_nodes"),
                "a later node measurement inside that same frame supplies the real capsule");
        System.out.println("V0116WindowFrameTest PASS");
    }
    private static final class PaddedRoot implements VolumePanelGeometry.Node {
        final boolean child; PaddedRoot(boolean child) { this.child=child; }
        public String packageName() { return "com.android.systemui"; }
        public String className() { return "android.widget.FrameLayout"; }
        public String resourceId() { return "com.android.systemui:id/volume_dialog"; }
        public boolean visible() { return true; }
        public UserVolumeOverlayPlacement.Box bounds() { return new UserVolumeOverlayPlacement.Box(873,534,1080,1248); }
        public VolumePanelGeometry.Node parent() { return null; }
        public int childCount() { return child?1:0; }
        public VolumePanelGeometry.Node child(int index) { return new V0115PanelGeometryTest.FakeNode(true); }
        public void recycle() {}
    }
    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
}
