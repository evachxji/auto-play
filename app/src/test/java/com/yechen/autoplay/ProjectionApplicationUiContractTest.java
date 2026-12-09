package com.yechen.autoplay;

import static org.junit.Assert.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;

public class ProjectionApplicationUiContractTest {
    @Test public void onlyWebTvLiveOpensPairingDialogAndExplainsBothFlows() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/yechen/autoplay/MainActivity.java")),
                StandardCharsets.UTF_8);
        assertTrue(source.contains("if (application.requiresPairing()) showWebTvLiveSettings();"));
        assertTrue(source.contains("WebTvLive 由手机发送局域网指令，Z7X 自己播放"));
        assertTrue(source.contains("央视频由手机无障碍操作，并通过 DLNA 投屏到 Z7X"));
    }

    @Test public void newPairingDoesNotPrefillAPlaceSpecificAddress() throws Exception {
        String source = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/yechen/autoplay/ConfigStore.java")), StandardCharsets.UTF_8);
        assertTrue(source.contains("preferences.getString(WEBTV_HOST, \"\")"));
    }
}
