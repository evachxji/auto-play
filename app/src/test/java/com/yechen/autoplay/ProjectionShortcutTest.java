package com.yechen.autoplay;

import static org.junit.Assert.*;
import java.util.Arrays;
import org.junit.Test;

public class ProjectionShortcutTest {
    private static final TvChannel CCTV6 = new TvChannel("cctv6", "CCTV-6 电影");

    @Test public void sameSuccessfulChannelAndDeviceUsesShortcut() {
        String target = ProjectionShortcut.encodeTarget("cctv6", "我的Z7X 高亮版");
        assertTrue(ProjectionShortcut.matches(target, CCTV6, "我的Z7X 高亮版"));
    }

    @Test public void changedChannelOrDeviceUsesFullAutomation() {
        String target = ProjectionShortcut.encodeTarget("cctv6", "我的Z7X 高亮版");
        assertFalse(ProjectionShortcut.matches(target,
                new TvChannel("cctv13", "CCTV-13 新闻"), "我的Z7X 高亮版"));
        assertFalse(ProjectionShortcut.matches(target, CCTV6, "其他投影"));
    }

    @Test public void shortcutSuccessMustMatchRequestedChannelSummary() {
        assertTrue(ProjectionShortcut.matchesAnySummary(
                Arrays.asList("CCTV6-电影", "已连接 我的Z7X 高亮版"), CCTV6));
        assertFalse(ProjectionShortcut.matchesAnySummary(
                Arrays.asList("CCTV5+-实况录像", "已连接 我的Z7X 高亮版"), CCTV6));
    }

    @Test public void distinguishesMissingSummaryFromWrongChannel() {
        assertTrue(ProjectionShortcut.hasAnyChannelSummary(Arrays.asList("CCTV5+-实况录像")));
        assertFalse(ProjectionShortcut.hasAnyChannelSummary(
                Arrays.asList("CCTV-6 电影", "投放中")));
    }

    @Test public void launcherSearchIsBoundedToFivePages() {
        assertTrue(ProjectionShortcut.canSwipeToFindIcon(0));
        assertTrue(ProjectionShortcut.canSwipeToFindIcon(3));
        assertFalse(ProjectionShortcut.canSwipeToFindIcon(4));
    }
}
