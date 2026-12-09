package com.yechen.autoplay;

import static org.junit.Assert.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;

public class ProjectionReturnContractTest {
    @Test public void powerFlowCompletesWithoutReturningThroughRecents() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/yechen/autoplay/QQMusicAccessibilityService.java")),
                StandardCharsets.UTF_8);
        assertFalse(source.contains("returnToMainActivity"));
        assertFalse(source.contains("processPowerReturn"));
        assertFalse(source.contains("GLOBAL_ACTION_RECENTS"));
    }

    @Test public void xgimiActionsPreferNodeClickAndKeepGestureFallback() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/yechen/autoplay/QQMusicAccessibilityService.java")),
                StandardCharsets.UTF_8);
        assertTrue(source.contains(
                "clickExact(root, ProjectionPlayer.DEFAULT_PROJECTOR_NAME, true, true)"));
        assertTrue(source.contains("clickExact(root, " + '\"' + "开机" + '\"' + ", true, true)"));
        assertTrue(source.contains("return tapNode(clickable);"));
    }

    @Test public void successfulProjectionBringsMainActivityBack() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/yechen/autoplay/MainActivity.java")),
                StandardCharsets.UTF_8);
        assertTrue(source.contains("bringMainActivityToFront()"));
        assertTrue(source.contains("Intent.FLAG_ACTIVITY_REORDER_TO_FRONT"));
        assertFalse(source.contains("GLOBAL_ACTION_RECENTS"));
    }
}
