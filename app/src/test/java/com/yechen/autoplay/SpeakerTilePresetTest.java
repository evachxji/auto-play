package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;

public class SpeakerTilePresetTest {
    @Test public void savesCustomNameDeviceAndSource() {
        SpeakerTilePreset preset = new SpeakerTilePreset(
                "  卧室听歌  ", "AA:BB:CC:DD:EE:FF", "favorites");
        assertEquals("卧室听歌", preset.name());
        assertEquals("AA:BB:CC:DD:EE:FF", preset.address());
        assertEquals(PlaybackSource.FAVORITES, preset.source());
    }

    @Test public void blankNameUsesSourceLabel() {
        SpeakerTilePreset preset = new SpeakerTilePreset("  ", "AA:BB", "daily30");
        assertEquals("每日30首", preset.name());
    }

    @Test public void missingDeviceOrUnknownSourceIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new SpeakerTilePreset("音箱", "", "daily30"));
        assertThrows(IllegalArgumentException.class,
                () -> new SpeakerTilePreset("音箱", null, "daily30"));
        assertThrows(IllegalArgumentException.class,
                () -> new SpeakerTilePreset("音箱", "AA:BB", "removed"));
        assertThrows(IllegalArgumentException.class,
                () -> new SpeakerTilePreset("音箱", "AA:BB", null));
    }
}
