package com.yechen.autoplay;

import static org.junit.Assert.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;

public class ProjectionGestureContractTest {
    @Test public void playerGestureDoesNotRequireClickableAncestor() throws Exception {
        // 本地 JVM 无法构造真实 AccessibilityNodeInfo，用源码契约约束真机手势边界。
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/yechen/autoplay/QQMusicAccessibilityService.java")),
                StandardCharsets.UTF_8);
        int start = source.indexOf("private boolean clickByIdGesture");
        int end = source.indexOf("private boolean clickById(", start);
        String method = source.substring(start, end);
        assertTrue("可见直播容器必须直接按自身边界派发手势", method.contains("tapPlayerNode(node)"));
        assertFalse("坐标手势不得重新依赖可点击祖先", method.contains("clickNode(node, false)"));
        int tapStart = source.indexOf("private boolean tapPlayerNode");
        int tapEnd = source.indexOf("private boolean clickExact", tapStart);
        String tapMethod = source.substring(tapStart, tapEnd);
        int nodeClick = tapMethod.indexOf("node.performAction(AccessibilityNodeInfo.ACTION_CLICK)");
        int gesture = tapMethod.indexOf("dispatchGesture");
        assertTrue("可点击直播容器优先走自身点击动作", nodeClick >= 0);
        assertTrue("不可点击直播容器保留坐标手势兜底", gesture > nodeClick);
    }
}
