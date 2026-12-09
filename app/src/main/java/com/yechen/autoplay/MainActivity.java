package com.yechen.autoplay;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.StatusBarManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.service.quicksettings.TileService;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

public final class MainActivity extends Activity {
    private static final int REQUEST_PERMISSION = 10;
    private static final int REQUEST_ENABLE = 11;
    private static final int REQUEST_DEVICE_PICKER_PERMISSION = 12;
    private static final int REQUEST_PROJECTION_PERMISSION = 13;
    private static final int REQUEST_PROJECTION_ENABLE = 14;
    private static final long TAB_ANIMATION_MS = 280;
    private static final long PAGE_EXIT_ANIMATION_MS = 170;
    private static final long TILE_RECREATE_DELAY_MS = 1_000;
    private static final String ACCESSIBILITY_COMMAND =
            "adb shell pm grant com.yechen.autoplay android.permission.WRITE_SECURE_SETTINGS";
    private ConfigStore config;
    private BluetoothConnector bluetooth;
    private QQMusicPlayer music;
    private StartCoordinator coordinator;
    private ProjectionPlayer projection;
    private WebTvLiveClient webTvLive;
    private ProjectionStartCoordinator projectionCoordinator;
    private View speakerPage;
    private View tvPage;
    private TextView speakerTab;
    private TextView tvTab;
    private FrameLayout tabBar;
    private View tabIndicator;
    private boolean televisionSelected;
    private boolean tabsInitialized;
    private int tabAnimationGeneration;
    private TextView tvDeviceName;
    private TextView tvAppName;
    private TextView tvChannelName;
    private LinearLayout tvAccessibilityContainer;
    private TextView tvAccessibilityIcon;
    private TextView tvAccessibilityStatus;
    private Button tvAccessibilityAction;
    private Button tvStartButton;
    private Button tvCancelButton;
    private TvChannel projectionChannel;
    private boolean speakerRunning;
    private boolean televisionRunning;
    private boolean projectionPending;
    private boolean tileReplacementPending;
    private int projectionServiceRetries;
    private AlertDialog choiceDialog;
    private TextView deviceName;
    private TextView sourceName;
    private LinearLayout accessibilityContainer;
    private TextView accessibilityIcon;
    private TextView accessibilityStatus;
    private Button accessibilityAction;
    private Button startButton;
    private Button speakerCancelButton;
    private boolean startPending;
    private Toast statusToast;
    private String lastStatusMessage;
    private final BroadcastReceiver bluetoothStateReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    == BluetoothAdapter.STATE_ON) {
                refreshDeviceSnapshot();
                updateSelection();
            }
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        config = new ConfigStore(this);
        bluetooth = new BluetoothConnector(this);
        music = new QQMusicPlayer(this);
        projection = new ProjectionPlayer(this);
        webTvLive = new WebTvLiveClient(this);
        buildUi();
        coordinator = new StartCoordinator(bluetooth, music, new StartCoordinator.Callback() {
            @Override public void onStatus(String message) { showStatus(message); }
            @Override public void onSuccess(String message) {
                android.util.Log.i("AutoPlay", message);
                showResult(message);
            }
            @Override public void onError(String message) {
                android.util.Log.e("AutoPlay", message);
                showResult(message);
            }
            @Override public void onFinished() {
                speakerRunning = false;
                updateActionState(startButton, speakerCancelButton, false, "开始播放");
            }
        });
        ProjectionStartCoordinator.LiveTvGateway projectionGateway =
                new ProjectionStartCoordinator.LiveTvGateway() {
                    @Override public String label() { return config.getTvApplication().label(); }
                    @Override public void play(TvChannel channel, StartCoordinator.ResultCallback callback) {
                        if (config.getTvApplication() == ProjectionApplication.WEBTV_LIVE) {
                            webTvLive.play(channel, callback);
                        } else {
                            projection.play(channel, callback);
                        }
                    }
                };
        projectionCoordinator = new ProjectionStartCoordinator(projection, bluetooth, projectionGateway,
                new ProjectionStartCoordinator.Callback() {
                    @Override public void onStatus(String message) { showStatus(message);
                        tvStartButton.setText(message);
                    }
                    @Override public void onSuccess(String message) {
                        android.util.Log.i("AutoPlay", message);
                        showResult(message);
                        bringMainActivityToFront();
                    }
                    @Override public void onError(String message) {
                        android.util.Log.e("AutoPlay", message);
                        showResult(message);
                    }
                    @Override public void onFinished() {
                        televisionRunning = false;
                        updateActionState(tvStartButton, tvCancelButton, false, "开机并播放");
                    }
                });
        handleAutoStart(getIntent(), savedInstanceState != null);
    }

    private void handleAutoStart(Intent intent, boolean restored) {
        if (AutoStartRequest.shouldStartProjection(intent.getAction(), restored)) {
            selectTab(true);
            int slot = intent.getIntExtra(AutoStartRequest.EXTRA_TILE_SLOT, -1);
            ProjectionTilePreset preset = config.getTvTilePreset(slot);
            if (preset == null) {
                Toast.makeText(this, "磁贴方案已失效，请重新保存", Toast.LENGTH_LONG).show();
                return;
            }
            config.saveTvChannel(preset.channelId());
            config.saveTvApplication(preset.application());
            updateSelection();
            tvStartButton.post(() -> beginProjection(preset.channel()));
            return;
        }
        if (AutoStartRequest.shouldStart(intent.getAction(), restored)) {
            selectTab(false);
            int slot = intent.getIntExtra(AutoStartRequest.EXTRA_TILE_SLOT, -1);
            SpeakerTilePreset preset = config.getSpeakerTilePreset(slot);
            if (preset == null) {
                Toast.makeText(this, "磁贴方案已失效，请重新保存", Toast.LENGTH_LONG).show();
                return;
            }
            config.save(preset.address(), preset.source());
            updateSelection();
            startButton.post(this::beginStart);
        }
    }

    private void showStatus(String message) {
        if (message.equals(lastStatusMessage)) return;
        lastStatusMessage = message;
        android.util.Log.i("AutoPlay", message);
        if (QQMusicAccessibilityService.showStatus(message, false)) {
            if (statusToast != null) statusToast.cancel();
            return;
        }
        showToast(message, Toast.LENGTH_SHORT);
    }

    private void showResult(String message) {
        lastStatusMessage = null;
        if (QQMusicAccessibilityService.showStatus(message, true)) {
            if (statusToast != null) statusToast.cancel();
            return;
        }
        showToast(message, Toast.LENGTH_LONG);
    }

    private void showToast(String message, int duration) {
        if (statusToast != null) statusToast.cancel();
        statusToast = Toast.makeText(getApplicationContext(), message, duration);
        statusToast.show();
    }

    private void bringMainActivityToFront() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleAutoStart(intent, false);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BACKGROUND);
        root.setPadding(dp(24), dp(12), dp(24), dp(20));
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(dp(24), dp(12) + insets.getSystemWindowInsetTop(),
                    dp(24), dp(20) + insets.getSystemWindowInsetBottom());
            return insets;
        });

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView eyebrow = Ui.text(this, "AUTO PLAY", 11, Ui.MUTED);
        eyebrow.setLetterSpacing(0.18f);
        eyebrow.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        titles.addView(eyebrow);
        TextView title = Ui.text(this, "自动播放", 30, Ui.INK);
        title.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        titles.addView(title);
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        ImageButton saveTile = new ImageButton(this);
        saveTile.setImageResource(R.drawable.ic_add_tile);
        saveTile.setContentDescription("保存当前方案为磁贴");
        saveTile.setTooltipText("保存当前方案为磁贴");
        saveTile.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        saveTile.setPadding(dp(12), dp(12), dp(12), dp(12));
        saveTile.setBackground(Ui.rounded(this, Ui.ACCENT, 17));
        saveTile.setStateListAnimator(null);
        saveTile.setOnClickListener(v -> {
            if (televisionSelected) showProjectionTileDialog();
            else showSpeakerTileDialog();
        });
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        saveParams.setMargins(dp(16), 0, 0, 0);
        header.addView(saveTile, saveParams);
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(76)));
        buildTabs(root);

        FrameLayout pageHost = new FrameLayout(this);
        root.addView(pageHost, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout speakerContainer = new LinearLayout(this);
        speakerContainer.setOrientation(LinearLayout.VERTICAL);
        speakerPage = speakerContainer;
        pageHost.addView(speakerContainer, new FrameLayout.LayoutParams(-1, -1));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -1));
        speakerContainer.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        buildTvPage(pageHost);

        TextView subtitle = Ui.text(this, "点选音箱和来源，剩下的交给自动播放。", 15, Ui.MUTED);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.setMargins(0, dp(12), 0, dp(26));
        content.addView(subtitle, subtitleParams);

        LinearLayout card = Ui.card(this);
        LinearLayout deviceRow = new LinearLayout(this);
        deviceRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout deviceInfo = new LinearLayout(this);
        deviceInfo.setOrientation(LinearLayout.VERTICAL);
        deviceInfo.setOnClickListener(v -> showDevicePicker());
        deviceInfo.addView(Ui.text(this, "当前音箱", 13, Ui.MUTED));
        LinearLayout deviceNameRow = new LinearLayout(this);
        deviceNameRow.setGravity(Gravity.CENTER_VERTICAL);
        deviceName = Ui.text(this, "", 24, Ui.INK);
        deviceName.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        deviceName.setMaxLines(2);
        deviceName.setEllipsize(TextUtils.TruncateAt.END);
        deviceNameRow.addView(deviceName, new LinearLayout.LayoutParams(0, -2, 1));
        TextView deviceArrow = Ui.text(this, "▾", 22, Ui.MUTED);
        deviceNameRow.addView(deviceArrow);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(-1, -2);
        nameParams.setMargins(0, dp(7), 0, 0);
        deviceInfo.addView(deviceNameRow, nameParams);
        deviceRow.addView(deviceInfo, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setContentDescription("自动播放");
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(76), dp(76));
        logoParams.setMargins(dp(14), 0, 0, 0);
        deviceRow.addView(logo, logoParams);
        card.addView(deviceRow);

        View divider = new View(this);
        divider.setBackgroundColor(0xFFE7E9E1);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(-1, dp(1));
        dividerParams.setMargins(0, dp(22), 0, 0);
        card.addView(divider, dividerParams);
        addPickerRow(card, "应用程序", "QQ音乐", v ->
                choiceDialog = Ui.showChoicePicker(this, "选择应用程序",
                        java.util.Collections.singletonList("QQ音乐"), 0, index -> {}));
        addDivider(card);
        sourceName = addPickerRow(card, "播放来源", "", v -> showSourcePicker());
        content.addView(card);

        accessibilityContainer = new LinearLayout(this);
        accessibilityContainer.setGravity(Gravity.CENTER_VERTICAL);
        accessibilityContainer.setPadding(dp(16), dp(10), dp(12), dp(10));
        accessibilityIcon = Ui.text(this, "", 24, Ui.INK);
        accessibilityIcon.setGravity(Gravity.CENTER);
        accessibilityIcon.setIncludeFontPadding(false);
        accessibilityContainer.addView(accessibilityIcon, new LinearLayout.LayoutParams(dp(30), dp(44)));
        accessibilityStatus = Ui.text(this, "", 15, Ui.INK);
        accessibilityStatus.setGravity(Gravity.CENTER_VERTICAL);
        accessibilityStatus.setIncludeFontPadding(false);
        accessibilityStatus.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        LinearLayout.LayoutParams accessibilityTextParams = new LinearLayout.LayoutParams(0, dp(44), 1);
        accessibilityTextParams.setMargins(dp(8), 0, dp(8), 0);
        accessibilityContainer.addView(accessibilityStatus, accessibilityTextParams);
        accessibilityAction = new Button(this);
        accessibilityAction.setText("电脑授权");
        Ui.styleSecondary(accessibilityAction);
        accessibilityAction.setOnClickListener(v -> showAccessibilityGuide());
        accessibilityContainer.addView(accessibilityAction, new LinearLayout.LayoutParams(-2, dp(44)));
        accessibilityContainer.setOnClickListener(v -> {
            if (!QQMusicAccessibilityService.isEnabled(this)) showAccessibilityGuide();
        });
        LinearLayout.LayoutParams accessibilityParams = new LinearLayout.LayoutParams(-1, -2);
        accessibilityParams.setMargins(0, dp(18), 0, dp(20));
        content.addView(accessibilityContainer, accessibilityParams);
        content.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 0.55f));

        startButton = new Button(this);
        startButton.setText("开始播放");
        Ui.stylePrimary(startButton);
        startButton.setOnClickListener(v -> beginStart());
        speakerCancelButton = createCancelButton(false);
        speakerContainer.addView(createActionRow(startButton, speakerCancelButton),
                new LinearLayout.LayoutParams(-1, dp(64)));
        setContentView(root);
        selectTab(false);
    }

    private Button createCancelButton(boolean television) {
        Button button = new Button(this);
        button.setText("取消");
        button.setContentDescription("取消自动播放");
        Ui.styleSecondary(button);
        button.setOnClickListener(v -> cancelAutomation(television));
        button.setVisibility(View.GONE);
        return button;
    }

    private LinearLayout createActionRow(Button primary, Button cancel) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.addView(primary, new LinearLayout.LayoutParams(-1, dp(64)));
        LinearLayout.LayoutParams cancelParams = new LinearLayout.LayoutParams(0, dp(64), 0.3f);
        cancelParams.setMargins(dp(12), 0, 0, 0);
        row.addView(cancel, cancelParams);
        return row;
    }

    private void updateActionState(Button primary, Button cancel, boolean running, String idleText) {
        primary.setEnabled(!running);
        primary.setText(running ? "正在为您自动播放" : idleText);
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) primary.getLayoutParams();
        params.width = running ? 0 : -1;
        params.weight = running ? 0.7f : 0;
        primary.setLayoutParams(params);
        cancel.animate().cancel();
        if (running) {
            cancel.setAlpha(0);
            cancel.setVisibility(View.VISIBLE);
            cancel.animate().alpha(1).setDuration(160).start();
        } else {
            cancel.setVisibility(View.GONE);
        }
    }

    private void buildTabs(LinearLayout root) {
        tabBar = new FrameLayout(this);
        tabBar.setBackground(Ui.rounded(this, 0xFFE8EBE2, 18));
        tabIndicator = new View(this);
        tabIndicator.setBackground(Ui.rounded(this, Ui.ACCENT, 14));
        FrameLayout.LayoutParams indicatorParams = new FrameLayout.LayoutParams(0, dp(46));
        indicatorParams.leftMargin = dp(4);
        indicatorParams.topMargin = dp(4);
        tabBar.addView(tabIndicator, indicatorParams);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(dp(4), dp(4), dp(4), dp(4));
        speakerTab = Ui.text(this, "音箱", 15, Ui.INK);
        tvTab = Ui.text(this, "电视/投影", 15, Ui.MUTED);
        speakerTab.setOnClickListener(v -> selectTab(false));
        tvTab.setOnClickListener(v -> selectTab(true));
        tabs.addView(speakerTab, new LinearLayout.LayoutParams(0, dp(46), 1));
        tabs.addView(tvTab, new LinearLayout.LayoutParams(0, dp(46), 1));
        tabBar.addView(tabs, new FrameLayout.LayoutParams(-1, -1));
        tabBar.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft) layoutTabIndicator();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(54));
        params.setMargins(0, 0, 0, dp(4));
        root.addView(tabBar, params);
    }

    private void selectTab(boolean television) {
        if (tabsInitialized && televisionSelected == television) return;
        View incoming = television ? tvPage : speakerPage;
        View outgoing = television ? speakerPage : tvPage;
        int generation = ++tabAnimationGeneration;
        speakerPage.animate().cancel();
        tvPage.animate().cancel();
        tabIndicator.animate().cancel();
        televisionSelected = television;
        styleTab(speakerTab, !television);
        styleTab(tvTab, television);

        if (!tabsInitialized) {
            tabsInitialized = true;
            incoming.setVisibility(View.VISIBLE);
            outgoing.setVisibility(View.GONE);
            tabBar.post(this::layoutTabIndicator);
            return;
        }

        int availableWidth = tabBar.getWidth() - dp(8);
        float tabWidth = availableWidth > 0 ? availableWidth / 2f : 0;
        tabIndicator.animate()
                .translationX(indicatorOffset(television, tabWidth))
                .setDuration(TAB_ANIMATION_MS)
                .setInterpolator(new DecelerateInterpolator(1.35f))
                .start();

        float width = ((View) incoming.getParent()).getWidth();
        incoming.setVisibility(View.VISIBLE);
        incoming.setAlpha(0);
        incoming.setTranslationX(incomingPageOffset(television, width));
        outgoing.setVisibility(View.VISIBLE);
        outgoing.setAlpha(1);
        outgoing.setTranslationX(0);
        outgoing.animate()
                .alpha(0)
                .translationX(outgoingPageOffset(television, width))
                .setDuration(PAGE_EXIT_ANIMATION_MS)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    if (generation != tabAnimationGeneration) return;
                    outgoing.setVisibility(View.GONE);
                    outgoing.setAlpha(1);
                    outgoing.setTranslationX(0);
                })
                .start();
        incoming.animate()
                .alpha(1)
                .translationX(0)
                .setDuration(TAB_ANIMATION_MS)
                .setInterpolator(new DecelerateInterpolator(1.25f))
                .withEndAction(() -> {
                    if (generation != tabAnimationGeneration) return;
                    incoming.setAlpha(1);
                    incoming.setTranslationX(0);
                })
                .start();
    }

    private void layoutTabIndicator() {
        int tabWidth = (tabBar.getWidth() - dp(8)) / 2;
        if (tabWidth <= 0) return;
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) tabIndicator.getLayoutParams();
        if (params.width != tabWidth) {
            params.width = tabWidth;
            tabIndicator.setLayoutParams(params);
        }
        tabIndicator.setTranslationX(indicatorOffset(televisionSelected, tabWidth));
    }

    static float incomingPageOffset(boolean television, float width) {
        return width * (television ? 0.16f : -0.16f);
    }

    static float outgoingPageOffset(boolean television, float width) {
        return width * (television ? -0.10f : 0.10f);
    }

    static float indicatorOffset(boolean television, float tabWidth) {
        return television ? tabWidth : 0;
    }

    private void styleTab(TextView tab, boolean selected) {
        tab.setGravity(Gravity.CENTER);
        tab.setTextColor(selected ? Ui.INK : Ui.MUTED);
        tab.setTypeface(Typeface.create("sans-serif-medium",
                selected ? Typeface.BOLD : Typeface.NORMAL));
    }

    private void buildTvPage(FrameLayout root) {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        tvPage = page;
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -1));
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView subtitle = Ui.text(this,
                "极米开机、断开手机蓝牙音频，再由所选电视应用播放。", 15, Ui.MUTED);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.setMargins(0, dp(12), 0, dp(26));
        content.addView(subtitle, subtitleParams);

        LinearLayout card = Ui.card(this);
        tvDeviceName = addPickerRow(card, "播放设备", "极米投影仪", v ->
                choiceDialog = Ui.showChoicePicker(this, "选择播放设备",
                        java.util.Collections.singletonList("极米投影仪"), 0, index -> {}));
        addDivider(card);
        tvAppName = addPickerRow(card, "应用程序", "", v -> showProjectionApplicationPicker());
        addDivider(card);
        tvChannelName = addPickerRow(card, "直播频道", "", v -> showTvChannelPicker());
        content.addView(card);

        tvAccessibilityContainer = new LinearLayout(this);
        tvAccessibilityContainer.setGravity(Gravity.CENTER_VERTICAL);
        tvAccessibilityContainer.setPadding(dp(16), dp(10), dp(12), dp(10));
        tvAccessibilityIcon = Ui.text(this, "", 24, Ui.INK);
        tvAccessibilityIcon.setGravity(Gravity.CENTER);
        tvAccessibilityIcon.setIncludeFontPadding(false);
        tvAccessibilityContainer.addView(tvAccessibilityIcon, new LinearLayout.LayoutParams(dp(30), dp(44)));
        tvAccessibilityStatus = Ui.text(this, "", 15, Ui.INK);
        tvAccessibilityStatus.setGravity(Gravity.CENTER_VERTICAL);
        tvAccessibilityStatus.setIncludeFontPadding(false);
        tvAccessibilityStatus.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(0, dp(44), 1);
        statusParams.setMargins(dp(8), 0, dp(8), 0);
        tvAccessibilityContainer.addView(tvAccessibilityStatus, statusParams);
        tvAccessibilityAction = new Button(this);
        tvAccessibilityAction.setText("电脑授权");
        Ui.styleSecondary(tvAccessibilityAction);
        tvAccessibilityAction.setOnClickListener(v -> showAccessibilityGuide());
        tvAccessibilityContainer.addView(tvAccessibilityAction,
                new LinearLayout.LayoutParams(-2, dp(44)));
        tvAccessibilityContainer.setOnClickListener(v -> {
            if (!QQMusicAccessibilityService.isEnabled(this)) showAccessibilityGuide();
        });
        LinearLayout.LayoutParams accessibilityParams = new LinearLayout.LayoutParams(-1, -2);
        accessibilityParams.setMargins(0, dp(18), 0, dp(20));
        content.addView(tvAccessibilityContainer, accessibilityParams);
        content.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 0.55f));

        tvStartButton = new Button(this);
        tvStartButton.setText("开机并播放");
        Ui.stylePrimary(tvStartButton);
        tvStartButton.setOnClickListener(v -> beginProjection());
        tvCancelButton = createCancelButton(true);
        page.addView(createActionRow(tvStartButton, tvCancelButton),
                new LinearLayout.LayoutParams(-1, dp(64)));
        tvPage.setVisibility(View.GONE);
    }

    private TextView addPickerRow(LinearLayout card, String label, String value,
            View.OnClickListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setOnClickListener(listener);
        row.addView(Ui.text(this, label, 14, Ui.MUTED),
                new LinearLayout.LayoutParams(0, -2, 1));
        TextView valueView = Ui.text(this, value, 18, Ui.INK);
        valueView.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        valueView.setSingleLine(true);
        valueView.setEllipsize(TextUtils.TruncateAt.END);
        row.addView(valueView, new LinearLayout.LayoutParams(0, -2, 1.45f));
        row.addView(Ui.text(this, "  ▾", 18, Ui.MUTED));
        card.addView(row, new LinearLayout.LayoutParams(-1, dp(58)));
        return valueView;
    }

    private void addDivider(LinearLayout card) {
        View divider = new View(this);
        divider.setBackgroundColor(0xFFE7E9E1);
        card.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
    }

    private void showProjectionApplicationPicker() {
        ProjectionApplication[] applications = ProjectionApplication.values();
        List<String> names = new ArrayList<>();
        int selected = 0;
        for (ProjectionApplication application : applications) {
            names.add(application.label());
            if (application == config.getTvApplication()) selected = names.size() - 1;
        }
        choiceDialog = Ui.showChoicePicker(this, "选择电视应用", names, selected, index -> {
            ProjectionApplication application = applications[index];
            config.saveTvApplication(application);
            updateTvSelection();
            if (application.requiresPairing()) showWebTvLiveSettings();
        });
    }

    private void showWebTvLiveSettings() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        TextView difference = Ui.text(this,
                "两种应用实现方式不同：WebTvLive 由手机发送局域网指令，Z7X 自己播放；"
                        + "央视频由手机无障碍操作，并通过 DLNA 投屏到 Z7X。", 12, Ui.MUTED);
        difference.setLineSpacing(0, 1.2f);
        content.addView(difference, new LinearLayout.LayoutParams(-1, -2));
        TextView guide = Ui.text(this,
                "在 Z7X 打开 WebTvLive → 系统设置 → 局域网控制，查看六位数字配对码。", 14, Ui.MUTED);
        guide.setLineSpacing(0, 1.2f);
        LinearLayout.LayoutParams guideParams = new LinearLayout.LayoutParams(-1, -2);
        guideParams.setMargins(0, dp(12), 0, dp(4));
        content.addView(guide, guideParams);
        EditText hostInput = new EditText(this);
        hostInput.setSingleLine(true);
        hostInput.setText(config.getWebTvLiveHost());
        hostInput.setHint("Z7X 局域网地址");
        content.addView(hostInput, new LinearLayout.LayoutParams(-1, dp(56)));
        EditText tokenInput = new EditText(this);
        tokenInput.setSingleLine(true);
        tokenInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        tokenInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        String savedToken = config.getWebTvLiveToken();
        if (ConfigValidator.validateWebTvLiveToken(savedToken) == null) {
            tokenInput.setText(savedToken);
        }
        tokenInput.setHint("六位配对码");
        content.addView(tokenInput, new LinearLayout.LayoutParams(-1, dp(56)));
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("配置 WebTvLive")
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (d, which) -> {
                    String host = hostInput.getText().toString().trim();
                    String token = tokenInput.getText().toString().trim();
                    if (host.isEmpty()) {
                        Toast.makeText(this, "Z7X 局域网地址不能为空", Toast.LENGTH_LONG).show();
                        return;
                    }
                    String tokenError = ConfigValidator.validateWebTvLiveToken(token);
                    if (tokenError != null) {
                        Toast.makeText(this, tokenError, Toast.LENGTH_LONG).show();
                        return;
                    }
                    config.saveWebTvLive(host, 43827, token);
                    updateTvSelection();
                })
                .create();
        dialog.setView(content, dp(24), dp(16), dp(24), 0);
        choiceDialog = dialog;
        dialog.show();
    }

    private void showTvChannelPicker() {
        List<TvChannel> channels = TvChannelCatalog.all();
        List<String> names = new ArrayList<>();
        int selected = 0;
        for (TvChannel channel : channels) {
            names.add(channel.label());
            if (channel.id().equals(config.getTvChannel().id())) selected = names.size() - 1;
        }
        choiceDialog = Ui.showChoicePicker(this, "选择电视频道", names, selected, index -> {
            config.saveTvChannel(channels.get(index).id());
            updateTvSelection();
        });
    }

    private interface TileNameSaver {
        void save(String name);
    }

    private void showSpeakerTileDialog() {
        String address = config.getAddress();
        if (address.isEmpty()) {
            Toast.makeText(this, "请先选择音箱", Toast.LENGTH_LONG).show();
            return;
        }
        PlaybackSource source = config.getSource();
        showTileDialog(source.label(),
                deviceName.getText() + " · QQ音乐",
                "例如：卧室听收藏", name -> saveSpeakerTile(
                        new SpeakerTilePreset(name, address, source.id())));
    }

    private void showProjectionTileDialog() {
        TvChannel channel = config.getTvChannel();
        ProjectionApplication application = config.getTvApplication();
        showTileDialog(channel.label(), "极米投影仪 · " + application.label(),
                "例如：客厅看新闻",
                name -> saveProjectionTile(new ProjectionTilePreset(
                        name, channel.id(), application.id())));
    }

    private void showTileDialog(String defaultName, String detail, String hint,
            TileNameSaver saver) {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        TextView eyebrow = Ui.text(this, "QUICK SETTINGS", 11, Ui.MUTED);
        eyebrow.setLetterSpacing(0.16f);
        eyebrow.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        content.addView(eyebrow);
        TextView heading = Ui.text(this, "保存到控制中心", 24, Ui.INK);
        heading.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(-1, -2);
        headingParams.setMargins(0, dp(5), 0, dp(18));
        content.addView(heading, headingParams);

        LinearLayout preview = new LinearLayout(this);
        preview.setOrientation(LinearLayout.VERTICAL);
        preview.setPadding(dp(17), dp(15), dp(17), dp(15));
        preview.setBackground(Ui.rounded(this, Ui.BACKGROUND, 18));
        TextView previewName = Ui.text(this, defaultName, 18, Ui.INK);
        previewName.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        preview.addView(previewName);
        TextView previewDetail = Ui.text(this, detail, 13, Ui.MUTED);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2);
        detailParams.setMargins(0, dp(5), 0, 0);
        preview.addView(previewDetail, detailParams);
        content.addView(preview, new LinearLayout.LayoutParams(-1, -2));

        TextView nameLabel = Ui.text(this, "磁贴名称", 13, Ui.MUTED);
        LinearLayout.LayoutParams nameLabelParams = new LinearLayout.LayoutParams(-1, -2);
        nameLabelParams.setMargins(dp(2), dp(20), 0, dp(8));
        content.addView(nameLabel, nameLabelParams);
        EditText input = new EditText(this);
        input.setText(defaultName);
        input.setSelectAllOnFocus(true);
        input.setSingleLine(true);
        input.setTextSize(17);
        input.setTextColor(Ui.INK);
        input.setHintTextColor(Ui.MUTED);
        input.setHint(hint);
        input.setPadding(dp(16), 0, dp(16), 0);
        input.setBackground(Ui.rounded(this, Ui.BACKGROUND, 15));
        content.addView(input, new LinearLayout.LayoutParams(-1, dp(56)));

        TextView guide = Ui.text(this, Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? "保存后，系统会询问是否添加到控制中心。"
                : "保存后，请在控制中心的“编辑磁贴”中手动添加。", 13, Ui.MUTED);
        guide.setLineSpacing(0, 1.2f);
        LinearLayout.LayoutParams guideParams = new LinearLayout.LayoutParams(-1, -2);
        guideParams.setMargins(dp(2), dp(14), dp(2), dp(4));
        content.addView(guide, guideParams);

        AlertDialog dialog = new AlertDialog.Builder(this).create();
        dialog.setView(content, dp(22), dp(10), dp(22), 0);
        dialog.setButton(AlertDialog.BUTTON_POSITIVE,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ? "保存并添加" : "保存并查看步骤",
                (d, which) -> saver.save(input.getText().toString()));
        dialog.setButton(AlertDialog.BUTTON_NEGATIVE, "取消", (d, which) -> d.dismiss());
        choiceDialog = dialog;
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(Ui.rounded(this, 0xFFFFFFFF, 26));
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xFF4B691E);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Ui.MUTED);
    }

    private void saveSpeakerTile(SpeakerTilePreset preset) {
        if (tileReplacementPending) {
            Toast.makeText(this, "正在替换最早创建的磁贴，请稍候", Toast.LENGTH_SHORT).show();
            return;
        }
        int slot = config.firstFreeSpeakerTileSlot();
        if (slot < 0) {
            int oldestSlot = config.oldestSpeakerTileSlot();
            SpeakerTilePreset oldest = config.getSpeakerTilePreset(oldestSlot);
            if (oldest != null) confirmTileReplacement(oldest.name(), preset.name(),
                    () -> replaceSpeakerTile(oldestSlot, preset));
            return;
        }
        saveSpeakerTile(slot, preset);
    }

    private void saveSpeakerTile(int slot, SpeakerTilePreset preset) {
        SpeakerTileService.setEnabled(this, slot, true);
        config.saveSpeakerTilePreset(slot, preset);
        SpeakerTileService.refresh(this, slot);
        finishTileSave(SpeakerTileService.serviceClass(slot), preset.name(), R.drawable.ic_control);
    }

    private void replaceSpeakerTile(int slot, SpeakerTilePreset preset) {
        tileReplacementPending = true;
        SpeakerTileService.setEnabled(this, slot, false);
        config.clearSpeakerTilePreset(slot);
        startButton.postDelayed(() -> {
            tileReplacementPending = false;
            saveSpeakerTile(slot, preset);
        }, TILE_RECREATE_DELAY_MS);
    }

    private void saveProjectionTile(ProjectionTilePreset preset) {
        if (tileReplacementPending) {
            Toast.makeText(this, "正在替换最早创建的磁贴，请稍候", Toast.LENGTH_SHORT).show();
            return;
        }
        int slot = config.firstFreeProjectionTileSlot();
        if (slot < 0) {
            int oldestSlot = config.oldestProjectionTileSlot();
            ProjectionTilePreset oldest = config.getTvTilePreset(oldestSlot);
            if (oldest != null) confirmTileReplacement(oldest.name(), preset.name(),
                    () -> replaceProjectionTile(oldestSlot, preset));
            return;
        }
        saveProjectionTile(slot, preset);
    }

    private void saveProjectionTile(int slot, ProjectionTilePreset preset) {
        ProjectionTileService.setEnabled(this, slot, true);
        config.saveTvTilePreset(slot, preset);
        ProjectionTileService.refresh(this, slot);
        finishTileSave(ProjectionTileService.serviceClass(slot), preset.name(),
                R.drawable.ic_projection_tile);
    }

    private void replaceProjectionTile(int slot, ProjectionTilePreset preset) {
        tileReplacementPending = true;
        ProjectionTileService.setEnabled(this, slot, false);
        config.clearTvTilePreset(slot);
        tvStartButton.postDelayed(() -> {
            tileReplacementPending = false;
            saveProjectionTile(slot, preset);
        }, TILE_RECREATE_DELAY_MS);
    }

    private void confirmTileReplacement(String oldestName, String newName, Runnable confirmed) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("磁贴数量已达上限")
                .setMessage("删除最早创建的磁贴「" + oldestName + "」，然后创建「" + newName + "」？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除并创建", (d, which) -> confirmed.run())
                .create();
        choiceDialog = dialog;
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(Ui.rounded(this, 0xFFFFFFFF, 26));
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xFF4B691E);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Ui.MUTED);
    }

    private void finishTileSave(Class<? extends TileService> service, String presetName, int icon) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestTileAdd(service, presetName, icon);
        } else {
            showTileGuide(presetName);
        }
    }

    private void requestTileAdd(Class<? extends TileService> service, String presetName, int icon) {
        StatusBarManager statusBar = (StatusBarManager) getSystemService(StatusBarManager.class);
        if (statusBar == null) {
            showTileGuide(presetName);
            return;
        }
        try {
            statusBar.requestAddTileService(new ComponentName(this, service), presetName,
                    Icon.createWithResource(this, icon), getMainExecutor(), result -> {
                        if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) {
                            Toast.makeText(this, "磁贴已添加到控制中心", Toast.LENGTH_LONG).show();
                        } else if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
                            Toast.makeText(this, "磁贴已在控制中心", Toast.LENGTH_LONG).show();
                        } else {
                            showTileGuide(presetName);
                        }
                    });
        } catch (RuntimeException e) {
            showTileGuide(presetName);
        }
    }

    private void showTileGuide(String presetName) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("手动添加磁贴")
                .setMessage("1. 下拉控制中心，进入“编辑磁贴”。\n"
                        + "2. 找到“自定义音箱”“自定义电视”或“" + presetName + "”。\n"
                        + "3. 按住磁贴，拖入已启用区域。")
                .setPositiveButton("知道了", null)
                .create();
        choiceDialog = dialog;
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(Ui.rounded(this, 0xFFFFFFFF, 26));
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xFF4B691E);
    }

    private void beginProjection() {
        beginProjection(config.getTvChannel());
    }

    private void beginProjection(TvChannel channel) {
        ProjectionApplication application = config.getTvApplication();
        android.util.Log.i("AutoPlay", "begin projection flow app=" + application.id()
                + " channel=" + channel.id());
        if (application.requiresPairing()) {
            String tokenError = ConfigValidator.validateWebTvLiveToken(config.getWebTvLiveToken());
            if (tokenError != null) {
                showWebTvLiveSettings();
                Toast.makeText(this, tokenError, Toast.LENGTH_LONG).show();
                return;
            }
        }
        if (televisionRunning || projectionPending) {
            Toast.makeText(this, "电视/投影流程正在运行，请稍候", Toast.LENGTH_SHORT).show();
            return;
        }
        if (speakerRunning || startPending) {
            Toast.makeText(this, "音箱播放流程正在运行，请稍候", Toast.LENGTH_SHORT).show();
            return;
        }
        showStatus("正在检查运行权限");
        AccessibilitySettings.ensureEnabled(this);
        if (!QQMusicAccessibilityService.isEnabled(this)) {
            showAccessibilityGuide();
            return;
        }
        projectionChannel = channel;
        projectionServiceRetries = 0;
        projectionPending = true;
        updateActionState(tvStartButton, tvCancelButton, true, "开机并播放");
        if (!bluetooth.hasPermission()) {
            showStatus("正在请求附近设备权限");
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},
                    REQUEST_PROJECTION_PERMISSION);
            return;
        }
        continueProjection();
    }

    private void continueProjection() {
        if (!projectionPending) return;
        if (!bluetooth.isEnabled()) {
            try {
                showStatus("正在开启蓝牙，请允许系统请求");
                startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),
                        REQUEST_PROJECTION_ENABLE);
                return;
            } catch (RuntimeException e) {
                finishProjectionPendingWithError("无法打开蓝牙授权界面");
                return;
            }
        }
        if (!QQMusicAccessibilityService.isReady()) {
            showStatus("正在等待自动控制服务就绪");
            if (projectionServiceRetries++ < 20) {
                tvStartButton.postDelayed(this::continueProjection, 250);
            } else {
                finishProjectionPendingWithError("无障碍服务尚未连接，请稍后重试");
            }
            return;
        }
        projectionServiceRetries = 0;
        projectionPending = false;
        televisionRunning = true;
        projectionCoordinator.start(projectionChannel);
    }

    private void finishProjectionPendingWithError(String message) {
        android.util.Log.e("AutoPlay", message);
        projectionPending = false;
        televisionRunning = false;
        updateActionState(tvStartButton, tvCancelButton, false, "开机并播放");
        showResult(message);
    }

    private void showDevicePicker() {
        List<DeviceCache.Device> devices = refreshDeviceSnapshot();
        if (devices.isEmpty()) {
            if (!bluetooth.hasPermission()) {
                requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},
                        REQUEST_DEVICE_PICKER_PERMISSION);
            } else {
                Toast.makeText(this, bluetooth.isEnabled()
                        ? "暂无已配对设备，请先在系统蓝牙设置中配对"
                        : "暂无保存的音箱，请先开启蓝牙并配对", Toast.LENGTH_LONG).show();
            }
            return;
        }
        List<String> names = new ArrayList<>();
        int selected = -1;
        for (DeviceCache.Device device : devices) {
            names.add(device.name);
            if (device.address.equals(config.getAddress())) selected = names.size() - 1;
        }
        choiceDialog = Ui.showChoicePicker(this, "选择音箱", names, selected, index -> {
            DeviceCache.Device device = devices.get(index);
            config.save(device.address, config.getSource());
            updateSelection();
        });
    }

    private List<DeviceCache.Device> refreshDeviceSnapshot() {
        if (bluetooth.hasPermission() && bluetooth.isEnabled()) {
            try {
                List<DeviceCache.Device> devices = new ArrayList<>();
                for (BluetoothDevice device : bluetooth.getBondedDevices()) {
                    devices.add(new DeviceCache.Device(device.getAddress(),
                            ConfigValidator.displayDeviceName(device.getName(), device.getAddress())));
                }
                config.saveDevices(devices);
            } catch (SecurityException ignored) {
                // Keep the last snapshot when this system denies the device list.
            }
        }
        return config.getDevices();
    }

    private void showSourcePicker() {
        PlaybackSource[] sources = PlaybackSource.values();
        List<String> names = new ArrayList<>();
        int selected = 0;
        for (PlaybackSource source : sources) {
            names.add(source.label());
            if (source == config.getSource()) selected = names.size() - 1;
        }
        choiceDialog = Ui.showChoicePicker(this, "选择播放来源", names, selected, index -> {
            config.save(config.getAddress(), sources[index]);
            updateSelection();
        });
    }

    private void showAccessibilityGuide() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(24), dp(8), dp(24), 0);
        TextView guide = Ui.text(this,
                "1. 用 USB 连接手机和电脑，并开启 USB 调试。\n"
                        + "2. 在电脑终端执行下方命令。\n"
                        + "3. 回到本应用，系统会自动恢复本应用的无障碍服务。",
                15, Ui.INK);
        guide.setLineSpacing(0, 1.25f);
        content.addView(guide);
        TextView command = Ui.text(this, ACCESSIBILITY_COMMAND, 13, Ui.ACCENT);
        command.setTypeface(Typeface.MONOSPACE);
        command.setTextIsSelectable(true);
        command.setPadding(dp(14), dp(14), dp(14), dp(14));
        command.setBackground(Ui.rounded(this, Ui.INK, 14));
        LinearLayout.LayoutParams commandParams = new LinearLayout.LayoutParams(-1, -2);
        commandParams.setMargins(0, dp(18), 0, dp(8));
        content.addView(command, commandParams);
        new AlertDialog.Builder(this)
                .setTitle("电脑授权")
                .setView(content)
                .setPositiveButton("一键复制", (dialog, which) -> copyAccessibilityCommand())
                .setNegativeButton("取消", null)
                .show();
    }

    private void copyAccessibilityCommand() {
        ClipboardManager clipboard = getSystemService(ClipboardManager.class);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("无障碍授权命令", ACCESSIBILITY_COMMAND));
            Toast.makeText(this, "授权命令已复制", Toast.LENGTH_SHORT).show();
        }
    }

    private void beginStart() {
        if (televisionRunning || projectionPending) {
            Toast.makeText(this, "电视/投影流程正在运行，请稍候", Toast.LENGTH_SHORT).show();
            return;
        }
        String error = ConfigValidator.validateAddress(config.getAddress());
        if (error != null) {
            Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
            showDevicePicker();
            return;
        }
        showStatus("正在检查运行权限");
        AccessibilitySettings.ensureEnabled(this);
        if (!QQMusicAccessibilityService.isEnabled(this)) {
            showAccessibilityGuide();
            return;
        }
        startPending = true;
        updateActionState(startButton, speakerCancelButton, true, "开始播放");
        if (!bluetooth.hasPermission()) {
            showStatus("正在请求附近设备权限");
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, REQUEST_PERMISSION);
            return;
        }
        continueStart();
    }

    private void continueStart() {
        if (!startPending) return;
        if (!bluetooth.isEnabled()) {
            try {
                showStatus("正在开启蓝牙，请允许系统请求");
                startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), REQUEST_ENABLE);
                return;
            } catch (RuntimeException e) {
                finishPendingWithError("无法打开蓝牙授权界面");
                return;
            }
        }
        startPending = false;
        speakerRunning = true;
        showStatus("（1/6）正在连接蓝牙音箱「" + deviceName.getText() + "」");
        coordinator.start(config.getAddress(), config.getSource());
    }

    private void finishPendingWithError(String message) {
        startPending = false;
        updateActionState(startButton, speakerCancelButton, false, "开始播放");
        showResult(message);
    }

    private void cancelAutomation(boolean television) {
        if (television) {
            if (!televisionRunning && !projectionPending) return;
            projectionPending = false;
            bluetooth.close();
            music.close();
            webTvLive.cancel();
            QQMusicAccessibilityService.cancelPending();
            projectionCoordinator.cancel();
            televisionRunning = false;
            updateActionState(tvStartButton, tvCancelButton, false, "开机并播放");
        } else {
            if (!speakerRunning && !startPending) return;
            startPending = false;
            bluetooth.close();
            music.close();
            coordinator.cancel();
            speakerRunning = false;
            updateActionState(startButton, speakerCancelButton, false, "开始播放");
        }
        showStatus(television ? "已取消视频投影" : "已取消音乐播放");
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_PROJECTION_PERMISSION) {
            if (!projectionPending) return;
            if (bluetooth.hasPermission()) continueProjection();
            else finishProjectionPendingWithError("需要“附近设备”权限才能开启极米投影");
            return;
        }
        if (requestCode == REQUEST_DEVICE_PICKER_PERMISSION) {
            if (bluetooth.hasPermission()) showDevicePicker();
            else Toast.makeText(this, "需要“附近设备”权限才能选择音箱", Toast.LENGTH_LONG).show();
            return;
        }
        if (requestCode != REQUEST_PERMISSION || !startPending) return;
        if (bluetooth.hasPermission()) continueStart();
        else finishPendingWithError("需要“附近设备”权限才能连接音箱");
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PROJECTION_ENABLE) {
            if (!projectionPending) return;
            if (resultCode == RESULT_OK || bluetooth.isEnabled()) continueProjection();
            else finishProjectionPendingWithError("未开启蓝牙，已取消播放");
            return;
        }
        if (requestCode != REQUEST_ENABLE || !startPending) return;
        if (resultCode == RESULT_OK || bluetooth.isEnabled()) {
            refreshDeviceSnapshot();
            updateSelection();
            continueStart();
        } else finishPendingWithError("未开启蓝牙，已取消播放");
    }

    @Override protected void onResume() {
        super.onResume();
        AccessibilitySettings.ensureEnabled(this);
        refreshDeviceSnapshot();
        updateSelection();
        updateTvSelection();
        updateAccessibilityStatus();
    }

    @Override protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(bluetoothStateReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(bluetoothStateReceiver, filter);
        }
    }

    @Override protected void onStop() {
        unregisterReceiver(bluetoothStateReceiver);
        super.onStop();
    }

    private void updateSelection() {
        String address = config.getAddress();
        String name = null;
        for (DeviceCache.Device device : config.getDevices()) {
            if (device.address.equals(address)) {
                name = device.name;
                break;
            }
        }
        deviceName.setText(ConfigValidator.displayDeviceName(name, address));
        sourceName.setText(config.getSource().label());
    }

    private void updateTvSelection() {
        tvDeviceName.setText("极米投影仪");
        ProjectionApplication application = config.getTvApplication();
        tvAppName.setText(application == ProjectionApplication.WEBTV_LIVE
                && ConfigValidator.validateWebTvLiveToken(config.getWebTvLiveToken()) != null
                ? "WebTvLive（未配对）" : application.label());
        tvChannelName.setText(config.getTvChannel().label());
    }

    private void updateAccessibilityStatus() {
        boolean enabled = QQMusicAccessibilityService.isEnabled(this);
        styleAccessibilityStatus(accessibilityContainer, accessibilityIcon, accessibilityStatus,
                accessibilityAction, enabled);
        styleAccessibilityStatus(tvAccessibilityContainer, tvAccessibilityIcon,
                tvAccessibilityStatus, tvAccessibilityAction, enabled);
    }

    private void styleAccessibilityStatus(LinearLayout container, TextView icon, TextView status,
            Button action, boolean enabled) {
        icon.setText(enabled ? "✓" : "×");
        icon.setTextColor(enabled ? 0xFF4B691E : 0xFFD94A3D);
        status.setText(enabled ? "无障碍已授权" : "无障碍未授权");
        container.setBackground(Ui.rounded(this, enabled ? 0xFFE8EBE2 : 0xFFFFE9E0, 16));
        action.setVisibility(enabled ? View.GONE : View.VISIBLE);
    }

    @Override protected void onDestroy() {
        if (statusToast != null) statusToast.cancel();
        if (choiceDialog != null) choiceDialog.dismiss();
        bluetooth.close();
        music.close();
        webTvLive.close();
        super.onDestroy();
    }

    private int dp(int value) { return Ui.dp(this, value); }
}
