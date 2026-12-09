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
    private static final String SPEAKER_TILE_NAME = "speaker_tile_name";
    private static final String SPEAKER_TILE_ADDRESS = "speaker_tile_address";
    private static final String SPEAKER_TILE_SOURCE = "speaker_tile_source";
    private static final String DEVICES = "device_snapshot";
    private static final String TV_CHANNEL = "tv_channel";
    private static final String TV_APPLICATION = "tv_application";
    private static final String TV_TILE_NAME = "tv_tile_name";
    private static final String TV_TILE_CHANNEL = "tv_tile_channel";
    private static final String LAST_CAST_TARGET = "last_cast_target";
    private static final String WEBTV_HOST = "webtv_host";
    private static final String WEBTV_PORT = "webtv_port";
    private static final String WEBTV_TOKEN = "webtv_token";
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

    public SpeakerTilePreset getSpeakerTilePreset() {
        try {
            return new SpeakerTilePreset(preferences.getString(SPEAKER_TILE_NAME, ""),
                    preferences.getString(SPEAKER_TILE_ADDRESS, ""),
                    preferences.getString(SPEAKER_TILE_SOURCE, ""));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public void saveSpeakerTilePreset(SpeakerTilePreset preset) {
        preferences.edit().putString(SPEAKER_TILE_NAME, preset.name())
                .putString(SPEAKER_TILE_ADDRESS, preset.address())
                .putString(SPEAKER_TILE_SOURCE, preset.source().id()).apply();
    }

    public TvChannel getTvChannel() {
        return TvChannelCatalog.fromId(preferences.getString(TV_CHANNEL, TvChannelCatalog.DEFAULT_ID));
    }

    public void saveTvChannel(String id) {
        preferences.edit().putString(TV_CHANNEL, id).apply();
    }

    public ProjectionApplication getTvApplication() {
        return ProjectionApplication.fromId(preferences.getString(TV_APPLICATION, ""));
    }

    public void saveTvApplication(ProjectionApplication application) {
        preferences.edit().putString(TV_APPLICATION, application.id()).apply();
    }

    public String getLastCastTarget() {
        return preferences.getString(LAST_CAST_TARGET, "");
    }

    public void saveLastCastTarget(String channelId, String deviceName) {
        preferences.edit().putString(LAST_CAST_TARGET,
                ProjectionShortcut.encodeTarget(channelId, deviceName)).apply();
    }

    public void clearLastCastTarget() {
        preferences.edit().remove(LAST_CAST_TARGET).apply();
    }

    public String getWebTvLiveHost() {
        return preferences.getString(WEBTV_HOST, "");
    }

    public int getWebTvLivePort() { return preferences.getInt(WEBTV_PORT, 43827); }

    public String getWebTvLiveToken() { return preferences.getString(WEBTV_TOKEN, ""); }

    public void saveWebTvLive(String host, int port, String token) {
        preferences.edit().putString(WEBTV_HOST, host.trim()).putInt(WEBTV_PORT, port)
                .putString(WEBTV_TOKEN, token.trim()).apply();
    }

    public ProjectionTilePreset getTvTilePreset() {
        String channelId = preferences.getString(TV_TILE_CHANNEL, "");
        try {
            return new ProjectionTilePreset(preferences.getString(TV_TILE_NAME, ""), channelId);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public void saveTvTilePreset(ProjectionTilePreset preset) {
        preferences.edit().putString(TV_TILE_NAME, preset.name())
                .putString(TV_TILE_CHANNEL, preset.channelId()).apply();
    }
}
