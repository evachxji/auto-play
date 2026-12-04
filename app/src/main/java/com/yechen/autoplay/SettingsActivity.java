package com.yechen.autoplay;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothDevice;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public final class SettingsActivity extends Activity {
    private static final int REQUEST_PERMISSION = 20;
    private ConfigStore config;
    private BluetoothConnector bluetooth;
    private RadioGroup deviceGroup;
    private RadioGroup sourceGroup;
    private TextView deviceStatus;
    private LinearLayout content;
    private TextView automationStatus;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        config = new ConfigStore(this);
        bluetooth = new BluetoothConnector(this);
        buildUi();
        if (bluetooth.hasPermission()) loadDevices();
        else requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT}, REQUEST_PERMISSION);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BACKGROUND);
        root.setPadding(dp(20), dp(10), dp(20), dp(20));
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(dp(20), dp(10) + insets.getSystemWindowInsetTop(),
                    dp(20), dp(20) + insets.getSystemWindowInsetBottom());
            return insets;
        });

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton back = new ImageButton(this);
        back.setImageResource(R.drawable.ic_arrow_back);
        back.setContentDescription("返回");
        back.setBackground(Ui.rounded(this, 0xFFFFFFFF, 16));
        back.setOnClickListener(v -> finish());
        toolbar.addView(back, new LinearLayout.LayoutParams(dp(50), dp(50)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(16), 0, 0, 0);
        TextView eyebrow = Ui.text(this, "PLAYBACK SETUP", 10, Ui.MUTED);
        eyebrow.setLetterSpacing(0.14f);
        titles.addView(eyebrow);
        TextView title = Ui.text(this, "播放配置", 25, Ui.INK);
        title.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        titles.addView(title);
        toolbar.addView(titles, new LinearLayout.LayoutParams(0, dp(68), 1));
        root.addView(toolbar);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, 0, 1);
        scrollParams.setMargins(0, dp(14), 0, dp(16));
        root.addView(scroll, scrollParams);

        LinearLayout deviceCard = addCard("蓝牙音箱", "SPEAKER");
        deviceStatus = Ui.text(this, "", 13, Ui.MUTED);
        deviceCard.addView(deviceStatus, new LinearLayout.LayoutParams(-1, -2));
        deviceGroup = new RadioGroup(this);
        LinearLayout.LayoutParams deviceParams = new LinearLayout.LayoutParams(-1, -2);
        deviceParams.setMargins(0, dp(10), 0, 0);
        deviceCard.addView(deviceGroup, deviceParams);

        LinearLayout sourceCard = addCard("QQ 音乐来源", "SOURCE");
        sourceGroup = new RadioGroup(this);
        for (PlaybackSource source : PlaybackSource.values()) {
            RadioButton button = option(source.label());
            button.setTag(source);
            sourceGroup.addView(button, optionParams());
            if (source == config.getSource()) sourceGroup.check(button.getId());
        }
        sourceCard.addView(sourceGroup, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout automationCard = addCard("QQ 音乐播放控制", "AUTOMATION");
        automationStatus = Ui.text(this, "", 14, Ui.MUTED);
        automationStatus.setLineSpacing(0, 1.2f);
        automationCard.addView(automationStatus, new LinearLayout.LayoutParams(-1, -2));
        Button permission = new Button(this);
        permission.setText("管理无障碍权限");
        Ui.styleSecondary(permission);
        permission.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        LinearLayout.LayoutParams permissionParams = new LinearLayout.LayoutParams(-1, dp(50));
        permissionParams.setMargins(0, dp(14), 0, 0);
        automationCard.addView(permission, permissionParams);

        Button save = new Button(this);
        save.setText("保存配置");
        Ui.stylePrimary(save);
        save.setOnClickListener(v -> save());
        root.addView(save, new LinearLayout.LayoutParams(-1, dp(60)));
        setContentView(root);
    }

    private LinearLayout addCard(String title, String eyebrow) {
        LinearLayout card = Ui.card(this);
        TextView eyebrowView = Ui.text(this, eyebrow, 10, Ui.MUTED);
        eyebrowView.setLetterSpacing(0.16f);
        card.addView(eyebrowView);
        TextView titleView = Ui.text(this, title, 20, Ui.INK);
        titleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.setMargins(0, dp(4), 0, dp(12));
        card.addView(titleView, titleParams);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.setMargins(0, 0, 0, dp(14));
        content.addView(card, cardParams);
        return card;
    }

    private RadioButton option(String label) {
        RadioButton button = new RadioButton(this);
        button.setText(label);
        button.setId(View.generateViewId());
        Ui.styleOption(button);
        return button;
    }

    private RadioGroup.LayoutParams optionParams() {
        RadioGroup.LayoutParams params = new RadioGroup.LayoutParams(-1, -2);
        params.setMargins(0, dp(5), 0, dp(5));
        return params;
    }

    private void loadDevices() {
        deviceGroup.removeAllViews();
        String savedAddress = config.getAddress();
        try {
            for (BluetoothDevice device : bluetooth.getBondedDevices()) {
                String name = device.getName() == null ? "未命名设备" : device.getName();
                RadioButton button = option(name + "\n" + device.getAddress());
                button.setTag(device.getAddress());
                deviceGroup.addView(button, optionParams());
                if (device.getAddress().equals(savedAddress)) deviceGroup.check(button.getId());
            }
            deviceStatus.setText(deviceGroup.getChildCount() == 0 ? "暂无已配对设备，请先在系统蓝牙设置中配对" : "从已配对设备中选择一个");
        } catch (SecurityException e) {
            deviceStatus.setText("没有附近设备权限，无法读取已配对设备");
        }
    }

    private void save() {
        int deviceId = deviceGroup.getCheckedRadioButtonId();
        if (deviceId == -1) {
            Toast.makeText(this, "请选择蓝牙音箱", Toast.LENGTH_SHORT).show();
            return;
        }
        View device = deviceGroup.findViewById(deviceId);
        int sourceId = sourceGroup.getCheckedRadioButtonId();
        PlaybackSource source = (PlaybackSource) sourceGroup.findViewById(sourceId).getTag();
        config.save((String) device.getTag(), source);
        Toast.makeText(this, "配置已保存", Toast.LENGTH_SHORT).show();
        finish();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_PERMISSION) return;
        if (bluetooth.hasPermission()) loadDevices();
        else deviceStatus.setText("请允许“附近设备”权限后重新进入设置");
    }

    @Override protected void onResume() {
        super.onResume();
        AccessibilitySettings.ensureEnabled(this);
        String message = QQMusicAccessibilityService.isEnabled(this)
                ? "无障碍权限已开启" : "需要无障碍权限来点击 QQ 音乐播放按钮";
        automationStatus.setText(message + "\n电脑授权后，重进应用会自动恢复权限");
    }

    @Override protected void onDestroy() {
        bluetooth.close();
        super.onDestroy();
    }

    private int dp(int value) { return Ui.dp(this, value); }
}
