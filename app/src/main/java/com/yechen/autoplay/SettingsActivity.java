package com.yechen.autoplay;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothDevice;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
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
        root.setBackgroundColor(Color.WHITE);
        root.setPadding(dp(24), dp(18), dp(24), dp(20));
        TextView title = new TextView(this);
        title.setText("播放配置");
        title.setTextSize(24);
        title.setTextColor(Color.BLACK);
        root.addView(title, new LinearLayout.LayoutParams(-1, dp(52)));

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        addHeading("蓝牙音箱");
        deviceStatus = new TextView(this);
        deviceStatus.setTextSize(15);
        deviceStatus.setTextColor(Color.GRAY);
        content.addView(deviceStatus, new LinearLayout.LayoutParams(-1, -2));
        deviceGroup = new RadioGroup(this);
        content.addView(deviceGroup, new LinearLayout.LayoutParams(-1, -2));

        addHeading("QQ 音乐来源");
        sourceGroup = new RadioGroup(this);
        for (PlaybackSource source : PlaybackSource.values()) {
            RadioButton button = new RadioButton(this);
            button.setText(source.label());
            button.setTextSize(18);
            button.setTag(source);
            button.setId(View.generateViewId());
            sourceGroup.addView(button, new RadioGroup.LayoutParams(-1, dp(52)));
            if (source == config.getSource()) sourceGroup.check(button.getId());
        }
        content.addView(sourceGroup, new LinearLayout.LayoutParams(-1, -2));

        Button save = new Button(this);
        save.setText("保存");
        save.setTextSize(18);
        save.setOnClickListener(v -> save());
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(-1, dp(54));
        saveParams.setMargins(0, dp(16), 0, 0);
        root.addView(save, saveParams);
        setContentView(root);
    }

    private void addHeading(String text) {
        TextView heading = new TextView(this);
        heading.setText(text);
        heading.setTextSize(17);
        heading.setTextColor(Color.DKGRAY);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        content.addView(heading, new LinearLayout.LayoutParams(-1, dp(48)));
    }

    private void loadDevices() {
        deviceGroup.removeAllViews();
        String savedAddress = config.getAddress();
        try {
            for (BluetoothDevice device : bluetooth.getBondedDevices()) {
                String name = device.getName() == null ? "未命名设备" : device.getName();
                RadioButton button = new RadioButton(this);
                button.setText(name + "\n" + device.getAddress());
                button.setTextSize(17);
                button.setTag(device.getAddress());
                button.setId(View.generateViewId());
                deviceGroup.addView(button, new RadioGroup.LayoutParams(-1, dp(68)));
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

    @Override protected void onDestroy() {
        bluetooth.close();
        super.onDestroy();
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
