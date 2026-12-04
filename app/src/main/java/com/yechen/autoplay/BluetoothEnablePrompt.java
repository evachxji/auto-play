package com.yechen.autoplay;

final class BluetoothEnablePrompt {
    private static final String SETTINGS_PACKAGE = "com.android.settings";
    private static final String OWN_TITLE = "自动播放请求开启蓝牙";
    private static final String ALLOW = "允许";

    private BluetoothEnablePrompt() {}

    static boolean shouldConfirm(String packageName, String title, String action) {
        return SETTINGS_PACKAGE.equals(packageName) && OWN_TITLE.equals(title) && ALLOW.equals(action);
    }
}
