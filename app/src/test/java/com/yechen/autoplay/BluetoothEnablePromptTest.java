package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;

public class BluetoothEnablePromptTest {
    @Test public void confirmsOnlyThisAppsSystemBluetoothPrompt() {
        assertTrue(BluetoothEnablePrompt.shouldConfirm(
                "com.android.settings", "自动播放请求开启蓝牙", "允许"));
    }

    @Test public void ignoresOtherApplicationsAndOtherDialogs() {
        assertFalse(BluetoothEnablePrompt.shouldConfirm(
                "com.tencent.qqmusic", "自动播放请求开启蓝牙", "允许"));
        assertFalse(BluetoothEnablePrompt.shouldConfirm(
                "com.android.settings", "其他应用请求开启蓝牙", "允许"));
        assertFalse(BluetoothEnablePrompt.shouldConfirm(
                "com.android.settings", "自动播放请求开启蓝牙", null));
        assertFalse(BluetoothEnablePrompt.shouldConfirm(
                null, "自动播放请求开启蓝牙", "允许"));
    }
}
