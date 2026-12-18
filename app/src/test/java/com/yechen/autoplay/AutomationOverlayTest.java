package com.yechen.autoplay;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import android.view.WindowManager;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;

public class AutomationOverlayTest {
    @Test public void usesAccessibilityOverlayWithoutTakingFocusOrTouches() {
        assertEquals(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                AutomationOverlay.windowType());
        int flags = AutomationOverlay.windowFlags();
        assertTrue((flags & WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0);
        assertTrue((flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0);
        assertTrue((flags & WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL) != 0);
    }

    @Test public void edgeOverlayAlsoIgnoresFocusAndTouches() {
        int flags = AutomationOverlay.edgeWindowFlags();
        assertTrue((flags & WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) != 0);
        assertTrue((flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0);
        assertTrue((flags & WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS) != 0);
    }

    @Test public void capsuleSharesTheAnimatedColorOutline() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/yechen/autoplay/AutomationOverlay.java")), StandardCharsets.UTF_8);
        assertTrue(source.contains("bubble = new CapsuleLayout(service)"));
        assertTrue(source.contains("bubble.setPhase(phase)"));
        assertFalse(source.contains("background.setStroke"));
    }

    @Test public void successWaitsTwoSecondsThenCollapsesAndFades() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/yechen/autoplay/AutomationOverlay.java")), StandardCharsets.UTF_8);
        assertTrue(source.contains("show(\"任务完成~\")"));
        assertTrue(source.contains("bubble.postDelayed(collapseRunnable, 2_000)"));
        assertTrue(source.contains(".scaleX(0.2f)"));
        assertTrue(source.contains(".scaleY(0.65f)"));
        assertTrue(source.contains(".alpha(0f)"));
        assertTrue(source.contains(".setDuration(380)"));

        String activity = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/yechen/autoplay/MainActivity.java")), StandardCharsets.UTF_8);
        String completion = "QQMusicAccessibilityService.completeStatus()";
        int first = activity.indexOf(completion);
        assertTrue(first >= 0);
        assertTrue(activity.indexOf(completion, first + completion.length()) > first);
    }
}
