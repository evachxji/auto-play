package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;
import java.util.ArrayList;
import java.util.List;

public class ProjectionStartCoordinatorTest {
    private static class FakeProjector implements ProjectionStartCoordinator.ProjectorGateway {
        StartCoordinator.ResultCallback pending;
        int calls;
        @Override public void powerOn(StartCoordinator.ResultCallback callback) {
            calls++;
            pending = callback;
        }
    }

    private static class FakeAudio implements ProjectionStartCoordinator.AudioGateway {
        StartCoordinator.ResultCallback pending;
        int calls;
        @Override public void disconnectConnected(StartCoordinator.ResultCallback callback) {
            calls++;
            pending = callback;
        }
    }

    private static class FakeLiveTv implements ProjectionStartCoordinator.LiveTvGateway {
        String label = "WebTvLive";
        TvChannel channel;
        StartCoordinator.ResultCallback pending;
        int calls;
        @Override public String label() { return label; }
        @Override public void play(TvChannel channel, StartCoordinator.ResultCallback callback) {
            this.channel = channel;
            pending = callback;
            calls++;
        }
    }

    private static class Events implements ProjectionStartCoordinator.Callback {
        final List<String> values = new ArrayList<>();
        @Override public void onStatus(String message) { values.add("status:" + message); }
        @Override public void onSuccess(String message) { values.add("success:" + message); }
        @Override public void onError(String message) { values.add("error:" + message); }
        @Override public void onFinished() { values.add("finished"); }
    }

    private FakeProjector projector;
    private FakeLiveTv liveTv;
    private FakeAudio audio;
    private Events events;
    private ProjectionStartCoordinator coordinator;

    private ProjectionStartCoordinator create() {
        projector = new FakeProjector();
        liveTv = new FakeLiveTv();
        audio = new FakeAudio();
        events = new Events();
        coordinator = new ProjectionStartCoordinator(projector, audio, liveTv, events);
        return coordinator;
    }

    @Test public void powersOnThenDisconnectsAudioBeforePlayingSelectedChannel() {
        TvChannel channel = new TvChannel("cctv1", "CCTV-1 综合");
        create().start(channel);
        assertEquals(1, projector.calls);
        assertEquals(0, liveTv.calls);
        projector.pending.onSuccess();
        assertEquals(1, audio.calls);
        assertEquals(0, liveTv.calls);
        audio.pending.onSuccess();
        assertSame(channel, liveTv.channel);
        liveTv.pending.onSuccess();
        assertTrue(events.values.contains("status:（1/6）正在打开极米投影并检查开机状态"));
        assertTrue(events.values.contains("status:（2/6）极米投影已就绪，正在断开手机蓝牙音频"));
        assertTrue(events.values.contains("status:（3/6）蓝牙音频已断开，正在连接 Z7X 上的 WebTvLive"));
        assertTrue(events.values.contains("success:（6/6）播放成功，Z7X 正在播放「CCTV-1 综合」"));
        assertEquals("finished", events.values.get(events.values.size() - 1));
    }

    @Test public void reportsYangshipinProgressAndSuccess() {
        create();
        liveTv.label = "央视频";
        coordinator.start(new TvChannel("cctv6", "CCTV-6 电影"));
        projector.pending.onSuccess();
        audio.pending.onSuccess();
        liveTv.pending.onSuccess();
        assertTrue(events.values.contains("status:（3/8）蓝牙音频已断开，正在打开央视频"));
        assertTrue(events.values.contains("success:（8/8）投屏成功，正在播放「CCTV-6 电影」"));
    }

    @Test public void projectorFailureStopsBeforeAudioAndLiveTv() {
        create().start(new TvChannel("cctv13", "CCTV-13 新闻"));
        projector.pending.onError("未找到已绑定的极米投影仪");
        assertEquals(0, audio.calls);
        assertEquals(0, liveTv.calls);
        assertTrue(events.values.contains("error:未找到已绑定的极米投影仪"));
        assertEquals("finished", events.values.get(events.values.size() - 1));
    }

    @Test public void reportsPlaybackFailure() {
        create().start(new TvChannel("cctv5", "CCTV-5 体育"));
        projector.pending.onSuccess();
        audio.pending.onSuccess();
        liveTv.pending.onError("WebTvLive 播放失败");
        assertTrue(events.values.contains("error:WebTvLive 播放失败"));
        assertEquals("finished", events.values.get(events.values.size() - 1));
    }

    @Test public void ignoresSecondStartWhileRunning() {
        create().start(new TvChannel("cctv1", "CCTV-1 综合"));
        StartCoordinator.ResultCallback first = projector.pending;
        coordinator.start(new TvChannel("cctv2", "CCTV-2 财经"));
        assertSame(first, projector.pending);
        assertEquals(1, projector.calls);
        assertEquals(0, liveTv.calls);
    }

    @Test public void audioDisconnectFailureStopsBeforeLiveTv() {
        create().start(new TvChannel("cctv6", "CCTV-6 电影"));
        projector.pending.onSuccess();
        audio.pending.onError("仍有蓝牙音箱占用音频");
        assertEquals(0, liveTv.calls);
        assertTrue(events.values.contains("error:仍有蓝牙音箱占用音频"));
        assertEquals("finished", events.values.get(events.values.size() - 1));
    }

    @Test public void canRunAgainAfterCompletion() {
        create().start(new TvChannel("cctv1", "CCTV-1 综合"));
        projector.pending.onSuccess();
        audio.pending.onSuccess();
        liveTv.pending.onSuccess();
        coordinator.start(new TvChannel("cctv2", "CCTV-2 财经"));
        assertEquals(2, projector.calls);
        projector.pending.onError("失败");
        coordinator.start(new TvChannel("cctv3", "CCTV-3 综艺"));
        assertEquals(3, projector.calls);
    }

    @Test public void cancelRejectsLateLiveTvStatus() {
        create().start(new TvChannel("cctv1", "CCTV-1 综合"));
        projector.pending.onSuccess();
        audio.pending.onSuccess();
        coordinator.cancel();
        int eventCount = events.values.size();
        liveTv.pending.onStatus("过期提示");
        assertEquals(eventCount, events.values.size());
    }

    @Test public void cancelStopsAutomationAndRejectsLateCallbacks() {
        create().start(new TvChannel("cctv1", "CCTV-1 综合"));
        StartCoordinator.ResultCallback cancelled = projector.pending;
        coordinator.cancel();
        assertEquals("finished", events.values.get(events.values.size() - 1));
        coordinator.start(new TvChannel("cctv2", "CCTV-2 财经"));
        cancelled.onSuccess();
        assertEquals(0, audio.calls);
        assertEquals(0, liveTv.calls);
        projector.pending.onSuccess();
        assertEquals(1, audio.calls);
    }
}
