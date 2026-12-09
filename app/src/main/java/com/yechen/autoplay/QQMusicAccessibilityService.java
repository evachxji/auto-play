package com.yechen.autoplay;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;
import java.util.HashSet;
import java.util.Set;

public final class QQMusicAccessibilityService extends AccessibilityService {
    private static final long TIMEOUT_MS = 30_000;
    private static final String CAST_BUTTON_ID =
            "com.cctv.yangshipin.app.androidp:id/icon_dlna_entry";
    private static final String PLAYER_CONTAINER_ID =
            "com.cctv.yangshipin.app.androidp:id/ll_player_container";
    private static final String CHANNEL_NAME_ID =
            "com.cctv.yangshipin.app.androidp:id/tv_channel_name";
    private static final String CHANNEL_LIST_ID =
            "com.cctv.yangshipin.app.androidp:id/data_channel";
    private static QQMusicAccessibilityService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Handler statusHandler = new Handler(Looper.getMainLooper());
    private final Runnable processRunnable = new Runnable() {
        @Override public void run() { processWindow(); }
    };
    private AutomationState state;
    private ProjectionAutomationState projectionState;
    private long projectionReadyAt;
    private long lastProjectionActionAt;
    private long lastProjectionLogAt;
    private long projectionShortcutFallbackAt;
    private int projectionShortcutSwipes;
    private StartCoordinator.ResultCallback callback;
    private View statusView;
    private String lastStatus;
    private PlaybackSource source;
    private boolean verifying;
    private long startedAt;
    private long lastBackAt;

    public static boolean isReady() { return instance != null; }

    public static boolean showStatus(String message, boolean longDuration) {
        QQMusicAccessibilityService current = instance;
        return current != null && current.showStatusOverlay(message, longDuration);
    }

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

    public static void startProjector(StartCoordinator.ResultCallback callback) {
        if (instance == null) {
            callback.onError("极米开机控制尚未就绪，请稍后重试");
            return;
        }
        instance.startProjectionInternal(ProjectionAutomationState.powerOn(), callback);
    }

    public static void startCast(TvChannel channel, StartCoordinator.ResultCallback callback) {
        if (instance == null) {
            callback.onError("央视频投屏控制尚未就绪，请稍后重试");
            return;
        }
        instance.startProjectionInternal(ProjectionAutomationState.cast(channel), callback);
    }

    public static void startCastShortcut(TvChannel channel,
            StartCoordinator.ResultCallback callback) {
        if (instance == null) {
            callback.onError("央视频投屏控制尚未就绪，请稍后重试");
            return;
        }
        instance.startProjectionInternal(ProjectionAutomationState.shortcutCast(channel), callback);
    }

    private void startProjectionInternal(ProjectionAutomationState projection,
            StartCoordinator.ResultCallback callback) {
        cancelInternal();
        projectionState = projection;
        this.callback = callback;
        lastStatus = null;
        reportStatus(projectionState.progressMessage());
        projectionReadyAt = 0;
        lastProjectionActionAt = 0;
        projectionShortcutFallbackAt = projection.isShortcut()
                ? SystemClock.elapsedRealtime() + 60_000 : 0;
        projectionShortcutSwipes = 0;
        boolean projector = projection.isProjector();
        Log.i("AutoPlay", projector ? "start XGIMI power on"
                : projection.isShortcut() ? "start Yangshipin shortcut cast " + projection.channel().id()
                : "start Yangshipin cast " + projection.channel().id());
        handler.postDelayed(() -> finishError(
                projector ? "等待极米开机超时，请检查蓝牙权限和投影仪状态"
                        : "等待央视频投屏超时，请确认频道可播放且极米与手机在同一 Wi-Fi"),
                projection.timeoutMs());
        scheduleProcess(0);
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
        lastStatus = null;
        reportStatus(state.progressMessage());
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
        } else if (projectionState != null && event.getPackageName() != null
                && projectionState.expectedPackage().contentEquals(event.getPackageName())) {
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

    private boolean showStatusOverlay(String message, boolean longDuration) {
        WindowManager windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (windowManager == null) return false;
        dismissStatusOverlay();
        TextView text = new TextView(this);
        text.setText(message);
        text.setTextSize(16);
        text.setTextColor(0xFFFFFFFF);
        text.setGravity(Gravity.CENTER);
        text.setPadding(dp(20), dp(12), dp(20), dp(12));
        text.setMaxWidth(getResources().getDisplayMetrics().widthPixels - dp(48));
        text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xF2282828);
        background.setCornerRadius(dp(24));
        text.setBackground(background);
        text.setElevation(dp(4));
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.y = dp(80);
        params.windowAnimations = android.R.style.Animation_Toast;
        try {
            windowManager.addView(text, params);
        } catch (RuntimeException e) {
            Log.w("AutoPlay", "status overlay failed", e);
            return false;
        }
        statusView = text;
        statusHandler.postDelayed(() -> {
            if (statusView == text) dismissStatusOverlay();
        }, longDuration ? 3_500 : 2_200);
        return true;
    }

