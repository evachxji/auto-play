package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;

public class ConfigValidatorTest {
    @Test public void requiresBluetoothDevice() {
        assertEquals("请选择蓝牙音箱", ConfigValidator.validateAddress(null));
        assertEquals("请选择蓝牙音箱", ConfigValidator.validateAddress("  "));
    }

    @Test public void acceptsSavedAddress() {
        assertNull(ConfigValidator.validateAddress("AA:BB:CC:DD:EE:FF"));
    }

    @Test public void prefersCurrentBluetoothNameOverAddress() {
        assertEquals("晨的AirPods", ConfigValidator.displayDeviceName("晨的AirPods", "AA:BB:CC:DD:EE:FF"));
        assertEquals("AA:BB:CC:DD:EE:FF", ConfigValidator.displayDeviceName(null, "AA:BB:CC:DD:EE:FF"));
        assertEquals("未配置", ConfigValidator.displayDeviceName(null, ""));
    }

    @Test public void requiresSixDigitWebTvLiveToken() {
        assertEquals("配对码必须是 6 位数字", ConfigValidator.validateWebTvLiveToken(null));
        assertEquals("配对码必须是 6 位数字", ConfigValidator.validateWebTvLiveToken("12345"));
        assertEquals("配对码必须是 6 位数字", ConfigValidator.validateWebTvLiveToken("12a456"));
        assertNull(ConfigValidator.validateWebTvLiveToken("123456"));
    }
}
