package com.yechen.autoplay;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ConfigStore {
    private static final String NAME = "auto_play";
    private static final String ADDRESS = "device_address";
    private static final String SOURCE = "playback_source";
    private static final String DEVICES = "device_snapshot";
    private final SharedPreferences preferences;

    public ConfigStore(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public String getAddress() { return preferences.getString(ADDRESS, ""); }

    public List<DeviceCache.Device> getDevices() {
        return DeviceCache.decode(new ArrayList<>(
                preferences.getStringSet(DEVICES, Collections.emptySet())));
    }

    public void saveDevices(List<DeviceCache.Device> devices) {
        preferences.edit().putStringSet(DEVICES, DeviceCache.encode(devices)).apply();
    }

    public PlaybackSource getSource() {
        return PlaybackSource.fromId(preferences.getString(SOURCE, PlaybackSource.DAILY_30.id()));
    }

    public void save(String address, PlaybackSource source) {
        preferences.edit().putString(ADDRESS, address).putString(SOURCE, source.id()).apply();
    }
}
