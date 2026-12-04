package com.yechen.autoplay;

public final class FavoritesTileService extends AutoPlayTileService {
    @Override protected PlaybackSource source() {
        return PlaybackSource.FAVORITES;
    }
}
