package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;

public class AccessibilityServiceListTest {
    private static final String AUTO_PLAY = "com.yechen.autoplay/.QQMusicAccessibilityService";
    private static final String GKD = "li.songe.gkd/com.google.android.accessibility.selecttospeak.SelectToSpeakService";

    @Test public void enablingAutoPlayPreservesOtherServices() {
        assertEquals(GKD + ":" + AUTO_PLAY, AccessibilityServiceList.withComponent(GKD, AUTO_PLAY));
    }

    @Test public void enablingAutoPlayDoesNotDuplicateIt() {
        assertEquals(GKD + ":" + AUTO_PLAY,
                AccessibilityServiceList.withComponent(GKD + ":" + AUTO_PLAY, AUTO_PLAY));
    }

    @Test public void enablingAutoPlayHandlesEmptySettings() {
        assertEquals(AUTO_PLAY, AccessibilityServiceList.withComponent(null, AUTO_PLAY));
    }
}
