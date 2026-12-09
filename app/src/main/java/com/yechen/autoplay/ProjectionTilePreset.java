package com.yechen.autoplay;

public final class ProjectionTilePreset {
    private final String name;
    private final String channelId;
    private final ProjectionApplication application;

    public ProjectionTilePreset(String requestedName, String channelId) {
        this(requestedName, channelId, ProjectionApplication.WEBTV_LIVE.id());
    }

    public ProjectionTilePreset(String requestedName, String channelId, String applicationId) {
        TvChannel channel = TvChannelCatalog.fromId(channelId);
        if (!channel.id().equals(channelId)) throw new IllegalArgumentException("Unknown TV channel");
        ProjectionApplication matchedApplication = ProjectionApplication.fromId(applicationId);
        if (!matchedApplication.id().equals(applicationId)) {
            throw new IllegalArgumentException("Unknown projection application");
        }
        String trimmed = requestedName == null ? "" : requestedName.trim();
        name = trimmed.isEmpty() ? channel.label() : trimmed;
        this.channelId = channelId;
        application = matchedApplication;
    }

    public String name() { return name; }
    public String channelId() { return channelId; }
    public TvChannel channel() { return TvChannelCatalog.fromId(channelId); }
    public ProjectionApplication application() { return application; }
}
