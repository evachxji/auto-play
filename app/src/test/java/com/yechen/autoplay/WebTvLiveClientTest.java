package com.yechen.autoplay;

import static org.junit.Assert.*;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class WebTvLiveClientTest {
    private ServerSocket server;
    private ExecutorService serverExecutor;
    private Responder responder;
    private int port;

    @Before public void startServer() throws IOException {
        server = new ServerSocket(0, 10, InetAddress.getLoopbackAddress());
        port = server.getLocalPort();
        serverExecutor = Executors.newCachedThreadPool();
        serverExecutor.execute(this::serve);
    }

    @After public void stopServer() throws IOException {
        server.close();
        serverExecutor.shutdownNow();
    }

    @Test public void reportsSuccessOnlyAfterTargetChannelIsPlaying() {
        AtomicInteger statusCalls = new AtomicInteger();
        responder = (target, token, body) -> {
            assertEquals("Bearer token", token);
            if (target.equals("/v1/health")) return new Response(200, "{\"service\":\"webtvlive\"}");
            if (target.equals("/v1/play")) {
                assertTrue(body.contains("\"channelId\":\"cctv13\""));
                return new Response(202, "{\"phase\":\"loading\"}");
            }
            String phase = statusCalls.incrementAndGet() == 1 ? "loading" : "playing";
            return new Response(200, "{\"phase\":\"" + phase
                    + "\",\"requestedChannelId\":\"cctv13\",\"actualChannelId\":\"cctv13\"}");
        };
        TestCallback callback = new TestCallback();

        client("token").play(new TvChannel("cctv13", "CCTV-13 新闻"), callback);

        assertTrue(callback.success);
        assertNull(callback.error);
        assertTrue(statusCalls.get() >= 2);
        assertEquals(java.util.Arrays.asList(
                "（4/6）WebTvLive 已连接，正在发送「CCTV-13 新闻」播放指令",
                "（5/6）播放指令已接受，正在等待「CCTV-13 新闻」开始播放"), callback.statuses);
    }

    @Test public void fallbackIsReportedAsFailureWithActualChannel() {
        responder = (target, token, body) -> {
            if (target.startsWith("/v1/status")) return new Response(200,
                    "{\"phase\":\"failed\",\"requestedChannelId\":\"cctv13\","
                            + "\"actualChannelId\":\"cctv9\",\"error\":\"目标频道播放失败\"}");
            return new Response(target.equals("/v1/play") ? 202 : 200, "{}");
        };
        TestCallback callback = new TestCallback();

        client("token").play(new TvChannel("cctv13", "CCTV-13 新闻"), callback);

        assertFalse(callback.success);
        assertTrue(String.valueOf(callback.error), callback.error.contains("cctv9"));
    }

    @Test public void wrongTokenFailsWithoutSendingPlay() {
        AtomicInteger playCalls = new AtomicInteger();
        responder = (target, token, body) -> {
            if (target.equals("/v1/play")) playCalls.incrementAndGet();
            return new Response(401, "{}");
        };
        TestCallback callback = new TestCallback();

        client("wrong").play(new TvChannel("cctv6", "CCTV-6 电影"), callback);

        assertFalse(callback.success);
        assertTrue(callback.error.contains("配对码"));
        assertEquals(0, playCalls.get());
    }

    @Test public void rateLimitedHealthFailsWithClearError() {
        responder = (target, token, body) -> new Response(429,
                "{\"error\":\"配对码尝试过多，请稍后重试\"}");
        TestCallback callback = new TestCallback();

        client("123456").play(new TvChannel("cctv6", "CCTV-6 电影"), callback);

        assertFalse(callback.success);
        assertTrue(String.valueOf(callback.error), callback.error.contains("稍后重试"));
    }

    private WebTvLiveClient client(String token) {
        return new WebTvLiveClient("127.0.0.1", port, token, Runnable::run, Runnable::run);
    }

    private void serve() {
        try {
            while (!server.isClosed()) {
                Socket socket = server.accept();
                serverExecutor.execute(() -> handle(socket));
            }
        } catch (IOException ignored) {
        }
    }

    private void handle(Socket socket) {
        try (Socket closeable = socket) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(
                    socket.getInputStream(), StandardCharsets.ISO_8859_1));
            String requestLine = reader.readLine();
            String target = requestLine.split(" ")[1];
            String token = null;
            int contentLength = 0;
            String line;
            while (!(line = reader.readLine()).isEmpty()) {
                if (line.startsWith("Authorization: ")) token = line.substring(15);
                if (line.startsWith("Content-Length: ")) contentLength = Integer.parseInt(line.substring(16));
            }
            char[] chars = new char[contentLength];
            int offset = 0;
            while (offset < contentLength) {
                int count = reader.read(chars, offset, contentLength - offset);
                if (count < 0) break;
                offset += count;
            }
            Response response = responder.respond(target, token, new String(chars));
            byte[] body = response.body.getBytes(StandardCharsets.UTF_8);
            socket.getOutputStream().write(("HTTP/1.1 " + response.status + " X\r\nContent-Length: "
                    + body.length + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));
            socket.getOutputStream().write(body);
            socket.getOutputStream().flush();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private interface Responder { Response respond(String target, String token, String body); }
    private static class Response {
        final int status; final String body;
        Response(int status, String body) { this.status = status; this.body = body; }
    }
    private static class TestCallback implements StartCoordinator.ResultCallback {
        boolean success; String error;
        final List<String> statuses = new ArrayList<>();
        public void onStatus(String message) { statuses.add(message); }
        @Override public void onSuccess() { success = true; }
        @Override public void onError(String message) { error = message; }
    }
}
