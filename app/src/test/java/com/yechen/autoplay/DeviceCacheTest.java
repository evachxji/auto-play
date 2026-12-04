package com.yechen.autoplay;

import static org.junit.Assert.*;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class DeviceCacheTest {
    @Test public void restoresBluetoothNamesWhileOffline() {
        List<DeviceCache.Device> devices = Arrays.asList(
                new DeviceCache.Device("AC:97:38:EF:6D:0D", "晨的AirPods"),
                new DeviceCache.Device("11:22:33:44:55:66", "Car BT"));

        List<DeviceCache.Device> restored = DeviceCache.decode(DeviceCache.encode(devices));

        assertEquals(2, restored.size());
        assertEquals("晨的AirPods", restored.get(0).name);
        assertEquals("AC:97:38:EF:6D:0D", restored.get(0).address);
        assertEquals("Car BT", restored.get(1).name);
    }

    @Test public void ignoresIncompleteSnapshotEntries() {
        List<DeviceCache.Device> restored = DeviceCache.decode(Arrays.asList(
                "missing-separator", "\nname-only", "AA:BB\n"));

        assertTrue(restored.isEmpty());
    }
}
