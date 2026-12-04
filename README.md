# 自动播放

一款原生 Android 小应用：连接已配对的蓝牙音箱，打开 QQ 音乐，并通过无障碍服务播放「我的收藏」「每日30首」或「随便听听」。

## 构建与安装

环境：JDK 17、Gradle 8.8、Android SDK 36。

```powershell
Set-Location D:\Document\code-aiuto-play
gradle clean testDebugUnitTest assembleDebug
adb install -r appuild\outputspk\debugpp-debug.apk
```

## 首次配置

1. 点击主页的音箱名称，允许「附近设备」权限并选择已配对设备；点击播放来源名称即可切换来源。
2. 查看主页的无障碍状态。未授权时点击「电脑授权」，在弹窗中一键复制授权命令。
3. vivo 首次询问「自动播放想要打开 QQ 音乐」时选择「始终打开」。
4. 点击「开始播放」。蓝牙关闭时，系统会请求用户允许开启。

配置保存在 SharedPreferences 中，强制停止应用后仍会保留。

## 自动恢复无障碍权限

参考 [GKD](https://github.com/gkd-kit/gkd) 的实现，应用声明 `WRITE_SECURE_SETTINGS`，获得授权后会在重新进入应用时写回自身的无障碍组件。已有服务（包括 GKD）会保留，不会覆盖。

手机连接电脑并开启 USB 调试后，执行一次：

```powershell
adb shell pm grant com.yechen.autoplay android.permission.WRITE_SECURE_SETTINGS
```

然后强制停止并重新打开应用。可用以下命令检查：

```powershell
adb shell settings get secure enabled_accessibility_services
adb shell dumpsys package com.yechen.autoplay | Select-String WRITE_SECURE_SETTINGS
```

该授权用于自动恢复，不代表可以绕过系统限制。卸载、撤销权限、系统安全策略或厂商省电限制仍可能停用服务；遇到这些情况需要重新授权。重启手机后的恢复情况需单独验证。

## 播放控制与广告

- 我的收藏：`我的` → `收藏` → `全部播放`。
- 每日30首：主界面选择 `首页`；刷歌页选择 `推荐`，再进入 `每日30首` → `全部播放`。
- 随便听听：`首页` → `刷歌`，暂停时点击 `播放`。
- 仅点击 `isVisibleToUser()` 的节点；「收藏」优先匹配文字，避免误点底部红心。
- 开屏广告或其他未识别页面只等待，不点击「跳过」「关闭」或通用「播放」，也不自动按返回键。GKD 可以照常执行自己的跳广告规则。
- 页面操作最多等待 30 秒；最终通过 `AudioManager.isMusicActive()` 检查播放状态。

QQ 页面文案或结构变化可能导致自动化失效。音频处于播放状态不是来源正确性的充分证明，验收时还需核对 QQ 当前页面和 `dumpsys media_session`。

## 验证

```powershell
gradle testDebugUnitTest
adb shell dumpsys media_session
adb shell run-as com.yechen.autoplay cat shared_prefs/auto_play.xml
```

真机验收记录见 `docs/verification/2026-12-04.md`。`verification/` 中的截图和 UI 转储仅用于本地诊断，不提交到仓库。
