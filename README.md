# 自动播放（Auto Play）

一款原生 Android 小应用：连接已配对的蓝牙音箱播放 QQ 音乐，也可唤醒 Z7X、断开手机占用的蓝牙音频，再用央视频投屏或让 Z7X 上的 WebTvLive 直接播放指定 CCTV 频道。

[下载 v2.1 APK](https://github.com/evachxji/auto-play/releases/download/v2.1/auto-play-v2.1.apk) · [查看 Releases](https://github.com/evachxji/auto-play/releases)

## 界面

| 音箱播放 | 电视/投影 |
| --- | --- |
| <img src="docs/images/speaker-tab.png" alt="音箱播放标签页" width="360"> | <img src="docs/images/projection-tab.png" alt="电视和投影标签页" width="360"> |

## 功能

- 连接已配对的蓝牙音箱，支持「我的收藏」「每日 30 首」「随便听听」3 种来源。
- 点击主页的音箱或来源名称即可切换选择，配置保存在本地。
- 保存设备名称和地址快照；关闭蓝牙后仍显示设备名称，并可离线切换设备。
- 点击「开始播放」后，自动确认本应用发起的蓝牙开启弹窗，再连接所选设备。
- 电视页支持 CCTV-1 至 CCTV-17（含 CCTV-5+）共 18 个频道；央视频通过手机无障碍操作并投屏，WebTvLive 则由 Z7X 接收局域网指令并播放。
- 音箱和电视/投影均支持最多 8 个用户自定义控制中心磁贴，分别保存播放来源、投影应用和频道配置。
- 通过 ADB 授权后可自动恢复本应用的无障碍服务，并保留系统已有的其他服务。
- 执行期间在中下方显示分步提示；跨应用时使用不拦截触摸的无障碍临时浮层，不产生系统通知。
- QQ 音乐出现未识别页面或开屏广告时只等待，不主动点击「跳过」「关闭」等按钮。

## 环境要求

- Android 8.0（API 26）及以上。
- 已在系统设置中配对蓝牙音箱。
- 已安装并登录 QQ 音乐。
- 已在 vivo V2458A（Android 16 / API 36）和 QQ 音乐 20.5.5.8 上完成真机验证。

> QQ 音乐页面文案或结构变化可能影响自动化，其他系统版本和机型需要单独验证。

## 安装

下载 Release 中的 `auto-play-v2.1.apk` 并安装，也可以通过 ADB 安装：

```powershell
adb install -r auto-play-v2.1.apk
```

v2.1 附件由 `assembleRelease` 生成，使用独立 release keystore 签名。旧 debug 版与 release 版证书不同，已安装旧版的用户需要先卸载再安装；卸载会清除本应用配置。

## 首次使用

1. 打开应用，允许「附近设备」权限。
2. 点击主页的音箱名称，选择已配对设备；点击播放来源名称，选择播放内容。
3. 按下一节完成无障碍授权。
4. 点击「开始播放」。蓝牙关闭时，应用会自动确认由自己发起的系统开启弹窗。
5. vivo 首次询问「自动播放想要打开 QQ 音乐」时，选择「始终打开」。

设备列表会在蓝牙开启或返回主页时刷新。关闭蓝牙不会清空设备名称和已保存的选择。

## Z7X / WebTvLive 看电视

1. 在 Z7X 上安装并打开 WebTvLive，进入「系统设置 → 局域网控制」查看配对令牌。
2. 手机和 Z7X 连接同一网络，在 auto-play 电视页选择「WebTvLive」，填写 Z7X 局域网 IP 和六位配对码；选择「央视频」不需要配对。
3. 选择频道并点击「开机并播放」。流程依次为极米开机、断开手机蓝牙音频、等待 WebTvLive 就绪、播放并确认真实 `playing` 状态。
4. 运行时不依赖 ADB；ADB 仅用于安装、调试和验收。首次安装后需至少打开一次 WebTvLive，开机控制服务由系统广播恢复。

## 无障碍授权

应用使用自己的 `QQMusicAccessibilityService`，负责：

- 仅自动确认标题为「自动播放请求开启蓝牙」且包含「允许」的系统弹窗。
- 在 QQ 音乐中按可见节点的文字或 content description 定位按钮。
- 根据节点当前位置执行点击，不使用固定屏幕坐标，也不使用 OCR 或图像识别。

### 自动恢复授权

手机连接电脑并开启 USB 调试后，执行一次：

```powershell
adb shell pm grant com.yechen.autoplay android.permission.WRITE_SECURE_SETTINGS
```

重新打开应用后，应用会写回自身的无障碍组件，同时保留系统中已有的其他服务。主页底部会显示「无障碍已授权」；未授权时可点击「电脑授权」复制上述命令。

检查授权状态：

```powershell
adb shell settings get secure enabled_accessibility_services
adb shell dumpsys package com.yechen.autoplay | Select-String WRITE_SECURE_SETTINGS
```

卸载、撤销权限、系统安全策略或厂商省电限制仍可能停用服务。重启手机后的恢复情况需要按机型验证。

## 快捷设置磁贴

点击主页右上角的磁贴按钮，保存方案后按系统提示添加到控制中心：

| 磁贴 | 保存内容 | 数量 |
| --- | --- | --- |
| 音箱 | 自定义名称、音箱地址和播放来源 | 最多 8 个 |
| 电视/投影 | 自定义名称、投影应用和直播频道 | 最多 8 个 |

磁贴只发送自动启动请求，权限检查、蓝牙连接、播放和投屏仍由主页统一协调。首次使用前需完成对应配置。

## Release 签名

在项目根目录生成独立密钥库（命令会交互式询问密码，不要把密码写进脚本）：

```powershell
keytool -genkeypair -v -storetype JKS -keystore release.keystore -alias auto-play -keyalg RSA -keysize 2048 -validity 10000
```

在根目录创建 `keystore.properties`：

```properties
storeFile=release.keystore
storePassword=你的密钥库密码
keyAlias=auto-play
keyPassword=你的密钥密码
```

`keystore.properties` 和 `release.keystore` 均已加入 `.gitignore`。请立即备份这两个文件，并单独妥善保存密码；丢失后将无法发布可覆盖升级的版本。

## 构建与测试

环境：JDK 17、Gradle 8.8、Android SDK 36。

```powershell
gradle clean testDebugUnitTest assembleRelease
adb install --no-streaming -r app/build/outputs/apk/release/app-release.apk
```

验证 release 签名（将 Build Tools 版本换成本机已安装版本）：

```powershell
$tools = "$env:LOCALAPPDATA\Android\Sdk\build-tools\37.0.0"
& "$tools\apksigner.bat" verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
& "$tools\aapt.exe" dump xmltree app/build/outputs/apk/release/app-release.apk AndroidManifest.xml | Select-String debuggable
```

签名输出应显示 `Verifies` 和 `CN=auto-play`，不应出现 `CN=Android Debug`；第二条命令不应有输出。

仅运行单元测试：

```powershell
gradle testDebugUnitTest
```

真机诊断：

```powershell
adb shell dumpsys media_session
adb shell dumpsys audio | Select-String mBluetoothName
```

发布前需完成干净构建、全部单元测试和真机冒烟。详细记录见 [真机验证文档](docs/verification/2026-12-09-progress-toast.md)。

## 项目结构

```text
app/src/main/java/com/yechen/autoplay/
├── MainActivity.java                  # 主页、设备选择、权限与启动流程
├── BluetoothConnector.java            # A2DP 连接与超时处理
├── DeviceCache.java                   # 蓝牙设备名称快照
├── StartCoordinator.java              # 串行连接蓝牙并启动播放
├── QQMusicAccessibilityService.java   # 蓝牙弹窗确认与 QQ 页面自动化
├── AutomationState.java               # 播放来源的页面状态机
├── ProjectionStartCoordinator.java    # 投影启动协调
├── WebTvLiveClient.java               # Z7X 局域网播放与真实状态确认
├── SpeakerTileService.java            # 音箱自定义磁贴
├── ProjectionTileService.java         # 投影自定义磁贴
└── TileSlotAllocator.java             # 磁贴槽位分配
```

## 隐私与安全边界

- `INTERNET` 仅用于手机与所配置 Z7X 地址之间的 WebTvLive 局域网控制，不提供云端账号或上传服务。
- 设备、播放配置和 WebTvLive 配对令牌仅保存在本机 `SharedPreferences` 中；令牌不写入日志。
- 局域网控制使用 HTTP，只应在可信家庭网络中使用，不应把控制端口暴露到公网。
- 只点击用户可见的节点；「收藏」优先匹配文字，避免误点底部红心。
- 最终播放动作要求当前页面具有所选来源的标记，避免在其他页面误点通用按钮。
- `AudioManager.isMusicActive()` 只能证明存在音频播放，不能单独证明来源正确；真机验收还需核对 QQ 页面和媒体会话。

## 已知限制

- 自动化依赖 QQ 音乐当前页面结构，不保证适配所有版本。
- 无法保证识别所有广告样式；未知页面的策略是等待，而不是猜测点击。
- 音箱已取消配对、关机或不在附近时，会显示真实错误，不会把打开页面冒充播放成功。
- 旧 debug 版与 release 版签名不同，不能覆盖升级；需先卸载旧版，且卸载会清除应用配置。
