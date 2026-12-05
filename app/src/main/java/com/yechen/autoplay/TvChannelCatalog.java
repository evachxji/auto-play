package com.yechen.autoplay;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class TvChannelCatalog {
    public static final String DEFAULT_ID = "cctv1";

    private static final List<TvChannel> CHANNELS = Collections.unmodifiableList(Arrays.asList(
            new TvChannel("cctv1", "CCTV-1 综合", "综合频道"),
            new TvChannel("cctv2", "CCTV-2 财经", "财经频道"),
            new TvChannel("cctv3", "CCTV-3 综艺", "综艺频道"),
            new TvChannel("cctv4", "CCTV-4 中文国际", "中文国际频道"),
            new TvChannel("cctv5", "CCTV-5 体育", "体育频道"),
            new TvChannel("cctv5plus", "CCTV-5+ 体育赛事", "体育赛事频道"),
            new TvChannel("cctv6", "CCTV-6 电影", "电影频道"),
            new TvChannel("cctv7", "CCTV-7 国防军事", "国防军事频道"),
            new TvChannel("cctv8", "CCTV-8 电视剧", "电视剧频道"),
            new TvChannel("cctv9", "CCTV-9 纪录", "纪录频道"),
            new TvChannel("cctv10", "CCTV-10 科教", "科教频道"),
            new TvChannel("cctv11", "CCTV-11 戏曲", "戏曲频道"),
            new TvChannel("cctv12", "CCTV-12 社会与法", "社会与法频道"),
            new TvChannel("cctv13", "CCTV-13 新闻", "新闻频道"),
            new TvChannel("cctv14", "CCTV-14 少儿", "少儿频道"),
            new TvChannel("cctv15", "CCTV-15 音乐", "音乐频道"),
            new TvChannel("cctv16", "CCTV-16 奥林匹克", "奥林匹克频道"),
            new TvChannel("cctv16_4k", "CCTV-16 奥林匹克 4K", "奥林匹克频道", 1),
            new TvChannel("cctv17", "CCTV-17 农业农村", "农业农村频道"),
            new TvChannel("cctv4k", "CCTV-4K 超高清", "超高清频道"),
            new TvChannel("cctv8k", "CCTV-8K 超高清", "超高清频道", 1),
            new TvChannel("cgtn", "CGTN", "CGTN"),
            new TvChannel("cgtn_fr", "CGTN 法语频道", "法语频道"),
            new TvChannel("cgtn_ru", "CGTN 俄语频道", "俄语频道"),
            new TvChannel("cgtn_ar", "CGTN 阿拉伯语频道", "阿拉伯语频道"),
            new TvChannel("cgtn_es", "CGTN 西班牙语频道", "西班牙语频道"),
            new TvChannel("cgtn_doc", "CGTN 外语纪录频道", "外语纪录频道"),
            new TvChannel("cctv_first_theatre", "CCTV 第一剧场（限免）", "第一剧场频道"),
            new TvChannel("cctv_fengyun_theatre", "CCTV 风云剧场（限免）", "风云剧场频道"),
            new TvChannel("cctv_nostalgia_theatre", "CCTV 怀旧剧场（限免）", "怀旧剧场频道")));

    private TvChannelCatalog() {}

    public static List<TvChannel> all() { return CHANNELS; }

    public static TvChannel fromId(String id) {
        if (id != null) {
            for (TvChannel channel : CHANNELS) {
                if (channel.id().equals(id)) return channel;
            }
        }
        return CHANNELS.get(0);
    }
}
