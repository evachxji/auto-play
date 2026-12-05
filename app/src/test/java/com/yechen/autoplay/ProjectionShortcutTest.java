package com.yechen.autoplay;

import static org.junit.Assert.*;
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

    @Test public void missingSuccessfulTargetUsesFullAutomation() {
        assertFalse(ProjectionShortcut.matches(null, CCTV6, "我的Z7X 高亮版"));
        assertFalse(ProjectionShortcut.matches("", CCTV6, "我的Z7X 高亮版"));
    }

    @Test public void shortcutSuccessMustMatchRequestedChannelSummary() {
        assertTrue(ProjectionShortcut.matchesAnySummary(
                java.util.Arrays.asList("CCTV6-电影", "已连接 我的Z7X 高亮版"), CCTV6));
        assertFalse(ProjectionShortcut.matchesAnySummary(
                java.util.Arrays.asList("CCTV5+-实况录像", "已连接 我的Z7X 高亮版"), CCTV6));
    }

    @Test public void distinguishesMissingSummaryFromWrongChannel() {
        assertTrue(ProjectionShortcut.hasAnyChannelSummary(
                java.util.Arrays.asList("CCTV5+-实况录像")));
        assertFalse(ProjectionShortcut.hasAnyChannelSummary(
                java.util.Arrays.asList("CCTV-6 电影", "投放中")));
    }

    @Test public void launcherSearchIsBoundedToFivePages() {
        assertTrue(ProjectionShortcut.canSwipeToFindIcon(0));
        assertTrue(ProjectionShortcut.canSwipeToFindIcon(3));
        assertFalse(ProjectionShortcut.canSwipeToFindIcon(4));
    }

    @Test public void ambiguousChannelsAlwaysUseFullAutomation() {
        TvChannel french = new TvChannel("cgtn_fr", "CGTN 法语频道");
        String target = ProjectionShortcut.encodeTarget("cgtn_fr", "我的Z7X 高亮版");
        assertFalse(ProjectionShortcut.matches(target, french, "我的Z7X 高亮版"));
        assertFalse(ProjectionShortcut.matchesAnySummary(
                java.util.Arrays.asList("CGTN-新闻"), french));
    }

}
