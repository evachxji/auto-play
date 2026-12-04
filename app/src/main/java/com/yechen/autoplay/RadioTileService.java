package com.yechen.autoplay;

public final class RadioTileService extends AutoPlayTileService {
    @Override protected PlaybackSource source() {
        return PlaybackSource.RADIO;
    }
}
