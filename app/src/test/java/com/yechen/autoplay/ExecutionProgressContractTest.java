package com.yechen.autoplay;

import static org.junit.Assert.assertTrue;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;

public class ExecutionProgressContractTest {
    @Test public void activityShowsExecutionStatusesWithOneReplaceableToast() throws Exception {
        String source = source("MainActivity.java");
        assertTrue(source.contains("private Toast statusToast;"));
        assertTrue(source.contains("statusToast.cancel()"));
        assertTrue(source.contains("onStatus(String message) { showStatus(message);"));
        assertTrue(source.contains("（1/6）正在连接蓝牙音箱「"));
        assertTrue(source.contains("正在请求附近设备权限"));
        assertTrue(source.contains("正在开启蓝牙，请允许系统请求"));
    }

    @Test public void executionToastIsNotOwnedByBackgroundActivity() throws Exception {
        String source = source("MainActivity.java");
        assertTrue(source.contains("Toast.makeText(getApplicationContext(), message, duration)"));
    }

    @Test public void crossAppStatusesUseNonTouchAccessibilityOverlay() throws Exception {
        String service = source("QQMusicAccessibilityService.java");
        assertTrue(service.contains("WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY"));
        assertTrue(service.contains("WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE"));
        assertTrue(service.contains("WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE"));
        assertTrue(service.contains("removeViewImmediate(statusView)"));
        String activity = source("MainActivity.java");
        assertTrue(activity.contains("QQMusicAccessibilityService.showStatus(message, false)"));
        assertTrue(activity.contains("QQMusicAccessibilityService.showStatus(message, true)"));
    }

    @Test public void accessibilityReportsApprovedMusicAndCastSteps() throws Exception {
        String music = source("AutomationState.java");
        assertTrue(music.contains("（3/6）QQ 音乐已打开，正在进入「我的」"));
        assertTrue(music.contains("（4/6）正在打开《我的收藏》"));
        assertTrue(music.contains("String progressMessage()"));
        assertTrue(music.contains("（5/6）已进入「刷歌」，正在点击「播放」"));
        String projection = source("ProjectionAutomationState.java");
        assertTrue(projection.contains("（4/8）央视频已打开，正在进入「电视」直播页"));
        assertTrue(projection.contains("（5/8）正在展开频道列表并选择「"));
        assertTrue(projection.contains("（6/8）已选择「"));
        assertTrue(projection.contains("（7/8）正在连接投影设备「"));
    }

    private static String source(String name) throws Exception {
        return new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/yechen/autoplay/" + name)), StandardCharsets.UTF_8);
    }
}
