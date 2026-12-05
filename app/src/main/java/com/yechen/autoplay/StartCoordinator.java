package com.yechen.autoplay;

public final class StartCoordinator {
    public interface ResultCallback {
        void onSuccess();
        void onError(String message);
    }

    public interface BluetoothGateway {
        void connect(String address, ResultCallback callback);
    }

    public interface MusicGateway {
        void play(PlaybackSource source, ResultCallback callback);
    }

    public interface Callback {
        void onStatus(String message);
        void onSuccess(String message);
        void onError(String message);
        void onFinished();
    }

    private final BluetoothGateway bluetooth;
    private final MusicGateway music;
    private final Callback callback;
    private boolean running;
    private int generation;

    public StartCoordinator(BluetoothGateway bluetooth, MusicGateway music, Callback callback) {
        this.bluetooth = bluetooth;
        this.music = music;
        this.callback = callback;
    }

    public void start(String address, PlaybackSource source) {
        if (running) return;
        running = true;
        final int request = ++generation;
        callback.onStatus("正在连接蓝牙音箱…");
        bluetooth.connect(address, new ResultCallback() {
            @Override public void onSuccess() {
                if (!isRunning(request)) return;
                callback.onStatus("蓝牙已连接，正在启动 QQ 音乐…");
                music.play(source, new ResultCallback() {
                    @Override public void onSuccess() {
                        finish(request, "已开始播放：" + source.label(), null);
                    }
                    @Override public void onError(String message) { finish(request, null, message); }
                });
            }
            @Override public void onError(String message) { finish(request, null, message); }
        });
    }

    public void cancel() {
        if (!running) return;
        running = false;
        generation++;
        callback.onFinished();
    }

    private boolean isRunning(int request) {
        return running && request == generation;
    }

    private void finish(int request, String success, String error) {
        if (!isRunning(request)) return;
        running = false;
        if (error == null) callback.onSuccess(success); else callback.onError(error);
        callback.onFinished();
    }
}
