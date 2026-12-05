package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;

public class ProjectionAutomationStateTest {
    @Test public void projectorOnlyRunsPowerStepInXgimi() {
        ProjectionAutomationState state = ProjectionAutomationState.powerOn();
        assertTrue(state.isProjector());
        assertEquals("com.xgimi.zhushou", state.expectedPackage());
        assertEquals(ProjectionAutomationState.POWER_ON, state.step());
        state.advance();
        assertEquals(ProjectionAutomationState.POWER_CONFIRM, state.step());
        state.advance();
        assertEquals(ProjectionAutomationState.POWER_RETURN, state.step());
    }

    @Test public void castRunsInYangshipinInStrictPageOrder() {
        ProjectionAutomationState state = ProjectionAutomationState.cast(
                new TvChannel("cctv13", "CCTV-13 新闻", "新闻频道"));
        assertFalse(state.isProjector());
        assertEquals("com.cctv.yangshipin.app.androidp", state.expectedPackage());
        assertEquals(ProjectionAutomationState.ENTER_TV, state.step());
        state.advance();
        assertEquals(ProjectionAutomationState.SELECT_CCTV, state.step());
        state.advance();
        assertEquals(ProjectionAutomationState.OPEN_CHANNELS, state.step());
        state.advance();
        assertEquals(ProjectionAutomationState.SELECT_CHANNEL, state.step());
        assertEquals("新闻频道", state.channel().appLabel());
        state.advance();
        assertEquals(ProjectionAutomationState.OPEN_CAST, state.step());
        state.advance();
        assertEquals(ProjectionAutomationState.SELECT_DEVICE, state.step());
        state.advance();
        assertEquals(ProjectionAutomationState.CAST_CONFIRM, state.step());
    }

    @Test public void shortcutCastSkipsPageAutomationAndOnlyWaitsForConfirmation() {
        TvChannel channel = new TvChannel("cctv6", "CCTV-6 电影");
        ProjectionAutomationState state = ProjectionAutomationState.shortcutCast(channel);
        assertFalse(state.isProjector());
        assertTrue(state.isShortcut());
        assertSame(channel, state.channel());
        assertEquals(ProjectionAutomationState.SHORTCUT_HOME, state.step());
        state.advance();
        assertEquals(ProjectionAutomationState.SHORTCUT_CLICK, state.step());
        state.advance();
        assertEquals(ProjectionAutomationState.CAST_CONFIRM, state.step());
    }

    @Test public void duplicateChannelKeepsItsOccurrence() {
        ProjectionAutomationState state = ProjectionAutomationState.cast(
                new TvChannel("cctv16_4k", "CCTV-16 4K", "奥林匹克频道", 1));
        while (state.step() != ProjectionAutomationState.SELECT_CHANNEL) state.advance();
        assertEquals("奥林匹克频道", state.channel().appLabel());
        assertEquals(1, state.channel().occurrence());
    }

    @Test public void castAllowsProjectorColdBootTime() {
        assertEquals(30_000, ProjectionAutomationState.powerOn().timeoutMs());
        assertEquals(120_000, ProjectionAutomationState.cast(
                new TvChannel("cctv1", "CCTV-1 综合")).timeoutMs());
    }

    @Test public void recognizesAlreadyConnectedProjectorWithoutTurningItOff() {
        ProjectionAutomationState state = ProjectionAutomationState.powerOn();
        assertTrue(state.isAlreadyOn(true, true));
        assertFalse(state.isAlreadyOn(true, false));
        assertFalse(state.isAlreadyOn(false, true));
        state.skipPowerCommand();
        assertEquals(ProjectionAutomationState.POWER_RETURN, state.step());
    }
}
