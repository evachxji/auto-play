package com.yechen.autoplay;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;

public final class QQMusicPlayer implements StartCoordinator.MusicGateway {
    private static final String PACKAGE = "com.tencent.qqmusic";
    private final Context context;

    public QQMusicPlayer(Context context) {
        this.context = context.getApplicationContext();
    }

    @Override public void play(PlaybackSource source, StartCoordinator.ResultCallback callback) {
        try {
            openSourcePage(source);
            QQMusicAccessibilityService.start(source, callback);
        } catch (ActivityNotFoundException e) {
            callback.onError("未安装 QQ 音乐");
        } catch (RuntimeException e) {
            callback.onError("启动 QQ 音乐失败：" + e.getClass().getSimpleName());
        }
    }

    private void openSourcePage(PlaybackSource source) {
        Intent intent = context.getPackageManager().getLaunchIntentForPackage(PACKAGE);
        if (intent == null) throw new ActivityNotFoundException(PACKAGE);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }
    public void close() { QQMusicAccessibilityService.cancelPending(); }
}
