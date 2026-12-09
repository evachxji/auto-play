package com.yechen.autoplay;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;

public final class ProjectionPlayer implements ProjectionStartCoordinator.ProjectorGateway,
        ProjectionStartCoordinator.LiveTvGateway {
    static final String XGIMI_PACKAGE = "com.xgimi.zhushou";
    static final String YANGSHIPIN_PACKAGE = "com.cctv.yangshipin.app.androidp";
    static final String DEFAULT_PROJECTOR_NAME = "我的Z7X 高亮版";
    private final Context context;
    private final ConfigStore config;

    public ProjectionPlayer(Context context) {
        this.context = context.getApplicationContext();
        config = new ConfigStore(context);
    }

    @Override public void powerOn(StartCoordinator.ResultCallback callback) {
        try {
            launch(XGIMI_PACKAGE, true);
            QQMusicAccessibilityService.startProjector(callback);
        } catch (ActivityNotFoundException e) {
            callback.onError("未安装极米 APP");
        } catch (RuntimeException e) {
            callback.onError("启动极米 APP 失败：" + e.getClass().getSimpleName());
        }
    }

    @Override public String label() { return "央视频"; }

    @Override public void play(TvChannel channel, StartCoordinator.ResultCallback callback) {
        boolean shortcut = ProjectionShortcut.matches(config.getLastCastTarget(), channel,
                DEFAULT_PROJECTOR_NAME);
        if (shortcut) {
            startCast(channel, true, callback);
            return;
        }
        try {
            launch(YANGSHIPIN_PACKAGE, false);
            startCast(channel, false, callback);
        } catch (ActivityNotFoundException e) {
            callback.onError("未安装央视频 APP");
        } catch (RuntimeException e) {
            callback.onError("启动央视频失败：" + e.getClass().getSimpleName());
        }
    }

    private void startCast(TvChannel channel, boolean shortcut,
            StartCoordinator.ResultCallback callback) {
        StartCoordinator.ResultCallback tracking = new StartCoordinator.ResultCallback() {
            @Override public void onStatus(String message) { callback.onStatus(message); }
            @Override public void onSuccess() { callback.onSuccess(); }
            @Override public void onError(String message) {
                config.clearLastCastTarget();
                callback.onError(message);
            }
        };
        if (shortcut) QQMusicAccessibilityService.startCastShortcut(channel, tracking);
        else QQMusicAccessibilityService.startCast(channel, tracking);
    }

    private void launch(String packageName, boolean clearTask) {
        Intent intent = context.getPackageManager().getLaunchIntentForPackage(packageName);
        if (intent == null) throw new ActivityNotFoundException(packageName);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (clearTask) intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
    }
}
