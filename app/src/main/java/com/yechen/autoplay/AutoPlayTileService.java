package com.yechen.autoplay;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.TileService;

public abstract class AutoPlayTileService extends TileService {
    protected abstract PlaybackSource source();

    @Override public void onClick() {
        super.onClick();
        ConfigStore config = new ConfigStore(this);
        config.save(config.getAddress(), source());
        Intent intent = new Intent(this, MainActivity.class)
                .setAction(AutoStartRequest.ACTION)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            PendingIntent pendingIntent = PendingIntent.getActivity(
                    this, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            startActivityAndCollapse(pendingIntent);
        } else {
            startActivityAndCollapse(intent);
        }
    }
}
