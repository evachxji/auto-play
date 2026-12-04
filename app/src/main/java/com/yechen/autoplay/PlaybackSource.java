package com.yechen.autoplay;

public enum PlaybackSource {
    FAVORITES("favorites", "我的收藏", "播放我的收藏"),
    DAILY_30("daily30", "每日30首", "播放每日30首"),
    RADIO("radio", "随便听听", "随便听听");

    private final String id;
    private final String label;
    private final String query;

    PlaybackSource(String id, String label, String query) {
        this.id = id;
        this.label = label;
        this.query = query;
    }

    public String id() { return id; }
    public String label() { return label; }
    public String query() { return query; }

    public static PlaybackSource fromId(String id) {
        for (PlaybackSource source : values()) {
            if (source.id.equals(id)) return source;
        }
        return DAILY_30;
    }
}
