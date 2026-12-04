package com.yechen.autoplay;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import com.tencent.qqmusic.third.api.contract.IQQMusicApi;
import com.tencent.qqmusic.third.api.contract.IQQMusicApiCallback;
import java.util.ArrayList;

public final class QQMusicPlayer implements StartCoordinator.MusicGateway {
    private static final String PACKAGE = "com.tencent.qqmusic";
    private static final String SERVICE_ACTION = "com.tencent.qqmusic.third.api.QQMusicApiService";
    private static final int MAX_ATTEMPTS = 3;
    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private IQQMusicApi api;
    private StartCoordinator.ResultCallback callback;
    private PlaybackSource source;
    private boolean bound;
    private boolean done = true;
    private int attempts;

    public QQMusicPlayer(Context context) {
        this.context = context.getApplicationContext();
    }

    private final ServiceConnection connection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder service) {
            if (done) return;
            api = IQQMusicApi.Stub.asInterface(service);
            handler.postDelayed(QQMusicPlayer.this::executeVoicePlay, 1500);
        }
        @Override public void onServiceDisconnected(ComponentName name) {
            finishError("QQ 音乐播放服务已断开");
        }
        @Override public void onBindingDied(ComponentName name) {
            finishError("QQ 音乐播放服务绑定失效");
        }
        @Override public void onNullBinding(ComponentName name) {
            finishError("QQ 音乐未提供播放接口");
        }
    };

    private final IQQMusicApiCallback qqCallback = new IQQMusicApiCallback.Stub() {
        @Override public void onReturn(Bundle result) {
            handler.post(() -> handleResult(result));
        }
    };

    @Override public void play(PlaybackSource source, StartCoordinator.ResultCallback callback) {
        close();
        this.source = source;
        this.callback = callback;
        done = false;
        attempts = 0;
        try {
            openSourcePage(source);
            Intent intent = new Intent(SERVICE_ACTION).setPackage(PACKAGE);
            bound = context.bindService(intent, connection, Context.BIND_AUTO_CREATE);
            if (!bound) { finishError("无法绑定 QQ 音乐播放服务"); return; }
            handler.postDelayed(() -> finishError("QQ 音乐响应超时"), 30_000);
        } catch (ActivityNotFoundException e) {
            finishError("未安装 QQ 音乐");
        } catch (RuntimeException e) {
            finishError("启动 QQ 音乐失败：" + e.getClass().getSimpleName());
        }
    }

    private void openSourcePage(PlaybackSource source) {
        if (context.getPackageManager().getLaunchIntentForPackage(PACKAGE) == null) {
            throw new ActivityNotFoundException(PACKAGE);
        }
        Intent intent;
        if (source == PlaybackSource.RADIO) {
            intent = context.getPackageManager().getLaunchIntentForPackage(PACKAGE);
        } else {
            String uri = source == PlaybackSource.DAILY_30
                    ? "qqmusic://qq.com/ui/dailyRecommend"
                    : "qqmusic://qq.com/ui/myTab?p=%7B%22tab%22%3A%22like%22%7D";
            intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(PACKAGE);
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    private void executeVoicePlay() {
        if (done || api == null) return;
        attempts++;
        Bundle args = new Bundle();
        args.putString("query", source.query());
        args.putStringArrayList("slotList", new ArrayList<>());
        try {
            api.executeAsync("voicePlay", args, qqCallback);
        } catch (RemoteException | RuntimeException e) {
            finishError("QQ 音乐调用失败：" + e.getClass().getSimpleName());
        }
    }

    private void handleResult(Bundle result) {
        if (done) return;
        int code = result == null ? -1 : result.getInt("code", -1);
        if (code == 0) { finishSuccess(); return; }
        if (code == 11 && attempts < MAX_ATTEMPTS) {
            handler.postDelayed(this::executeVoicePlay, 1200);
            return;
        }
        String error = result == null ? null : result.getString("error");
        if (error == null || error.trim().isEmpty()) error = "QQ 音乐返回错误码 " + code;
        finishError(error);
    }

    private void finishSuccess() {
        if (done) return;
        StartCoordinator.ResultCallback result = callback;
        cleanup();
        result.onSuccess();
    }

    private void finishError(String message) {
        if (done) return;
        StartCoordinator.ResultCallback result = callback;
        cleanup();
        result.onError(message);
    }

    private void cleanup() {
        done = true;
        handler.removeCallbacksAndMessages(null);
        api = null;
        if (bound) context.unbindService(connection);
        bound = false;
        callback = null;
    }

    public void close() { cleanup(); }
}
