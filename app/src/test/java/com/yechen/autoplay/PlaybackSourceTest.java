package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;
import java.util.HashSet;
import java.util.Set;

public class PlaybackSourceTest {
    @Test public void exposesStableIdsLabelsAndQueries() {
        assertEquals("favorites", PlaybackSource.FAVORITES.id());
        assertEquals("daily30", PlaybackSource.DAILY_30.id());
        assertEquals("radio", PlaybackSource.RADIO.id());
        assertEquals("我的收藏", PlaybackSource.FAVORITES.label());
        assertEquals("每日30首", PlaybackSource.DAILY_30.label());
        assertEquals("随便听听", PlaybackSource.RADIO.label());
        assertEquals("播放我的收藏", PlaybackSource.FAVORITES.query());
        assertEquals("播放每日30首", PlaybackSource.DAILY_30.query());
        assertEquals("随便听听", PlaybackSource.RADIO.query());
        Set<String> ids = new HashSet<>();
        for (PlaybackSource source : PlaybackSource.values()) assertTrue(ids.add(source.id()));
        assertEquals(3, ids.size());
    }

    @Test public void parsesSavedIdWithSafeDefault() {
        assertEquals(PlaybackSource.FAVORITES, PlaybackSource.fromId("favorites"));
        assertEquals(PlaybackSource.DAILY_30, PlaybackSource.fromId("unknown"));
        assertEquals(PlaybackSource.DAILY_30, PlaybackSource.fromId(null));
    }
}
