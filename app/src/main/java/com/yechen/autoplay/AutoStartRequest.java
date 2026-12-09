package com.yechen.autoplay;

final class AutoStartRequest {
    static final String ACTION = "com.yechen.autoplay.action.AUTO_START";
    static final String PROJECTION_ACTION = "com.yechen.autoplay.action.AUTO_START_PROJECTION";
    static final String EXTRA_TILE_SLOT = "com.yechen.autoplay.extra.TILE_SLOT";

    private AutoStartRequest() {}

    static boolean shouldStart(String action, boolean restored) {
        return !restored && ACTION.equals(action);
    }

    static boolean shouldStartProjection(String action, boolean restored) {
        return !restored && PROJECTION_ACTION.equals(action);
    }
}
