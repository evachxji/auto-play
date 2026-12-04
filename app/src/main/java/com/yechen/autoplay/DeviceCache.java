package com.yechen.autoplay;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class DeviceCache {
    static final class Device {
        final String address;
        final String name;

        Device(String address, String name) {
            this.address = address;
            this.name = name;
        }
    }

    private DeviceCache() {}

    static Set<String> encode(List<Device> devices) {
        Set<String> values = new LinkedHashSet<>();
        for (Device device : devices) {
            if (device == null || isEmpty(device.address) || isEmpty(device.name)) continue;
            values.add(device.address + "\n" + device.name);
        }
        return values;
    }

    static List<Device> decode(Collection<String> values) {
        List<Device> devices = new ArrayList<>();
        for (String value : values) {
            int separator = value == null ? -1 : value.indexOf('\n');
            if (separator <= 0 || separator == value.length() - 1) continue;
            devices.add(new Device(value.substring(0, separator), value.substring(separator + 1)));
        }
        return devices;
    }

    private static boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }
}
