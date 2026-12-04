package com.yechen.autoplay;

final class AutoStartRequest {
    static final String ACTION = "com.yechen.autoplay.action.AUTO_START";

    private AutoStartRequest() {}

    static boolean shouldStart(String action, boolean restored) {
        return !restored && ACTION.equals(action);
    }
}
