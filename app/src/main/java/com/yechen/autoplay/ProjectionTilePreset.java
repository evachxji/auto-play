package com.yechen.autoplay;

public final class ProjectionTilePreset {
    private final String name;
    private final String channelId;

    public ProjectionTilePreset(String requestedName, String channelId) {
        TvChannel channel = TvChannelCatalog.fromId(channelId);
        if (!channel.id().equals(channelId)) throw new IllegalArgumentException("Unknown TV channel");
        String trimmed = requestedName == null ? "" : requestedName.trim();
        name = trimmed.isEmpty() ? channel.label() : trimmed;
        this.channelId = channelId;
    }

    public String name() { return name; }
    public String channelId() { return channelId; }
    public TvChannel channel() { return TvChannelCatalog.fromId(channelId); }
}
