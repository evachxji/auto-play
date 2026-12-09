package com.yechen.autoplay;

import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class TvChannelCatalogTest {
    @Test public void containsExactlyTheEighteenWebTvLiveCctvChannels() {
        List<String> ids = new ArrayList<>();
        for (TvChannel channel : TvChannelCatalog.all()) ids.add(channel.id());
        assertEquals(Arrays.asList(
                "cctv1", "cctv2", "cctv3", "cctv4", "cctv5", "cctv5plus",
                "cctv6", "cctv7", "cctv8", "cctv9", "cctv10", "cctv11",
                "cctv12", "cctv13", "cctv14", "cctv15", "cctv16", "cctv17"), ids);
    }

    @Test public void labelsMatchWebTvLiveCctvNames() {
        assertEquals("CCTV-1 综合", TvChannelCatalog.fromId("cctv1").label());
        assertEquals("CCTV-5+ 体育赛事", TvChannelCatalog.fromId("cctv5plus").label());
        assertEquals("CCTV-13 新闻", TvChannelCatalog.fromId("cctv13").label());
        assertEquals("CCTV-17 农业农村", TvChannelCatalog.fromId("cctv17").label());
    }

    @Test public void allReturnsImmutableList() {
        assertThrows(UnsupportedOperationException.class, () -> TvChannelCatalog.all().remove(0));
    }

    @Test public void fromIdFallsBackToCctv1ForNullUnknownAndRemovedChannels() {
        assertEquals("cctv1", TvChannelCatalog.fromId(null).id());
        assertEquals("cctv1", TvChannelCatalog.fromId("unknown").id());
        assertEquals("cctv1", TvChannelCatalog.fromId("cctv16_4k").id());
        assertEquals("cctv1", TvChannelCatalog.fromId("cgtn").id());
    }
}
