package com.yechen.autoplay;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private static final int REQUEST_PERMISSION = 10;
    private static final int REQUEST_ENABLE = 11;
    private ConfigStore config;
    private BluetoothConnector bluetooth;
    private QQMusicPlayer music;
    private StartCoordinator coordinator;
    private TextView deviceName;
    private TextView sourceName;
    private TextView status;
    private Button startButton;
    private boolean startPending;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        config = new ConfigStore(this);
        bluetooth = new BluetoothConnector(this);
        music = new QQMusicPlayer(this);
        buildUi();
        coordinator = new StartCoordinator(bluetooth, music, new StartCoordinator.Callback() {
            @Override public void onStatus(String message) { status.setText(message); }
            @Override public void onSuccess(String message) { status.setText(message); }
            @Override public void onError(String message) { status.setText(message); }
            @Override public void onFinished() { startButton.setEnabled(true); }
        });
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

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView eyebrow = Ui.text(this, "AUTO PLAY", 11, Ui.MUTED);
        eyebrow.setLetterSpacing(0.18f);
        eyebrow.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        titles.addView(eyebrow);
        TextView title = Ui.text(this, "自动播放", 27, Ui.INK);
        title.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        titles.addView(title);
        toolbar.addView(titles, new LinearLayout.LayoutParams(0, dp(68), 1));
        ImageButton settings = new ImageButton(this);
        settings.setImageResource(R.drawable.ic_settings);
        settings.setColorFilter(Ui.ACCENT);
        settings.setContentDescription("设置");
        settings.setBackground(Ui.rounded(this, Ui.INK, 18));
        settings.setOnClickListener(v -> openSettings());
        toolbar.addView(settings, new LinearLayout.LayoutParams(dp(52), dp(52)));
        root.addView(toolbar);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -1));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        Space topSpace = new Space(this);
        content.addView(topSpace, new LinearLayout.LayoutParams(1, 0, 0.45f));
        TextView headline = Ui.text(this, "音箱就位，\n即刻开听。", 38, Ui.INK);
        headline.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        headline.setLineSpacing(dp(5), 1);
        LinearLayout.LayoutParams headlineParams = new LinearLayout.LayoutParams(-1, -2);
        headlineParams.setMargins(0, dp(28), 0, 0);
        content.addView(headline, headlineParams);
        TextView subtitle = Ui.text(this, "连接蓝牙音箱，让 QQ 音乐接着唱。", 15, Ui.MUTED);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.setMargins(0, dp(12), 0, dp(26));
        content.addView(subtitle, subtitleParams);

        LinearLayout card = Ui.card(this);
        LinearLayout deviceRow = new LinearLayout(this);
        deviceRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout deviceInfo = new LinearLayout(this);
        deviceInfo.setOrientation(LinearLayout.VERTICAL);
        deviceInfo.addView(Ui.text(this, "当前音箱", 13, Ui.MUTED));
        deviceName = Ui.text(this, "", 25, Ui.INK);
        deviceName.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        deviceName.setMaxLines(2);
        deviceName.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(-1, -2);
        nameParams.setMargins(0, dp(7), 0, 0);
        deviceInfo.addView(deviceName, nameParams);
        deviceRow.addView(deviceInfo, new LinearLayout.LayoutParams(0, -2, 1));
        FrameLayout playMark = new FrameLayout(this);
        playMark.setBackground(Ui.rounded(this, Ui.ACCENT, 24));
        ImageView playIcon = new ImageView(this);
        playIcon.setImageResource(R.drawable.ic_play_arrow);
        playIcon.setContentDescription("播放");
        FrameLayout.LayoutParams playParams = new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER);
        playMark.addView(playIcon, playParams);
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(dp(72), dp(72));
        markParams.setMargins(dp(14), 0, 0, 0);
        deviceRow.addView(playMark, markParams);
        card.addView(deviceRow);

        View divider = new View(this);
        divider.setBackgroundColor(0xFFE7E9E1);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(-1, dp(1));
        dividerParams.setMargins(0, dp(22), 0, dp(18));
        card.addView(divider, dividerParams);
        LinearLayout sourceRow = new LinearLayout(this);
        sourceRow.setGravity(Gravity.CENTER_VERTICAL);
        sourceRow.addView(Ui.text(this, "播放来源", 14, Ui.MUTED), new LinearLayout.LayoutParams(0, -2, 1));
        sourceName = Ui.text(this, "", 17, Ui.INK);
        sourceName.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        sourceRow.addView(sourceName);
        card.addView(sourceRow);
        content.addView(card);

        status = Ui.text(this, "准备就绪", 15, Ui.INK);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(16), dp(14), dp(16), dp(14));
        status.setBackground(Ui.rounded(this, 0xFFE8EBE2, 16));
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-1, -2);
        statusParams.setMargins(0, dp(18), 0, dp(20));
        content.addView(status, statusParams);
        Space bottomSpace = new Space(this);
        content.addView(bottomSpace, new LinearLayout.LayoutParams(1, 0, 0.55f));

        startButton = new Button(this);
        startButton.setText("开始播放");
        Ui.stylePrimary(startButton);
        startButton.setOnClickListener(v -> beginStart());
        root.addView(startButton, new LinearLayout.LayoutParams(-1, dp(64)));
        TextView footer = Ui.text(this, "蓝牙连接后自动打开 QQ 音乐", 12, Ui.MUTED);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(-1, -2);
        footerParams.setMargins(0, dp(12), 0, 0);
        root.addView(footer, footerParams);
        setContentView(root);
    }

    private void openSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
    }

    private void beginStart() {
        String error = ConfigValidator.validateAddress(config.getAddress());
        if (error != null) {
            status.setText(error);
            openSettings();
            return;
        }
        AccessibilitySettings.ensureEnabled(this);
        if (!QQMusicAccessibilityService.isEnabled(this)) {
            status.setText("请允许“QQ 音乐播放控制”的无障碍权限");
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            return;
        }
        startButton.setEnabled(false);
        startPending = true;
        if (!bluetooth.hasPermission()) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, REQUEST_PERMISSION);
            return;
        }
        continueStart();
    }

    private void continueStart() {
        if (!startPending) return;
        if (!bluetooth.isEnabled()) {
            try {
                startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), REQUEST_ENABLE);
                return;
            } catch (RuntimeException e) {
                finishPendingWithError("无法打开蓝牙授权界面");
                return;
            }
        }
        startPending = false;
        status.setText("正在连接蓝牙音箱…");
        coordinator.start(config.getAddress(), config.getSource());
    }

    private void finishPendingWithError(String message) {
        startPending = false;
        startButton.setEnabled(true);
        status.setText(message);
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_PERMISSION || !startPending) return;
        if (bluetooth.hasPermission()) continueStart();
        else finishPendingWithError("需要“附近设备”权限才能连接音箱");
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_ENABLE || !startPending) return;
        if (resultCode == RESULT_OK || bluetooth.isEnabled()) continueStart();
        else finishPendingWithError("未开启蓝牙，已取消播放");
    }

    @Override protected void onResume() {
        super.onResume();
        AccessibilitySettings.ensureEnabled(this);
        String address = config.getAddress();
        String name = null;
        try {
            if (bluetooth.hasPermission()) {
                for (BluetoothDevice device : bluetooth.getBondedDevices()) {
                    if (device.getAddress().equals(address)) {
                        name = device.getName();
                        break;
                    }
                }
            }
        } catch (SecurityException ignored) {
            // Keep the saved address when this system denies the device name.
        }
        deviceName.setText(ConfigValidator.displayDeviceName(name, address));
        sourceName.setText(config.getSource().label());
    }

    @Override protected void onDestroy() {
        bluetooth.close();
        music.close();
        super.onDestroy();
    }

    private int dp(int value) { return Ui.dp(this, value); }
}
