package com.yechen.autoplay;

public enum ProjectionApplication {
    WEBTV_LIVE("webtv_live", "WebTvLive", true),
    YANGSHIPIN("yangshipin", "央视频", false);

    private final String id;
    private final String label;
    private final boolean requiresPairing;

    ProjectionApplication(String id, String label, boolean requiresPairing) {
        this.id = id;
        this.label = label;
        this.requiresPairing = requiresPairing;
    }

    public String id() { return id; }
    public String label() { return label; }
    public boolean requiresPairing() { return requiresPairing; }

    public static ProjectionApplication fromId(String id) {
        for (ProjectionApplication application : values()) {
            if (application.id.equals(id)) return application;
        }
        return WEBTV_LIVE;
    }
}