    private void dismissStatusOverlay() {
        statusHandler.removeCallbacksAndMessages(null);
        if (statusView == null) return;
        WindowManager windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        if (windowManager != null) {
            try {
                windowManager.removeViewImmediate(statusView);
            } catch (RuntimeException ignored) {
            }
        }
        statusView = null;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void reportStatus(String message) {
        if (message == null || message.equals(lastStatus) || callback == null) return;
        lastStatus = message;
        callback.onStatus(message);
    }

    private void scheduleProcess(long delayMs) {
        if (state == null && projectionState == null) return;
        handler.removeCallbacks(processRunnable);
        if (delayMs == 0) handler.post(processRunnable);
        else handler.postDelayed(processRunnable, delayMs);
    }

    private void processWindow() {
        if (projectionState != null) {
            processProjectionWindow();
            return;
        }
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
        reportStatus(state.progressMessage());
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
                if (state.isSourcePageVisible("播放", page.has("刷歌") || playerPage)) {
                    reportStatus(state.progressMessage());
                }
                if (state.isSourcePageVisible("播放", page.has("刷歌") || playerPage)
                        && clickExact(root, "播放")) {
                    Log.i("AutoPlay", "clicked 播放 for " + source.id());
                    state.advance();
                }
            }
        }
        scheduleProcess(250);
    }

    private void processProjectionWindow() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getPackageName() == null) {
            scheduleProcess(250);
            return;
        }
        if (projectionState.isShortcut()
                && projectionState.step() == ProjectionAutomationState.SHORTCUT_HOME) {
            performGlobalAction(GLOBAL_ACTION_HOME);
            lastProjectionActionAt = SystemClock.elapsedRealtime();
            projectionState.advance();
            scheduleProcess(500);
            return;
        }
        if (projectionState.isShortcut()
                && projectionState.step() == ProjectionAutomationState.SHORTCUT_CLICK) {
            if (SystemClock.elapsedRealtime() >= projectionShortcutFallbackAt) {
                fallbackShortcutToFull("未找到央视频桌面快捷入口");
            } else if (clickExact(root, "央视频投屏")) {
                Log.i("AutoPlay", "clicked Yangshipin desktop shortcut");
                projectionState.advance();
            } else if (SystemClock.elapsedRealtime() - lastProjectionActionAt > 700) {
                if (ProjectionShortcut.canSwipeToFindIcon(projectionShortcutSwipes)
                        && swipeLauncherLeft(root)) {
                    projectionShortcutSwipes++;
                    lastProjectionActionAt = SystemClock.elapsedRealtime();
                } else {
                    fallbackShortcutToFull("未找到央视频桌面快捷入口");
                }
            }
            scheduleProcess(300);
            return;
        }
        if (!projectionState.expectedPackage().contentEquals(root.getPackageName())) {
            scheduleProcess(250);
            return;
        }
        PageSnapshot page = new PageSnapshot(root);
        if (projectionState.isProjector()) {
            processProjector(root, page);
            return;
        }
        reportStatus(projectionState.progressMessage());
        switch (projectionState.step()) {
            case ProjectionAutomationState.ENTER_TV:
                if (page.has("展开全部频道") || page.has("收起") || page.hasId(CAST_BUTTON_ID)) {
                    projectionState.advance();
                } else {
                    clickExact(root, "电视");
                }
                break;
            case ProjectionAutomationState.SELECT_CCTV:
                if (clickExact(root, "CCTV")) projectionState.advance();
                break;
            case ProjectionAutomationState.OPEN_CHANNELS:
                if (page.has("收起")) {
                    if (hasCatalogChannel(page)) projectionState.advance();
                    else clickExact(root, "CCTV");
                } else clickExact(root, "展开全部频道");
                break;
            case ProjectionAutomationState.SELECT_CHANNEL:
                if (!page.has("收起")) break;
                if (!hasCatalogChannel(page)) {
                    clickExact(root, "CCTV");
                    break;
                }
                if (clickChannel(root, projectionState.channel())) {
                    Log.i("AutoPlay", "selected channel " + projectionState.channel().id());
                    lastProjectionActionAt = SystemClock.elapsedRealtime();
                    projectionState.advance();
                } else {
                    scrollChannels(root);
                }
                break;
            case ProjectionAutomationState.OPEN_CAST:
                long castNow = SystemClock.elapsedRealtime();
                boolean castDiagnostic = castNow - lastProjectionLogAt > 2_000;
                if (castDiagnostic) {
                    lastProjectionLogAt = castNow;
                    Log.i("AutoPlay", "cast page: castButton=" + page.hasId(CAST_BUTTON_ID)
                            + ", player=" + page.hasId(PLAYER_CONTAINER_ID)
                            + ", programGuide=" + page.has("节目单"));
                }
                if (isCastingToDefault(page)) {
                    finishSuccess();
                    return;
                }
                if (page.has("收起")) {
                    if (SystemClock.elapsedRealtime() - lastProjectionActionAt > 1_500
                            && clickExact(root, "收起")) {
                        lastProjectionActionAt = SystemClock.elapsedRealtime();
                    }
                } else if (clickById(root, CAST_BUTTON_ID)) {
                    Log.i("AutoPlay", "opened cast device picker");
                    lastProjectionActionAt = SystemClock.elapsedRealtime();
                    projectionState.advance();
                } else if (page.has("节目单")
                        && SystemClock.elapsedRealtime() - lastProjectionActionAt > 2_000) {
                    boolean showControls = clickByIdGesture(root, PLAYER_CONTAINER_ID);
                    if (castDiagnostic) Log.i("AutoPlay", "show cast controls=" + showControls);
                    if (showControls) lastProjectionActionAt = SystemClock.elapsedRealtime();
                }
                break;
            case ProjectionAutomationState.SELECT_DEVICE:
                if (clickExact(root, ProjectionPlayer.DEFAULT_PROJECTOR_NAME)) {
                    Log.i("AutoPlay", "selected default XGIMI projector");
                    projectionState.advance();
                } else if (page.hasId(CAST_BUTTON_ID)
                        && SystemClock.elapsedRealtime() - lastProjectionActionAt > 3_000
                        && clickById(root, CAST_BUTTON_ID)) {
                    lastProjectionActionAt = SystemClock.elapsedRealtime();
                }
                break;
            case ProjectionAutomationState.CAST_CONFIRM:
                if (isCastingToDefault(page)) {
                    if (!projectionState.isShortcut()) {
                        updateOneTapShortcut(root, page);
                        finishSuccess();
                        return;
                    }
                    if (page.matchesShortcutChannel(projectionState.channel())) {
                        Log.i("AutoPlay", "shortcut cast confirmed " + projectionState.channel().id());
                        finishSuccess();
                        return;
                    }
                    if (page.hasAnyShortcutChannelSummary()) {
                        fallbackShortcutToFull("快捷入口频道与所选频道不一致");
                        break;
                    }
                }
                if (projectionState.isShortcut()
                        && SystemClock.elapsedRealtime() >= projectionShortcutFallbackAt) {
                    fallbackShortcutToFull("快捷入口未确认投屏");
                }
                break;
            default:
                break;
        }
        scheduleProcess(300);
    }

    private void processProjector(AccessibilityNodeInfo root, PageSnapshot page) {
        if (page.has("使用蓝牙操控功能需开启以下权限") && page.has("去开启")) {
            finishError("请先在极米 APP 中完成蓝牙操控授权，然后重试");
            return;
        }
        long now = SystemClock.elapsedRealtime();
        boolean diagnostic = now - lastProjectionLogAt > 2_000;
        if (diagnostic) {
            lastProjectionLogAt = now;
            Log.i("AutoPlay", "XGIMI page: powerLabel=" + page.has("开机")
                    + ", root=" + root.getClassName() + ", labels=" + page.visibleLabels);
        }
        if (projectionState.step() == ProjectionAutomationState.POWER_ON
                && now - lastProjectionActionAt > 2_000
                && ProjectionAutomationState.shouldLeaveProjectorManagement(
                        page.has("设备管理"), page.has("我绑定的设备"), page.has("关机"))) {
            Log.i("AutoPlay", "leaving known XGIMI device management page");
            lastProjectionActionAt = now;
            performGlobalAction(GLOBAL_ACTION_BACK);
            scheduleProcess(500);
            return;
        }
        if (projectionState.step() == ProjectionAutomationState.POWER_ON
                && now - lastProjectionActionAt > 2_000
                && ProjectionAutomationState.shouldOpenProjectorCard(
                        page.has(ProjectionPlayer.DEFAULT_PROJECTOR_NAME),
                        page.has("开机") || page.has("关机"))
                && clickExact(root, ProjectionPlayer.DEFAULT_PROJECTOR_NAME, true, true)) {
            Log.i("AutoPlay", "opened saved XGIMI projector card");
            lastProjectionActionAt = now;
            scheduleProcess(500);
            return;
        }
        if (projectionState.step() == ProjectionAutomationState.POWER_ON
                && projectionState.isAlreadyOn(page.has("设备已连接"), page.has("关机"))) {
            Log.i("AutoPlay", "XGIMI projector is already connected");
            finishSuccess();
            return;
        } else if (projectionState.step() == ProjectionAutomationState.POWER_ON) {
            boolean clicked = clickExact(root, "开机", true, true);
            if (diagnostic) Log.i("AutoPlay", "XGIMI power click=" + clicked);
            if (clicked) {
                Log.i("AutoPlay", "sent XGIMI power command");
                projectionState.advance();
                projectionReadyAt = SystemClock.elapsedRealtime() + 1_800;
            }
        } else if (projectionState.step() == ProjectionAutomationState.POWER_CONFIRM
                && SystemClock.elapsedRealtime() >= projectionReadyAt) {
            finishSuccess();
            return;
        }
        scheduleProcess(250);
    }

    private void updateOneTapShortcut(AccessibilityNodeInfo root, PageSnapshot page) {
        ConfigStore config = new ConfigStore(this);
        if (page.has("添加一键投屏") && clickExact(root, "添加一键投屏")) {
            Log.i("AutoPlay", "updated Yangshipin one-tap cast shortcut");
        }
        config.saveLastCastTarget(projectionState.channel().id(),
                ProjectionPlayer.DEFAULT_PROJECTOR_NAME);
    }

    private void fallbackShortcutToFull(String reason) {
        Log.i("AutoPlay", reason + "，改用完整投屏流程");
        new ConfigStore(this).clearLastCastTarget();
        projectionState = ProjectionAutomationState.cast(projectionState.channel());
        reportStatus("快捷投屏未成功，正在改用完整投屏流程");
        reportStatus(projectionState.progressMessage());
        projectionShortcutFallbackAt = 0;
        projectionReadyAt = 0;
        lastProjectionActionAt = 0;
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(
                    ProjectionPlayer.YANGSHIPIN_PACKAGE);
            if (launch == null) {
                finishError("未安装央视频 APP");
                return;
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);
        } catch (RuntimeException e) {
            finishError("启动央视频失败：" + e.getClass().getSimpleName());
        }
    }

    private boolean isCastingToDefault(PageSnapshot page) {
        return page.has("投屏中") || page.has("投放中");
    }

    private boolean hasCatalogChannel(PageSnapshot page) {
        for (TvChannel channel : TvChannelCatalog.all()) {
            if (page.has(channel.appLabel())) return true;
        }
        return false;
    }

    private boolean clickByIdGesture(AccessibilityNodeInfo node, String id) {
        if (node.isVisibleToUser() && id.equals(node.getViewIdResourceName())) {
            if (tapPlayerNode(node)) return true;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null && clickByIdGesture(child, id)) return true;
        }
        return false;
    }

    private boolean clickById(AccessibilityNodeInfo node, String id) {
        if (node.isVisibleToUser() && id.equals(node.getViewIdResourceName())
                && clickNode(node, true)) return true;
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null && clickById(child, id)) return true;
        }
        return false;
    }

    private boolean clickChannel(AccessibilityNodeInfo node, TvChannel channel) {
        return clickChannel(node, channel, new int[]{0});
    }

    private boolean clickChannel(AccessibilityNodeInfo node, TvChannel channel, int[] seen) {
        if (node.isVisibleToUser() && CHANNEL_NAME_ID.equals(node.getViewIdResourceName())
                && channel.appLabel().contentEquals(node.getText() == null ? "" : node.getText())) {
            if (seen[0]++ == channel.occurrence() && clickNode(node, false)) return true;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null && clickChannel(child, channel, seen)) return true;
        }
        return false;
    }

    private boolean scrollChannels(AccessibilityNodeInfo node) {
        if (node.isVisibleToUser() && CHANNEL_LIST_ID.equals(node.getViewIdResourceName())) {
            return node.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null && scrollChannels(child)) return true;
        }
        return false;
    }

    private boolean tapPlayerNode(AccessibilityNodeInfo node) {
        if (node.isEnabled() && node.isClickable()
                && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
        return tapNode(node);
    }

    private boolean swipeLauncherLeft(AccessibilityNodeInfo node) {
        Rect bounds = new Rect();
        node.getBoundsInScreen(bounds);
        if (bounds.isEmpty()) return false;
        float y = bounds.centerY();
        Path path = new Path();
        path.moveTo(bounds.left + bounds.width() * 0.8f, y);
        path.lineTo(bounds.left + bounds.width() * 0.2f, y);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 300)).build();
        return dispatchGesture(gesture, null, null);
    }

    private boolean clickNode(AccessibilityNodeInfo node, boolean preferNodeClick) {
        AccessibilityNodeInfo clickable = node;
        while (clickable != null && !clickable.isClickable()) clickable = clickable.getParent();
        if (clickable == null || !clickable.isEnabled()) return false;
        Rect bounds = new Rect();
        clickable.getBoundsInScreen(bounds);
        if (bounds.isEmpty()) return false;
        if (preferNodeClick && clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return true;
        }
        return tapNode(clickable);
    }

    private boolean tapNode(AccessibilityNodeInfo node) {
        Rect bounds = new Rect();
        node.getBoundsInScreen(bounds);
        if (bounds.isEmpty()) return false;
        Path path = new Path();
        path.moveTo(bounds.centerX(), bounds.centerY());
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0, 80)).build();
        return dispatchGesture(gesture, null, null);
    }

    private boolean clickExact(AccessibilityNodeInfo node, String target) {
        boolean preferNodeClick = state != null && state.prefersNodeClick(target);
        return clickExact(node, target, true, preferNodeClick)
                || (state == null || !state.requiresTextFor(target))
                        && clickExact(node, target, false, preferNodeClick);
    }

    private boolean clickExact(AccessibilityNodeInfo node, String target, boolean textOnly,
            boolean preferNodeClick) {
        CharSequence text = node.getText();
        CharSequence description = node.getContentDescription();
        boolean matches = textOnly
                ? target.contentEquals(text == null ? "" : text)
                : target.contentEquals(description == null ? "" : description);
        if (node.isVisibleToUser() && matches) {
            if (clickNode(node, preferNodeClick)) return true;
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
        projectionState = null;
        callback = null;
        lastStatus = null;
        verifying = false;
    }

    private void cancelInternal() { clearPending(); }

    @Override public void onInterrupt() { finishError("自动播放控制已中断"); }

    @Override public void onDestroy() {
        dismissStatusOverlay();
        cancelInternal();
        if (instance == this) instance = null;
        super.onDestroy();
    }

    private static final class PageSnapshot {
        private final Set<String> visibleLabels = new HashSet<>();
        private final Set<String> visibleIds = new HashSet<>();

        PageSnapshot(AccessibilityNodeInfo node) { collect(node); }

        private void collect(AccessibilityNodeInfo node) {
            if (node.isVisibleToUser()) {
                CharSequence text = node.getText();
                CharSequence description = node.getContentDescription();
                if (text != null) visibleLabels.add(text.toString());
                if (description != null) visibleLabels.add(description.toString());
                if (node.getViewIdResourceName() != null) visibleIds.add(node.getViewIdResourceName());
            }
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) collect(child);
            }
        }

        boolean has(String label) { return visibleLabels.contains(label); }
        boolean hasId(String id) { return visibleIds.contains(id); }
        boolean matchesShortcutChannel(TvChannel channel) {
            return ProjectionShortcut.matchesAnySummary(visibleLabels, channel);
        }
        boolean hasAnyShortcutChannelSummary() {
            return ProjectionShortcut.hasAnyChannelSummary(visibleLabels);
        }
    }
}
