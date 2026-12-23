package dev.soundceiling.app;

import static org.junit.Assert.*;

import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.SeekBar;

import androidx.test.platform.app.InstrumentationRegistry;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Real framework controls. Uses isolated settings and never starts capture or writes Media. */
public final class UserVolumeUiTest {
    private Context context;

    @Before public void setUp() {
        Context app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context = new ContextWrapper(app) {
            @Override public SharedPreferences getSharedPreferences(String name, int mode) {
                return super.getSharedPreferences("test_independent_" + name, mode);
            }
            @Override public ComponentName startService(Intent intent) {
                throw new AssertionError("Unexpected service launch");
            }
        };
        assertFalse(UserVolumeControl.ownsMedia());
        assertFalse(UserVolumeControl.relayBlocksMedia());
        Prefs.get(context).edit().clear().commit();
        UserVolumeControl.setPercent(context, 70);
        UserVolumeControl.setMaximumPercent(context, 40);
    }

    @After public void tearDown() {
        UserVolumeControl.setRelayBlocksMedia(false);
        Prefs.get(context).edit().clear().commit();
    }

    @Test public void exportUsesSavedPairAndRealRoute() throws Exception {
        AudioManager audio = context.getSystemService(AudioManager.class);
        int min = audio.getStreamMinVolume(AudioManager.STREAM_MUSIC);
        int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        JSONObject snapshot = new JSONObject(IndependentSettingsExport.snapshot(context));
        assertEquals(BuildConfig.VERSION_NAME, snapshot.getString("appVersion"));
        assertEquals(BuildConfig.VERSION_CODE, snapshot.getInt("versionCode"));
        assertEquals(70, snapshot.getInt("desiredPercent"));
        assertEquals(40, snapshot.getInt("maximumPercent"));
        assertEquals(min + (max - min) * 40 / 100, snapshot.getInt("physicalHardMaximumIndex"));
        assertEquals(max, snapshot.getInt("streamMaximumIndex"));
        assertLevels(70, 40);
    }

    @Test public void bothCardsAcceptTargetAboveMaximum() {
        onUi(() -> {
            for (boolean compact : new boolean[] {false, true}) {
                UserVolumeCard card = new UserVolumeCard(context, compact, null);
                SeekBar target = seekBar(card, 0), limit = seekBar(card, 1);
                assertEquals(70, target.getProgress());
                assertEquals(40, limit.getProgress());
                assertEquals(100, target.getMax());
                setProgress(limit, 0);
                assertEquals(70, target.getProgress());
                setProgress(target, 96);
                assertLevels(96, 0);
                setProgress(limit, 40);
                setProgress(target, 70);
                assertLevels(70, 40);
                assertTrue(target.getContentDescription().toString().contains("70"));
                assertTrue(limit.getContentDescription().toString().contains("40"));
            }
        });
    }

    @Test public void capsuleRangeKeyboardAndAccessibilityActionsAreIndependent() {
        onUi(() -> {
            UserVolumeCapsules capsules = new UserVolumeCapsules(context, 600, () -> {}, () -> {});
            View target = ((ViewGroup) capsules.getChildAt(0)).getChildAt(0);
            View limit = capsules.getChildAt(1);
            assertRange(target, 70);
            assertRange(limit, 40);
            setProgress(target, 92);
            assertLevels(92, 40);
            assertTrue(target.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null));
            assertLevels(97, 40);
            assertTrue(target.onKeyDown(KeyEvent.KEYCODE_DPAD_UP,
                    new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP)));
            assertLevels(100, 40);
            setProgress(limit, 0);
            assertRange(target, 100);
            assertRange(limit, 0);
            setProgress(target, 70);
            setProgress(limit, 100);
            assertLevels(70, 100);
        });
    }

    @Test public void capsuleDragCrossesPhysicalLimitAndRelayBlocksEdits() {
        onUi(() -> {
            UserVolumeCapsules capsules = new UserVolumeCapsules(context, 600, () -> {}, () -> {});
            View target = ((ViewGroup) capsules.getChildAt(0)).getChildAt(0);
            View limit = capsules.getChildAt(1);
            target.layout(0, 0, 100, 600);
            long start = SystemClock.uptimeMillis();
            drag(target, start, MotionEvent.ACTION_DOWN, 420);
            drag(target, start, MotionEvent.ACTION_MOVE, 120);
            drag(target, start, MotionEvent.ACTION_UP, 0);
            assertLevels(100, 40);
            UserVolumeControl.setRelayBlocksMedia(true);
            capsules.refresh();
            assertFalse(target.isEnabled());
            assertFalse(limit.isEnabled());
            assertFalse(target.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null));
            assertLevels(100, 40);
        });
    }

    private static void onUi(Runnable action) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(action);
    }

    private static void drag(View view, long start, int action, float y) {
        MotionEvent event = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, 50f, y, 0);
        try { assertTrue(view.dispatchTouchEvent(event)); }
        finally { event.recycle(); }
    }

    private static SeekBar seekBar(ViewGroup card, int index) {
        for (int i = 0; i < card.getChildCount(); i++) {
            View child = card.getChildAt(i);
            if (child instanceof SeekBar && index-- == 0) return (SeekBar) child;
        }
        throw new AssertionError("SeekBar missing");
    }

    private static void assertRange(View view, int value) {
        AccessibilityNodeInfo node = view.createAccessibilityNodeInfo();
        assertEquals(SeekBar.class.getName(), node.getClassName());
        AccessibilityNodeInfo.RangeInfo range = node.getRangeInfo();
        assertEquals(0f, range.getMin(), 0f);
        assertEquals(100f, range.getMax(), 0f);
        assertEquals((float) value, range.getCurrent(), 0f);
        assertTrue(node.getContentDescription().toString().contains(String.valueOf(value)));
    }

    private static void setProgress(View view, float value) {
        Bundle args = new Bundle();
        args.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, value);
        assertTrue(view.performAccessibilityAction(
                AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(), args));
    }

    private void assertLevels(int target, int maximum) {
        UserVolumeLevels levels = UserVolumeControl.levels(context);
        assertEquals(target, levels.desiredPercent);
        assertEquals(maximum, levels.maximumPercent);
    }
}
