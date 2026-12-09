package com.yechen.autoplay;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public final class BluetoothConnector implements StartCoordinator.BluetoothGateway,
        ProjectionStartCoordinator.AudioGateway {
    private static final long TIMEOUT_MS = 20_000;
    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final BluetoothAdapter adapter;
    private BluetoothProfile a2dp;
    private BluetoothDevice device;
    private StartCoordinator.ResultCallback callback;
    private StartCoordinator.ResultCallback disconnectCallback;
    private BluetoothProfile disconnectProxy;
    private int disconnectProfile;
    private int disconnectProfileIndex;
    private boolean disconnecting;
    private long startedAt;
    private boolean done = true;

    public BluetoothConnector(Context context) {
        this.context = context.getApplicationContext();
        BluetoothManager manager = context.getSystemService(BluetoothManager.class);
        adapter = manager == null ? null : manager.getAdapter();
    }

    public boolean hasPermission() {
        return android.os.Build.VERSION.SDK_INT < 31
                || context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    }

    public boolean isEnabled() {
        return hasPermission() && adapter != null && adapter.isEnabled();
    }

    public List<BluetoothDevice> getBondedDevices() {
        if (!hasPermission() || adapter == null) return new ArrayList<>();
        return new ArrayList<>(adapter.getBondedDevices());
    }

    @Override public void disconnectConnected(StartCoordinator.ResultCallback callback) {
        close();
        if (!hasPermission()) {
            callback.onError("缺少附近设备权限，无法断开蓝牙音频设备");
            return;
        }
        if (adapter == null) {
            callback.onError("本机不支持蓝牙");
            return;
        }
        disconnecting = true;
        disconnectCallback = callback;
        disconnectProfileIndex = 0;
        requestNextAudioProfile();
    }

    static boolean shouldRequestAudioProfile(int connectionState) {
        return connectionState != BluetoothProfile.STATE_DISCONNECTED;
    }

    static int[] audioProfileIds() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return new int[]{BluetoothProfile.A2DP, BluetoothProfile.HEADSET,
                    BluetoothProfile.HEARING_AID, BluetoothProfile.LE_AUDIO};
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return new int[]{BluetoothProfile.A2DP, BluetoothProfile.HEADSET,
                    BluetoothProfile.HEARING_AID};
        }
        return new int[]{BluetoothProfile.A2DP, BluetoothProfile.HEADSET};
    }

    private void requestNextAudioProfile() {
        if (!disconnecting) return;
        int[] profiles = audioProfileIds();
        if (disconnectProfileIndex >= profiles.length) {
            finishAudioDisconnect(null);
            return;
        }
        final int profile = profiles[disconnectProfileIndex++];
        final int step = disconnectProfileIndex;
        disconnectProfile = profile;
        try {
            if (!shouldRequestAudioProfile(adapter.getProfileConnectionState(profile))) {
                requestNextAudioProfile();
                return;
            }
            handler.postDelayed(() -> {
                if (disconnecting && disconnectProfile == profile && disconnectProfileIndex == step) {
                    finishAudioDisconnect("断开蓝牙音频超时，请检查系统蓝牙状态");
                }
            }, 5_000);
            boolean accepted = adapter.getProfileProxy(context, new BluetoothProfile.ServiceListener() {
                @Override public void onServiceConnected(int connectedProfile, BluetoothProfile proxy) {
                    if (!disconnecting || connectedProfile != disconnectProfile) {
                        adapter.closeProfileProxy(connectedProfile, proxy);
                        return;
                    }
                    disconnectAudioDevices(connectedProfile, proxy);
                }

                @Override public void onServiceDisconnected(int disconnectedProfile) {
                    if (disconnecting && disconnectedProfile == disconnectProfile) {
                        closeAudioProxy();
                        requestNextAudioProfile();
                    }
                }
            }, profile);
            if (!accepted) requestNextAudioProfile();
        } catch (SecurityException e) {
            finishAudioDisconnect("缺少附近设备权限，无法断开蓝牙音频设备");
        } catch (RuntimeException e) {
            finishAudioDisconnect("断开蓝牙音频失败：" + e.getClass().getSimpleName());
        }
    }

    private void disconnectAudioDevices(int profile, BluetoothProfile proxy) {
        disconnectProxy = proxy;
        try {
            for (BluetoothDevice connected : proxy.getConnectedDevices()) {
                Method disconnect = proxy.getClass().getMethod("disconnect", BluetoothDevice.class);
                Object accepted = disconnect.invoke(proxy, connected);
                if (accepted instanceof Boolean && !((Boolean) accepted)) {
                    finishAudioDisconnect("系统拒绝了蓝牙音频设备断开请求");
                    return;
                }
            }
            closeAudioProxy();
            requestNextAudioProfile();
        } catch (SecurityException e) {
            finishAudioDisconnect("缺少附近设备权限，无法断开蓝牙音频设备");
        } catch (Exception e) {
            finishAudioDisconnect("当前系统不允许自动断开蓝牙音频设备");
        }
    }

    private void finishAudioDisconnect(String error) {
        if (!disconnecting) return;
        StartCoordinator.ResultCallback result = disconnectCallback;
        cancelAudioDisconnect();
        if (error == null) result.onSuccess(); else result.onError(error);
    }

    private void closeAudioProxy() {
        if (adapter != null && disconnectProxy != null) {
            adapter.closeProfileProxy(disconnectProfile, disconnectProxy);
        }
        disconnectProxy = null;
    }

    private void cancelAudioDisconnect() {
        disconnecting = false;
        closeAudioProxy();
        disconnectCallback = null;
    }

    @Override public void connect(String address, StartCoordinator.ResultCallback callback) {
        close();
        this.callback = callback;
        done = false;
        startedAt = SystemClock.elapsedRealtime();
        try {
            if (adapter == null) { finishError("本机不支持蓝牙"); return; }
            device = null;
            for (BluetoothDevice bonded : adapter.getBondedDevices()) {
                if (bonded.getAddress().equals(address)) { device = bonded; break; }
            }
            if (device == null) { finishError("所选音箱已取消配对，请重新选择"); return; }
            boolean accepted = adapter.getProfileProxy(context, new BluetoothProfile.ServiceListener() {
                @Override public void onServiceConnected(int profile, BluetoothProfile proxy) {
                    if (done) { adapter.closeProfileProxy(BluetoothProfile.A2DP, proxy); return; }
                    a2dp = proxy;
                    if (isConnected()) { finishSuccess(); return; }
                    if (isConnecting()) { pollConnection(); return; }
                    requestConnect();
                }
                @Override public void onServiceDisconnected(int profile) {
                    finishError("蓝牙音频服务已断开");
                }
            }, BluetoothProfile.A2DP);
            String profileProxyError = profileProxyError(accepted);
            if (profileProxyError != null) finishError(profileProxyError);
        } catch (SecurityException e) {
            finishError("缺少附近设备权限");
        } catch (RuntimeException e) {
            finishError("蓝牙连接失败：" + e.getClass().getSimpleName());
        }
    }

    static String profileProxyError(boolean accepted) {
        return accepted ? null : "无法连接系统蓝牙音频服务";
    }

    static boolean isConnectionInProgress(int connectionState) {
        return connectionState == BluetoothProfile.STATE_CONNECTING;
    }

    private void requestConnect() {
        try {
            Method connect = a2dp.getClass().getMethod("connect", BluetoothDevice.class);
            Object accepted = connect.invoke(a2dp, device);
            if (accepted instanceof Boolean && !((Boolean) accepted)) {
                if (isConnecting()) pollConnection();
                else finishError("系统拒绝了音箱连接请求");
                return;
            }
            pollConnection();
        } catch (Exception e) {
            finishError("当前系统不允许自动连接，请在系统蓝牙设置中连接该音箱");
        }
    }

    private void pollConnection() {
        if (done) return;
        if (isConnected()) { finishSuccess(); return; }
        if (SystemClock.elapsedRealtime() - startedAt >= TIMEOUT_MS) {
            finishError("连接音箱超时，请确认音箱已开机并处于可连接状态");
            return;
        }
        handler.postDelayed(this::pollConnection, 500);
    }

    private boolean isConnected() {
        try {
            return a2dp != null && device != null
                    && a2dp.getConnectionState(device) == BluetoothProfile.STATE_CONNECTED;
        } catch (SecurityException e) {
            return false;
        }
    }

    private boolean isConnecting() {
        try {
            return a2dp != null && device != null
                    && isConnectionInProgress(a2dp.getConnectionState(device));
        } catch (SecurityException e) {
            return false;
        }
    }

    private void finishSuccess() {
        if (done) return;
        StartCoordinator.ResultCallback result = callback;
        cleanup();
        result.onSuccess();
    }

    private void finishError(String message) {
        if (done) return;
        StartCoordinator.ResultCallback result = callback;
        cleanup();
        result.onError(message);
    }

    private void cleanup() {
        done = true;
        handler.removeCallbacksAndMessages(null);
        if (adapter != null && a2dp != null) adapter.closeProfileProxy(BluetoothProfile.A2DP, a2dp);
        a2dp = null;
        device = null;
        callback = null;
    }

    public void close() {
        cleanup();
        cancelAudioDisconnect();
    }
}
