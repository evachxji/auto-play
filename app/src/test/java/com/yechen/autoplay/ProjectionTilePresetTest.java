package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;

public class ProjectionTilePresetTest {
    @Test public void customNameIsTrimmed() {
        ProjectionTilePreset preset = new ProjectionTilePreset("  客厅新闻  ", "cctv13");
        assertEquals("客厅新闻", preset.name());
        assertEquals("cctv13", preset.channelId());
        assertEquals("CCTV-13 新闻", preset.channel().label());
    }

    @Test public void blankNameUsesChannelLabel() {
        assertEquals("CCTV-5 体育", new ProjectionTilePreset("  ", "cctv5").name());
        assertEquals("CCTV-1 综合", new ProjectionTilePreset(null, "cctv1").name());
    }

    @Test public void missingOrUnknownChannelIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ProjectionTilePreset("投屏", null));
        assertThrows(IllegalArgumentException.class, () -> new ProjectionTilePreset("投屏", ""));
        assertThrows(IllegalArgumentException.class, () -> new ProjectionTilePreset("投屏", "removed"));
    }
}
