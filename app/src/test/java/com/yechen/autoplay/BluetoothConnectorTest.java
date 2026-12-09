package com.yechen.autoplay;

import static org.junit.Assert.*;
import android.bluetooth.BluetoothProfile;
import org.junit.Test;

public class BluetoothConnectorTest {
    @Test public void rejectedProfileProxyHasImmediateError() {
        assertEquals("无法连接系统蓝牙音频服务", BluetoothConnector.profileProxyError(false));
        assertNull(BluetoothConnector.profileProxyError(true));
    }

    @Test public void connectingStateWaitsForExistingAttempt() {
        assertTrue(BluetoothConnector.isConnectionInProgress(BluetoothProfile.STATE_CONNECTING));
        assertFalse(BluetoothConnector.isConnectionInProgress(BluetoothProfile.STATE_DISCONNECTED));
        assertFalse(BluetoothConnector.isConnectionInProgress(BluetoothProfile.STATE_CONNECTED));
    }

    @Test public void onlyActiveAudioProfilesNeedAProxy() {
        assertFalse(BluetoothConnector.shouldRequestAudioProfile(BluetoothProfile.STATE_DISCONNECTED));
        assertTrue(BluetoothConnector.shouldRequestAudioProfile(BluetoothProfile.STATE_CONNECTING));
        assertTrue(BluetoothConnector.shouldRequestAudioProfile(BluetoothProfile.STATE_CONNECTED));
        assertTrue(BluetoothConnector.shouldRequestAudioProfile(BluetoothProfile.STATE_DISCONNECTING));
    }
}
