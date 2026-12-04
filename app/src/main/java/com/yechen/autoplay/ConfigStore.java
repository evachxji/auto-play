package com.yechen.autoplay;

import android.content.Context;
import android.content.SharedPreferences;

public class ConfigStore {
    private static final String NAME = "auto_play";
    private static final String ADDRESS = "device_address";
    private static final String SOURCE = "playback_source";
    private final SharedPreferences preferences;

    public ConfigStore(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public String getAddress() { return preferences.getString(ADDRESS, ""); }

    public PlaybackSource getSource() {
        return PlaybackSource.fromId(preferences.getString(SOURCE, PlaybackSource.DAILY_30.id()));
    }

    public void save(String address, PlaybackSource source) {
        preferences.edit().putString(ADDRESS, address).putString(SOURCE, source.id()).apply();
    }
}
