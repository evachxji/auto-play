package com.yechen.autoplay;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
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
    private static final String ACCESSIBILITY_COMMAND =
            "adb shell pm grant com.yechen.autoplay android.permission.WRITE_SECURE_SETTINGS";
    private ConfigStore config;
    private BluetoothConnector bluetooth;
    private QQMusicPlayer music;
    private StartCoordinator coordinator;
    private TextView deviceName;
    private TextView sourceName;
    private LinearLayout accessibilityContainer;
    private TextView accessibilityIcon;
    private TextView accessibilityStatus;
    private Button accessibilityAction;
    private Button startButton;
    private boolean startPending;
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
        buildUi();
        coordinator = new StartCoordinator(bluetooth, music, new StartCoordinator.Callback() {
            @Override public void onStatus(String message) { startButton.setText(message); }
            @Override public void onSuccess(String message) {}
            @Override public void onError(String message) {
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
            }
            @Override public void onFinished() {
                startButton.setEnabled(true);
                startButton.setText("开始播放");
            }
        });
        handleAutoStart(getIntent(), savedInstanceState != null);
    }

    private void handleAutoStart(Intent intent, boolean restored) {
        if (AutoStartRequest.shouldStart(intent.getAction(), restored)) {
            startButton.post(this::beginStart);
        }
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

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView eyebrow = Ui.text(this, "AUTO PLAY", 11, Ui.MUTED);
        eyebrow.setLetterSpacing(0.18f);
        eyebrow.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        titles.addView(eyebrow);
        TextView title = Ui.text(this, "自动播放", 30, Ui.INK);
        title.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        titles.addView(title);
        root.addView(titles, new LinearLayout.LayoutParams(-1, dp(76)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -1));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        content.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 0.4f));
        TextView headline = Ui.text(this, "音箱就位，\n即刻开听。", 38, Ui.INK);
        headline.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        headline.setLineSpacing(dp(5), 1);
        LinearLayout.LayoutParams headlineParams = new LinearLayout.LayoutParams(-1, -2);
        headlineParams.setMargins(0, dp(28), 0, 0);
        content.addView(headline, headlineParams);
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
        dividerParams.setMargins(0, dp(22), 0, dp(18));
        card.addView(divider, dividerParams);
        LinearLayout sourceRow = new LinearLayout(this);
        sourceRow.setGravity(Gravity.CENTER_VERTICAL);
        sourceRow.setOnClickListener(v -> showSourcePicker());
        sourceRow.addView(Ui.text(this, "播放来源", 14, Ui.MUTED), new LinearLayout.LayoutParams(0, -2, 1));
        sourceName = Ui.text(this, "", 17, Ui.INK);
        sourceName.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        sourceRow.addView(sourceName);
        TextView sourceArrow = Ui.text(this, "  ▾", 18, Ui.MUTED);
        sourceRow.addView(sourceArrow);
        card.addView(sourceRow);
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
        root.addView(startButton, new LinearLayout.LayoutParams(-1, dp(64)));
        TextView footer = Ui.text(this, "蓝牙连接后自动打开 QQ 音乐", 12, Ui.MUTED);
        footer.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(-1, -2);
        footerParams.setMargins(0, dp(12), 0, 0);
        root.addView(footer, footerParams);
        setContentView(root);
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
        PopupMenu popup = new PopupMenu(this, deviceName);
        for (int i = 0; i < devices.size(); i++) {
            popup.getMenu().add(0, i, i, devices.get(i).name);
        }
        popup.setOnMenuItemClickListener(item -> {
            DeviceCache.Device device = devices.get(item.getItemId());
            config.save(device.address, config.getSource());
            updateSelection();
            return true;
        });
        popup.show();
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
        PopupMenu popup = new PopupMenu(this, sourceName);
        for (int i = 0; i < sources.length; i++) popup.getMenu().add(0, i, i, sources[i].label());
        popup.setOnMenuItemClickListener(item -> {
            config.save(config.getAddress(), sources[item.getItemId()]);
            updateSelection();
            return true;
        });
        popup.show();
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
        String error = ConfigValidator.validateAddress(config.getAddress());
        if (error != null) {
            Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
            showDevicePicker();
            return;
        }
        AccessibilitySettings.ensureEnabled(this);
        if (!QQMusicAccessibilityService.isEnabled(this)) {
            showAccessibilityGuide();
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
        coordinator.start(config.getAddress(), config.getSource());
    }

    private void finishPendingWithError(String message) {
        startPending = false;
        startButton.setEnabled(true);
        startButton.setText("开始播放");
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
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

    private void updateAccessibilityStatus() {
        boolean enabled = QQMusicAccessibilityService.isEnabled(this);
        accessibilityIcon.setText(enabled ? "✓" : "×");
        accessibilityIcon.setTextColor(enabled ? 0xFF4B691E : 0xFFD94A3D);
        accessibilityStatus.setText(enabled ? "无障碍已授权" : "无障碍未授权");
        accessibilityContainer.setBackground(Ui.rounded(this, enabled ? 0xFFE8EBE2 : 0xFFFFE9E0, 16));
        accessibilityAction.setVisibility(enabled ? View.GONE : View.VISIBLE);
    }

    @Override protected void onDestroy() {
        bluetooth.close();
        music.close();
        super.onDestroy();
    }

    private int dp(int value) { return Ui.dp(this, value); }
}
