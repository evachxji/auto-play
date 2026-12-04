package com.yechen.autoplay;

public final class Daily30TileService extends AutoPlayTileService {
    @Override protected PlaybackSource source() {
        return PlaybackSource.DAILY_30;
    }
}
