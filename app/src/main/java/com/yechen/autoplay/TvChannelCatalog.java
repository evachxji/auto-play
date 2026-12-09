package com.yechen.autoplay;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class TvChannelCatalog {
    public static final String DEFAULT_ID = "cctv1";

    private static final List<TvChannel> CHANNELS = Collections.unmodifiableList(Arrays.asList(
            new TvChannel("cctv1", "CCTV-1 综合"),
            new TvChannel("cctv2", "CCTV-2 财经"),
            new TvChannel("cctv3", "CCTV-3 综艺"),
            new TvChannel("cctv4", "CCTV-4 中文国际"),
            new TvChannel("cctv5", "CCTV-5 体育"),
            new TvChannel("cctv5plus", "CCTV-5+ 体育赛事"),
            new TvChannel("cctv6", "CCTV-6 电影"),
            new TvChannel("cctv7", "CCTV-7 国防军事"),
            new TvChannel("cctv8", "CCTV-8 电视剧"),
            new TvChannel("cctv9", "CCTV-9 纪录"),
            new TvChannel("cctv10", "CCTV-10 科教"),
            new TvChannel("cctv11", "CCTV-11 戏曲"),
            new TvChannel("cctv12", "CCTV-12 社会与法"),
            new TvChannel("cctv13", "CCTV-13 新闻"),
            new TvChannel("cctv14", "CCTV-14 少儿"),
            new TvChannel("cctv15", "CCTV-15 音乐"),
            new TvChannel("cctv16", "CCTV-16 奥林匹克"),
            new TvChannel("cctv17", "CCTV-17 农业农村")));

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
