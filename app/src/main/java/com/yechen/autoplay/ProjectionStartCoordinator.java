package com.yechen.autoplay;

public final class ProjectionStartCoordinator {
    public interface ProjectorGateway {
        void powerOn(StartCoordinator.ResultCallback callback);
    }

    public interface AudioGateway {
        void disconnectConnected(StartCoordinator.ResultCallback callback);
    }

    public interface LiveTvGateway {
        String label();
        void play(TvChannel channel, StartCoordinator.ResultCallback callback);
    }

    public interface Callback {
        void onStatus(String message);
        void onSuccess(String message);
        void onError(String message);
        void onFinished();
    }

    private final ProjectorGateway projector;
    private final AudioGateway audio;
    private final LiveTvGateway liveTv;
    private final Callback callback;
    private boolean running;
    private int generation;

    public ProjectionStartCoordinator(ProjectorGateway projector, AudioGateway audio,
            LiveTvGateway liveTv, Callback callback) {
        this.projector = projector;
        this.audio = audio;
        this.liveTv = liveTv;
        this.callback = callback;
    }

    public void start(TvChannel channel) {
        if (running) return;
        running = true;
        final int request = ++generation;
        callback.onStatus("正在打开极米投影并开机…");
        projector.powerOn(new StartCoordinator.ResultCallback() {
            @Override public void onSuccess() {
                if (!isRunning(request)) return;
                callback.onStatus("极米开机检查已完成，正在断开蓝牙音频设备…");
                audio.disconnectConnected(new StartCoordinator.ResultCallback() {
                    @Override public void onSuccess() {
                        if (!isRunning(request)) return;
                        callback.onStatus("蓝牙音频已断开，正在通过 " + liveTv.label() + " 播放…");
                        liveTv.play(channel, new StartCoordinator.ResultCallback() {
                            @Override public void onSuccess() {
                                finish(request, "正在播放：" + channel.label(), null);
                            }
                            @Override public void onError(String message) {
                                finish(request, null, message);
                            }
                        });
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
