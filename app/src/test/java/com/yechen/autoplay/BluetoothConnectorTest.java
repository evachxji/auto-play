package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;

public class BluetoothConnectorTest {
    @Test public void rejectedProfileProxyHasImmediateError() {
        assertEquals("无法连接系统蓝牙音频服务", BluetoothConnector.profileProxyError(false));
        assertNull(BluetoothConnector.profileProxyError(true));
    }
}
