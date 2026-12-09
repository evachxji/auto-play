package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;

public class ProjectionAutomationStateTest {
    @Test public void projectorRunsPowerStepsInXgimi() {
        ProjectionAutomationState state = ProjectionAutomationState.powerOn();
        assertEquals("com.xgimi.zhushou", state.expectedPackage());
        assertEquals(ProjectionAutomationState.POWER_ON, state.step());
        state.advance();
        assertEquals(ProjectionAutomationState.POWER_CONFIRM, state.step());
    }

    @Test public void projectorAllowsColdBootTime() {
        assertEquals(30_000, ProjectionAutomationState.powerOn().timeoutMs());
    }

    @Test public void recognizesAlreadyConnectedProjectorWithoutTurningItOff() {
        ProjectionAutomationState state = ProjectionAutomationState.powerOn();
        assertTrue(state.isAlreadyOn(true, true));
        assertFalse(state.isAlreadyOn(true, false));
        assertFalse(state.isAlreadyOn(false, true));
    }

    @Test public void opensOnlyTheExactSavedProjectorCardWhenNoPowerActionIsVisible() {
        assertTrue(ProjectionAutomationState.shouldOpenProjectorCard(true, false));
        assertFalse(ProjectionAutomationState.shouldOpenProjectorCard(false, false));
        assertFalse(ProjectionAutomationState.shouldOpenProjectorCard(true, true));
    }

    @Test public void leavesOnlyTheKnownProjectorManagementPage() {
        assertTrue(ProjectionAutomationState.shouldLeaveProjectorManagement(true, true, false));
        assertFalse(ProjectionAutomationState.shouldLeaveProjectorManagement(false, true, false));
        assertFalse(ProjectionAutomationState.shouldLeaveProjectorManagement(true, false, false));
        assertFalse(ProjectionAutomationState.shouldLeaveProjectorManagement(true, true, true));
    }

    @Test public void yangshipinRunsFullCastStepsInOrder() {
        TvChannel channel = new TvChannel("cctv13", "CCTV-13 新闻");
        ProjectionAutomationState state = ProjectionAutomationState.cast(channel);
        assertEquals(ProjectionAutomationState.ENTER_TV, state.step());
        assertSame(channel, state.channel());
        assertEquals("com.cctv.yangshipin.app.androidp", state.expectedPackage());
        assertEquals(120_000, state.timeoutMs());
        for (int expected = ProjectionAutomationState.SELECT_CCTV;
                expected <= ProjectionAutomationState.CAST_CONFIRM; expected++) {
            state.advance();
            assertEquals(expected, state.step());
        }
    }

    @Test public void reportsApprovedFullAndShortcutCastProgress() {
        ProjectionAutomationState full = ProjectionAutomationState.cast(
                new TvChannel("cctv13", "CCTV-13 新闻"));
        assertEquals("（4/8）央视频已打开，正在进入「电视」直播页", full.progressMessage());
        full.advance();
        assertEquals("（5/8）正在展开频道列表并选择「CCTV-13 新闻」", full.progressMessage());
        full.advance();
        full.advance();
        full.advance();
        assertEquals("（6/8）已选择「CCTV-13 新闻」，正在打开投屏入口", full.progressMessage());
        full.advance();
        assertEquals("（7/8）正在连接投影设备「我的Z7X 高亮版」", full.progressMessage());

        ProjectionAutomationState shortcut = ProjectionAutomationState.shortcutCast(
                new TvChannel("cctv6", "CCTV-6 电影"));
        assertEquals("（4/8）正在使用已保存的央视频一键投屏入口", shortcut.progressMessage());
        shortcut.advance();
        shortcut.advance();
        assertEquals("（7/8）正在连接投影设备「我的Z7X 高亮版」", shortcut.progressMessage());
    }

    @Test public void shortcutCastSkipsDirectlyToConfirmationAfterClickingHomeIcon() {
        ProjectionAutomationState state = ProjectionAutomationState.shortcutCast(
                new TvChannel("cctv6", "CCTV-6 电影"));
        assertEquals(ProjectionAutomationState.SHORTCUT_HOME, state.step());
        state.advance();
        assertEquals(ProjectionAutomationState.SHORTCUT_CLICK, state.step());
        state.advance();
        assertEquals(ProjectionAutomationState.CAST_CONFIRM, state.step());
    }
}
