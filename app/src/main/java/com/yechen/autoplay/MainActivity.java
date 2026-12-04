package com.yechen.autoplay;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private static final int REQUEST_PERMISSION = 10;
    private static final int REQUEST_ENABLE = 11;
    private ConfigStore config;
    private BluetoothConnector bluetooth;
    private QQMusicPlayer music;
    private StartCoordinator coordinator;
    private TextView summary;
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
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.WHITE);
        int margin = dp(24);

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(margin, dp(12), margin, 0);
        TextView title = new TextView(this);
        title.setText("自动播放");
        title.setTextSize(24);
        title.setTextColor(Color.BLACK);
        toolbar.addView(title, new LinearLayout.LayoutParams(0, dp(56), 1));
        ImageButton settings = new ImageButton(this);
        settings.setImageResource(R.drawable.ic_settings);
        settings.setContentDescription("设置");
        settings.setBackgroundColor(Color.TRANSPARENT);
        settings.setOnClickListener(v -> openSettings());
        toolbar.addView(settings, new LinearLayout.LayoutParams(dp(56), dp(56)));
        FrameLayout.LayoutParams toolbarParams = new FrameLayout.LayoutParams(-1, dp(68), Gravity.TOP);
        root.addView(toolbar, toolbarParams);

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        center.setPadding(margin, margin, margin, margin);
        summary = new TextView(this);
        summary.setGravity(Gravity.CENTER);
        summary.setTextSize(17);
        summary.setTextColor(Color.DKGRAY);
        center.addView(summary, new LinearLayout.LayoutParams(-1, -2));
        status = new TextView(this);
        status.setGravity(Gravity.CENTER);
        status.setTextSize(18);
        status.setTextColor(Color.BLACK);
        status.setPadding(0, dp(28), 0, 0);
        status.setText("准备就绪");
        center.addView(status, new LinearLayout.LayoutParams(-1, -2));
        FrameLayout.LayoutParams centerParams = new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER);
        centerParams.setMargins(0, dp(68), 0, dp(100));
        root.addView(center, centerParams);

        startButton = new Button(this);
        startButton.setText("开始");
        startButton.setTextSize(20);
        startButton.setOnClickListener(v -> beginStart());
        FrameLayout.LayoutParams startParams = new FrameLayout.LayoutParams(-1, dp(58), Gravity.BOTTOM);
        startParams.setMargins(margin, 0, margin, dp(28));
        root.addView(startButton, startParams);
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
        String address = config.getAddress().isEmpty() ? "未配置" : config.getAddress();
        summary.setText("音箱：" + address + "\n来源：" + config.getSource().label());
    }

    @Override protected void onDestroy() {
        bluetooth.close();
        music.close();
        super.onDestroy();
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
