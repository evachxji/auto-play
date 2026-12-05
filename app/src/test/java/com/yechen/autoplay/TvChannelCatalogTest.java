package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TvChannelCatalogTest {
    @Test public void allReturns30ChannelsInFixedOrder() {
        List<String> ids = new ArrayList<>();
        for (TvChannel channel : TvChannelCatalog.all()) ids.add(channel.id());

        assertEquals(Arrays.asList(
                "cctv1", "cctv2", "cctv3", "cctv4", "cctv5", "cctv5plus",
                "cctv6", "cctv7", "cctv8", "cctv9", "cctv10", "cctv11",
                "cctv12", "cctv13", "cctv14", "cctv15", "cctv16", "cctv16_4k",
                "cctv17", "cctv4k", "cctv8k", "cgtn", "cgtn_fr", "cgtn_ru",
                "cgtn_ar", "cgtn_es", "cgtn_doc", "cctv_first_theatre",
                "cctv_fengyun_theatre", "cctv_nostalgia_theatre"), ids);
    }

    @Test public void labelsUseReadableNamesAndMarkLimitedChannels() {
        List<String> labels = new ArrayList<>();
        for (TvChannel channel : TvChannelCatalog.all()) labels.add(channel.label());

        assertEquals(Arrays.asList(
                "CCTV-1 综合", "CCTV-2 财经", "CCTV-3 综艺", "CCTV-4 中文国际",
                "CCTV-5 体育", "CCTV-5+ 体育赛事", "CCTV-6 电影", "CCTV-7 国防军事",
                "CCTV-8 电视剧", "CCTV-9 纪录", "CCTV-10 科教", "CCTV-11 戏曲",
                "CCTV-12 社会与法", "CCTV-13 新闻", "CCTV-14 少儿", "CCTV-15 音乐",
                "CCTV-16 奥林匹克", "CCTV-16 奥林匹克 4K", "CCTV-17 农业农村",
                "CCTV-4K 超高清", "CCTV-8K 超高清", "CGTN", "CGTN 法语频道",
                "CGTN 俄语频道", "CGTN 阿拉伯语频道", "CGTN 西班牙语频道", "CGTN 外语纪录频道",
                "CCTV 第一剧场（限免）", "CCTV 风云剧场（限免）", "CCTV 怀旧剧场（限免）"), labels);
        for (int i = 0; i < 27; i++) assertFalse(labels.get(i).contains("限免"));
        for (int i = 27; i < 30; i++) assertTrue(labels.get(i).contains("限免"));
    }

    @Test public void appLabelsExactlyMatchRealAppNodes() {
        List<String> labels = new ArrayList<>();
        for (TvChannel channel : TvChannelCatalog.all()) labels.add(channel.appLabel());

        assertEquals(Arrays.asList(
                "综合频道", "财经频道", "综艺频道", "中文国际频道", "体育频道", "体育赛事频道",
                "电影频道", "国防军事频道", "电视剧频道", "纪录频道", "科教频道", "戏曲频道",
                "社会与法频道", "新闻频道", "少儿频道", "音乐频道", "奥林匹克频道", "奥林匹克频道",
                "农业农村频道", "超高清频道", "超高清频道", "CGTN", "法语频道", "俄语频道",
                "阿拉伯语频道", "西班牙语频道", "外语纪录频道", "第一剧场频道",
                "风云剧场频道", "怀旧剧场频道"), labels);
    }

    @Test public void duplicateAppLabelsUseOccurrenceToSelectCorrectEntry() {
        assertEquals(0, TvChannelCatalog.fromId("cctv16").occurrence());
        assertEquals(1, TvChannelCatalog.fromId("cctv16_4k").occurrence());
        assertEquals(0, TvChannelCatalog.fromId("cctv4k").occurrence());
        assertEquals(1, TvChannelCatalog.fromId("cctv8k").occurrence());
        for (TvChannel channel : TvChannelCatalog.all()) {
            if (!channel.id().equals("cctv16_4k") && !channel.id().equals("cctv8k")) {
                assertEquals(0, channel.occurrence());
            }
        }
    }

    @Test public void catalogContainsSixCgtnChannels() {
        List<TvChannel> channels = new ArrayList<>();
        for (TvChannel channel : TvChannelCatalog.all()) {
            if (channel.id().startsWith("cgtn")) channels.add(channel);
        }
        assertEquals(6, channels.size());
    }

    @Test public void catalogExcludesVipChannels() {
        for (TvChannel channel : TvChannelCatalog.all()) {
            assertFalse(channel.label().contains("VIP"));
            assertFalse(channel.appLabel().contains("VIP"));
        }
    }

    @Test public void allReturnsImmutableList() {
        List<TvChannel> channels = TvChannelCatalog.all();
        assertThrows(UnsupportedOperationException.class, () -> channels.remove(0));
    }

    @Test public void fromIdFallsBackToCctv1ForNullAndUnknownValues() {
        assertEquals("cctv1", TvChannelCatalog.fromId(null).id());
        assertEquals("cctv1", TvChannelCatalog.fromId("unknown").id());
        assertSame(TvChannelCatalog.all().get(0), TvChannelCatalog.fromId(null));
    }

    @Test public void existingConstructorsRemainCompatibleAndDefaultOccurrenceToZero() {
        TvChannel twoArguments = new TvChannel("custom", "自定义频道");
        TvChannel threeArguments = new TvChannel("custom", "自定义频道", "自定义节点");
        assertEquals("custom", twoArguments.id());
        assertEquals("自定义频道", twoArguments.label());
        assertEquals("自定义频道", twoArguments.appLabel());
        assertEquals("自定义节点", threeArguments.appLabel());
        assertEquals(0, twoArguments.occurrence());
        assertEquals(0, threeArguments.occurrence());
    }
}
