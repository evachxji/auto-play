package com.yechen.autoplay;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.json.JSONException;
import org.json.JSONObject;

/** LAN client for WebTvLive. A 202 response is only acceptance; playing is verified separately. */
public final class WebTvLiveClient implements ProjectionStartCoordinator.LiveTvGateway {
    private static final String TAG = "AutoPlay";
    private static final long READY_TIMEOUT_MS = 90_000;
    private static final long PLAYBACK_TIMEOUT_MS = 130_000;
    private final ConfigStore config;
    private final Logger logger;
    private String host;
    private int port;
    private String token;
    private final Executor networkExecutor;
    private final Executor callbackExecutor;
    private final AtomicInteger generation = new AtomicInteger();

    public WebTvLiveClient(Context context) {
        config = new ConfigStore(context);
        logger = new Logger() {
            @Override public void info(String message) { Log.i(TAG, message); }
            @Override public void error(String message) { Log.e(TAG, message); }
        };
        networkExecutor = Executors.newSingleThreadExecutor();
        callbackExecutor = new Handler(Looper.getMainLooper())::post;
    }

    WebTvLiveClient(String host, int port, String token,
            Executor networkExecutor, Executor callbackExecutor) {
        config = null;
        logger = null;
        this.host = host;
        this.port = port;
        this.token = token;
        this.networkExecutor = networkExecutor;
        this.callbackExecutor = callbackExecutor;
    }

    @Override public String label() { return "WebTvLive"; }

    @Override public void play(TvChannel channel, StartCoordinator.ResultCallback callback) {
        if (config != null) {
            host = config.getWebTvLiveHost();
            port = config.getWebTvLivePort();
            token = config.getWebTvLiveToken();
        }
        final int request = generation.incrementAndGet();
        if (token == null || token.trim().isEmpty()) {
            callbackExecutor.execute(() -> callback.onError("请先配置 WebTvLive 六位配对码"));
            return;
        }
        networkExecutor.execute(() -> execute(request, channel, callback));
    }

    public void cancel() { generation.incrementAndGet(); }

    public void close() {
        cancel();
        if (networkExecutor instanceof ExecutorService) ((ExecutorService) networkExecutor).shutdownNow();
    }

    private void execute(int request, TvChannel channel, StartCoordinator.ResultCallback callback) {
        try {
            waitUntilReady(request);
            status(request, callback, "（4/6）WebTvLive 已连接，正在发送「"
                    + channel.label() + "」播放指令");
            String commandId = UUID.randomUUID().toString();
            if (logger != null) logger.info("WebTvLive request channel=" + channel.id() + " command=" + commandId);
            JSONObject body = new JSONObject()
                    .put("commandId", commandId)
                    .put("channelId", channel.id());
            Response accepted = request("POST", "/v1/play", body.toString());
            if (accepted.status == 401) throw new IOException("配对码错误，请重新配置");
            if (accepted.status == 429) throw new IOException(errorMessage(accepted));
            if (accepted.status != 202) throw new IOException("WebTvLive 拒绝播放指令：" + errorMessage(accepted));
            status(request, callback, "（5/6）播放指令已接受，正在等待「"
                    + channel.label() + "」开始播放");
            waitForPlayback(request, commandId, channel, callback);
        } catch (Exception e) {
            fail(request, callback, e.getMessage() == null ? "连接 WebTvLive 失败" : e.getMessage());
        }
    }

    private void waitUntilReady(int request) throws Exception {
        long deadline = System.currentTimeMillis() + READY_TIMEOUT_MS;
        IOException lastError = null;
        while (isCurrent(request)) {
            try {
                Response health = request("GET", "/v1/health", null);
                if (health.status == 200) return;
                if (health.status == 401) throw new IOException("配对码错误，请重新配置");
                if (health.status == 429) throw new IOException(errorMessage(health));
                lastError = new IOException("WebTvLive 控制服务暂不可用");
            } catch (IOException e) {
                if (e.getMessage() != null && e.getMessage().contains("配对码")) throw e;
                lastError = e;
            }
            if (System.currentTimeMillis() >= deadline) {
                throw new IOException("等待 Z7X 上的 WebTvLive 就绪超时", lastError);
            }
            Thread.sleep(500);
        }
    }

