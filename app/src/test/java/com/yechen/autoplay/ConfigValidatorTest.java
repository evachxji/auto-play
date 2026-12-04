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
}
