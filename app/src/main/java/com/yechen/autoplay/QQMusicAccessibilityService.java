package com.yechen.autoplay;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Path;
import android.graphics.Rect;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.HashSet;
import java.util.Set;

public final class QQMusicAccessibilityService extends AccessibilityService {
    private static final long TIMEOUT_MS = 30_000;
    private static QQMusicAccessibilityService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable processRunnable = new Runnable() {
        @Override public void run() { processWindow(); }
    };
    private AutomationState state;
    private StartCoordinator.ResultCallback callback;
    private PlaybackSource source;
    private boolean verifying;
    private long startedAt;
    private long lastBackAt;

    public static boolean isEnabled(Context context) {
        String enabled = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        String component = new ComponentName(context, QQMusicAccessibilityService.class).flattenToString();
        for (String item : enabled.split(":")) {
            if (item.equals(component) || item.endsWith("/.QQMusicAccessibilityService")) return true;
        }
        return false;
    }

    public static void start(PlaybackSource source, StartCoordinator.ResultCallback callback) {
        if (instance == null) {
            Log.w("AutoPlay", "start rejected: accessibility service is not connected");
            callback.onError("QQ 音乐播放控制尚未就绪，请稍后重试");
            return;
        }
        instance.startInternal(source, callback);
    }

    public static void cancelPending() {
        if (instance != null) instance.cancelInternal();
    }

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        Log.i("AutoPlay", "accessibility service connected");
    }

    private void startInternal(PlaybackSource source, StartCoordinator.ResultCallback callback) {
        cancelInternal();
        Log.i("AutoPlay", "start " + source.id());
        this.source = source;
        this.callback = callback;
        this.state = new AutomationState(source);
        verifying = false;
        startedAt = SystemClock.elapsedRealtime();
        lastBackAt = 0;
        handler.postDelayed(() -> finishError("等待 QQ 音乐播放超时，请检查网络或页面提示"), TIMEOUT_MS);
        scheduleProcess(0);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (confirmBluetoothEnablePrompt(event)) return;
        if (state != null && event.getPackageName() != null
                && "com.tencent.qqmusic".contentEquals(event.getPackageName())) {
            scheduleProcess(0);
        }
    }

    private boolean confirmBluetoothEnablePrompt(AccessibilityEvent event) {
        CharSequence packageName = event.getPackageName();
        if (packageName == null || !"com.android.settings".contentEquals(packageName)) return false;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        PageSnapshot page = new PageSnapshot(root);
        String title = page.has("自动播放请求开启蓝牙") ? "自动播放请求开启蓝牙" : null;
        String action = page.has("允许") ? "允许" : null;
        if (!BluetoothEnablePrompt.shouldConfirm(packageName.toString(), title, action)) return false;
        boolean clicked = clickExact(root, "允许", true, true);
        if (clicked) Log.i("AutoPlay", "confirmed Bluetooth enable request");
        return clicked;
    }

    private void scheduleProcess(long delayMs) {
        if (state == null) return;
        handler.removeCallbacks(processRunnable);
        if (delayMs == 0) handler.post(processRunnable);
        else handler.postDelayed(processRunnable, delayMs);
    }

    private void processWindow() {
        if (state == null) return;
        if (verifying) {
            verifyPlayback();
            return;
        }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (!isQQMusic(root)) {
            scheduleProcess(200);
            return;
        }
        PageSnapshot page = new PageSnapshot(root);
        String target = state.nextClickableTarget(page.has("推荐"));
        boolean mainPage = page.has("首页") && page.has("我的");
        boolean playerPage = state.isKnownPlayerPage(page.has("返回"), page.has("上一曲"), page.has("下一曲"));
        boolean detailPage = state.isKnownDetailPage(
                page.has("全部播放"), page.has("返回"), page.has("上一曲"), page.has("下一曲"));
        if (("首页".equals(target) || "推荐".equals(target) || "我的".equals(target))
                && (!mainPage || detailPage)) {
            long now = SystemClock.elapsedRealtime();
            if (state.shouldNavigateBack(mainPage, detailPage) && now - lastBackAt > 1200) {
                lastBackAt = now;
                Log.i("AutoPlay", "global back before " + target);
                performGlobalAction(GLOBAL_ACTION_BACK);
            }
            scheduleProcess(180);
            return;
        }
        if (target == null) {
            scheduleProcess(250);
            return;
        }
        boolean sourceMarkerVisible = page.has(state.sourcePageMarker())
                || (source == PlaybackSource.RADIO && playerPage);
        if (!state.isSourcePageVisible(target, sourceMarkerVisible)) {
            scheduleProcess(150);
            return;
        }
        if (clickExact(root, target)) {
            Log.i("AutoPlay", "clicked " + target + " for " + source.id());
            state.advance();
            verifying = "全部播放".equals(target) || "刷歌".equals(target);
            scheduleProcess(verifying ? 200 : 100);
        } else {
            scheduleProcess(150);
        }
    }

    private boolean isQQMusic(AccessibilityNodeInfo root) {
        return root != null && root.getPackageName() != null
                && "com.tencent.qqmusic".contentEquals(root.getPackageName());
    }

    private void verifyPlayback() {
        if (state == null) return;
        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (audio != null && audio.isMusicActive()) {
            Log.i("AutoPlay", "playback active for " + source.id());
            finishSuccess();
            return;
        }
        if (source == PlaybackSource.RADIO && "播放".equals(state.nextTarget())) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (isQQMusic(root)) {
                PageSnapshot page = new PageSnapshot(root);
                boolean playerPage = state.isKnownPlayerPage(
                        page.has("返回"), page.has("上一曲"), page.has("下一曲"));
                if (state.isSourcePageVisible("播放", page.has("刷歌") || playerPage)
                        && clickExact(root, "播放")) {
                    Log.i("AutoPlay", "clicked 播放 for " + source.id());
                    state.advance();
                }
            }
        }
        scheduleProcess(250);
    }

    private boolean clickExact(AccessibilityNodeInfo node, String target) {
        return clickExact(node, target, true, state.prefersNodeClick(target))
                || (!state.requiresTextFor(target)
                        && clickExact(node, target, false, state.prefersNodeClick(target)));
    }

    private boolean clickExact(AccessibilityNodeInfo node, String target, boolean textOnly,
            boolean preferNodeClick) {
        CharSequence text = node.getText();
        CharSequence description = node.getContentDescription();
        boolean matches = textOnly
                ? target.contentEquals(text == null ? "" : text)
                : target.contentEquals(description == null ? "" : description);
        if (node.isVisibleToUser() && matches) {
            AccessibilityNodeInfo clickable = node;
            while (clickable != null && !clickable.isClickable()) clickable = clickable.getParent();
            if (clickable != null && clickable.isEnabled()) {
                Rect bounds = new Rect();
                clickable.getBoundsInScreen(bounds);
                if (!bounds.isEmpty()) {
                    if (preferNodeClick
                            && clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                        return true;
                    }
                    Path path = new Path();
                    path.moveTo(bounds.centerX(), bounds.centerY());
                    GestureDescription gesture = new GestureDescription.Builder()
                            .addStroke(new GestureDescription.StrokeDescription(path, 0, 80)).build();
                    return dispatchGesture(gesture, null, null);
                }
            }
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null && clickExact(child, target, textOnly, preferNodeClick)) return true;
        }
        return false;
    }

    private void finishSuccess() {
        if (callback == null) return;
        StartCoordinator.ResultCallback result = callback;
        clearPending();
        result.onSuccess();
    }

    private void finishError(String message) {
        if (callback == null) return;
        StartCoordinator.ResultCallback result = callback;
        clearPending();
        result.onError(message);
    }

    private void clearPending() {
        handler.removeCallbacksAndMessages(null);
        state = null;
        callback = null;
        verifying = false;
    }

    private void cancelInternal() { clearPending(); }

    @Override public void onInterrupt() { finishError("QQ 音乐播放控制已中断"); }

    @Override public void onDestroy() {
        cancelInternal();
        if (instance == this) instance = null;
        super.onDestroy();
    }

    private static final class PageSnapshot {
        private final Set<String> visibleLabels = new HashSet<>();

        PageSnapshot(AccessibilityNodeInfo node) { collect(node); }

        private void collect(AccessibilityNodeInfo node) {
            if (node.isVisibleToUser()) {
                CharSequence text = node.getText();
                CharSequence description = node.getContentDescription();
                if (text != null) visibleLabels.add(text.toString());
                if (description != null) visibleLabels.add(description.toString());
            }
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) collect(child);
            }
        }

        boolean has(String label) { return visibleLabels.contains(label); }
    }
}