    private void waitForPlayback(int request, String commandId, TvChannel channel,
            StartCoordinator.ResultCallback callback) throws Exception {
        long deadline = System.currentTimeMillis() + PLAYBACK_TIMEOUT_MS;
        while (isCurrent(request)) {
            Response response = request("GET", "/v1/status?commandId=" + commandId, null);
            if (response.status == 401) throw new IOException("配对码错误，请重新配置");
            if (response.status == 429) throw new IOException(errorMessage(response));
            if (response.status != 200) throw new IOException("WebTvLive 播放指令已失效，请重试");
            JSONObject status = new JSONObject(response.body);
            String phase = status.getString("phase");
            if ("playing".equals(phase)) {
                if (channel.id().equals(status.optString("requestedChannelId"))
                        && channel.id().equals(status.optString("actualChannelId"))) {
                    if (logger != null) logger.info("WebTvLive playing channel=" + channel.id() + " command=" + commandId);
                    callbackExecutor.execute(() -> {
                        if (isCurrent(request)) callback.onSuccess();
                    });
                    return;
                }
                throw new IOException("WebTvLive 实际播放频道与请求不一致");
            }
            if ("failed".equals(phase)) {
                String actual = status.optString("actualChannelId");
                String detail = status.optString("error");
                if (!actual.isEmpty() && !"null".equals(actual)) detail += "（实际：" + actual + "）";
                throw new IOException(detail);
            }
            if (System.currentTimeMillis() >= deadline) {
                throw new IOException("等待频道真实播放超时，请在 Z7X 上检查 WebTvLive");
            }
            Thread.sleep(1_000);
        }
    }

    private Response request(String method, String target, String body) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL("http", host, port, target).openConnection();
        try {
            connection.setConnectTimeout(2_000);
            connection.setReadTimeout(2_000);
            connection.setRequestMethod(method);
            connection.setRequestProperty("Authorization", "Bearer " + token);
            connection.setRequestProperty("Accept", "application/json");
            connection.setUseCaches(false);
            if (body != null) {
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                connection.setDoOutput(true);
                connection.setFixedLengthStreamingMode(bytes.length);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.getOutputStream().write(bytes);
            }
            int status = connection.getResponseCode();
            InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            return new Response(status, stream == null ? "" : readLimited(stream));
        } finally {
            connection.disconnect();
        }
    }

    private static String readLimited(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int count;
        while ((count = input.read(buffer)) >= 0) {
            output.write(buffer, 0, count);
            if (output.size() > 8192) throw new IOException("WebTvLive 响应过大");
        }
        return output.toString(StandardCharsets.UTF_8.name());
    }

    private static String errorMessage(Response response) {
        try {
            return new JSONObject(response.body).optString("error", "HTTP " + response.status);
        } catch (JSONException e) {
            return "HTTP " + response.status;
        }
    }

    private void status(int request, StartCoordinator.ResultCallback callback, String message) {
        callbackExecutor.execute(() -> {
            if (isCurrent(request)) callback.onStatus(message);
        });
    }

    private boolean isCurrent(int request) { return generation.get() == request; }

    private void fail(int request, StartCoordinator.ResultCallback callback, String message) {
        if (logger != null) logger.error("WebTvLive request failed: " + message);
        callbackExecutor.execute(() -> {
            if (isCurrent(request)) callback.onError(message);
        });
    }

    private interface Logger {
        void info(String message);
        void error(String message);
    }

    private static final class Response {
        final int status; final String body;
        Response(int status, String body) { this.status = status; this.body = body; }
    }
}
