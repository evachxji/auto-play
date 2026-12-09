package com.yechen.autoplay;

import static org.junit.Assert.*;
import org.junit.Test;
import java.util.ArrayList;
import java.util.List;

public class StartCoordinatorTest {
    private static class FakeBluetooth implements StartCoordinator.BluetoothGateway {
        String address;
        StartCoordinator.ResultCallback pending;
        public void connect(String address, StartCoordinator.ResultCallback callback) {
            this.address = address;
            this.pending = callback;
        }
    }

    private static class FakeMusic implements StartCoordinator.MusicGateway {
        PlaybackSource source;
        StartCoordinator.ResultCallback pending;
        int calls;
        public void play(PlaybackSource source, StartCoordinator.ResultCallback callback) {
            this.source = source;
            this.pending = callback;
            calls++;
        }
    }

    private static class Events implements StartCoordinator.Callback {
        final List<String> values = new ArrayList<>();
        public void onStatus(String message) { values.add("status:" + message); }
        public void onSuccess(String message) { values.add("success:" + message); }
        public void onError(String message) { values.add("error:" + message); }
        public void onFinished() { values.add("finished"); }
    }

    private FakeBluetooth bluetooth;
    private FakeMusic music;
    private Events events;
    private StartCoordinator coordinator;

    private StartCoordinator create() {
        bluetooth = new FakeBluetooth();
        music = new FakeMusic();
        events = new Events();
        coordinator = new StartCoordinator(bluetooth, music, events);
        return coordinator;
    }

    @Test public void connectsBeforePlayingSelectedSource() {
        create().start("AA:BB", PlaybackSource.FAVORITES);
        assertEquals("AA:BB", bluetooth.address);
        assertEquals(0, music.calls);
        bluetooth.pending.onSuccess();
        assertEquals(PlaybackSource.FAVORITES, music.source);
        music.pending.onSuccess();
        assertTrue(events.values.contains("status:（2/6）蓝牙音箱连接成功，正在打开 QQ 音乐"));
        assertTrue(events.values.contains("success:（6/6）已开始播放：《我的收藏》"));
        assertEquals("finished", events.values.get(events.values.size() - 1));
    }

    @Test public void bluetoothFailureStopsBeforeMusic() {
        create().start("AA:BB", PlaybackSource.DAILY_30);
        bluetooth.pending.onError("音箱连接超时");
        assertEquals(0, music.calls);
        assertTrue(events.values.contains("error:音箱连接超时"));
    }

    @Test public void reportsMusicFailure() {
        create().start("AA:BB", PlaybackSource.RADIO);
        bluetooth.pending.onSuccess();
        music.pending.onError("QQ 音乐拒绝了请求");
        assertTrue(events.values.contains("error:QQ 音乐拒绝了请求"));
        assertEquals("finished", events.values.get(events.values.size() - 1));
    }

    @Test public void ignoresSecondStartWhileRunning() {
        create().start("AA:BB", PlaybackSource.DAILY_30);
        StartCoordinator.ResultCallback first = bluetooth.pending;
        coordinator.start("CC:DD", PlaybackSource.RADIO);
        assertSame(first, bluetooth.pending);
        assertEquals("AA:BB", bluetooth.address);
        assertEquals(0, music.calls);
    }

    @Test public void canRunAgainAfterCompletion() {
        create().start("AA:BB", PlaybackSource.DAILY_30);
        bluetooth.pending.onSuccess();
        music.pending.onSuccess();
        coordinator.start("CC:DD", PlaybackSource.RADIO);
        assertEquals("CC:DD", bluetooth.address);
        bluetooth.pending.onError("失败");
        coordinator.start("EE:FF", PlaybackSource.FAVORITES);
        assertEquals("EE:FF", bluetooth.address);
    }

    @Test public void cancelRejectsLateMusicStatus() {
        create().start("AA:BB", PlaybackSource.DAILY_30);
        bluetooth.pending.onSuccess();
        coordinator.cancel();
        int eventCount = events.values.size();
        music.pending.onStatus("过期提示");
        assertEquals(eventCount, events.values.size());
    }

    @Test public void cancelStopsAutomationAndRejectsLateCallbacks() {
        create().start("AA:BB", PlaybackSource.DAILY_30);
        StartCoordinator.ResultCallback cancelled = bluetooth.pending;
        coordinator.cancel();
        assertEquals("finished", events.values.get(events.values.size() - 1));
        coordinator.start("CC:DD", PlaybackSource.RADIO);
        cancelled.onSuccess();
        assertEquals(0, music.calls);
        bluetooth.pending.onSuccess();
        assertEquals(1, music.calls);
        assertEquals(PlaybackSource.RADIO, music.source);
    }
}
