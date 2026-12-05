# AGENTS.md

## 项目概述

这是一个原生 Java + Android Views 项目，用于连接蓝牙音箱并自动播放 QQ 音乐。不要引入 Compose、React Native 或大型依赖来解决局部问题。

- 包名：`com.yechen.autoplay`
- 最低版本：Android 8.0 / API 26
- 目标版本：API 36
- 构建：JDK 17、Gradle 8.8、AGP 8.6.1
- 主分支：`main`
- GitHub：`https://github.com/evachxji/auto-play`

## 工作原则

1. 编码前明确假设和验收标准；有歧义时不要隐藏假设。
2. 保持最小实现，只修改与当前需求直接相关的代码。
3. 新功能和 Bug 修复先写失败测试，再做最小实现，最后运行全量测试。
4. 不要推倒重来，不要把历史真机结果当成当前代码已经通过。
5. 不要提交 `local.properties`、`.gradle/`、构建产物、截图、UI 转储或本地密钥。
6. 未经用户明确要求，不要推送、改写历史、强制推送或删除分支。
7. release 签名必须从已忽略的 `keystore.properties` 读取；不要提交 `release.keystore`、密码或 CI 密钥明文。

## 常用命令

所有本机命令使用 PowerShell：

```powershell
Set-Location D:\Document\code-ai\auto-play
gradle clean testDebugUnitTest assembleRelease
adb devices -l
adb install --no-streaming -r app/build/outputs/apk/release/app-release.apk
adb shell am start -W -n com.yechen.autoplay/.MainActivity
```

真机检查：

```powershell
adb shell dumpsys media_session
adb shell dumpsys audio | Select-String mBluetoothName
adb shell settings get secure enabled_accessibility_services
```

## 核心流程

### 启动协调

`MainActivity` 负责权限和界面，`StartCoordinator` 强制串行执行：

1. 校验已保存的设备地址。
2. 确保本应用无障碍服务可用。
3. 请求附近设备权限。
4. 蓝牙关闭时启动系统授权弹窗。
5. 连接所选 A2DP 设备。
6. 启动 QQ 音乐并交给无障碍服务播放。

失败必须显示真实错误，不能把打开页面当成播放成功。运行期间禁止重复启动。

### 蓝牙设备快照

`ConfigStore` 和 `DeviceCache` 保存「地址 + 名称」快照：

- 只有蓝牙开启且具备权限时才用当前配对列表替换快照。
- 蓝牙关闭、权限缺失或读取失败时保留旧快照。
- 离线时仍显示名称并允许切换选择。
- 开始播放始终使用保存的 MAC 地址匹配当前配对设备。
- 刷新设备列表时不要清空播放来源或当前选择。

### 自动开启蓝牙

`BluetoothEnablePrompt` 和 `QQMusicAccessibilityService` 只允许自动确认：

- 包名为 `com.android.settings`。
- 标题严格等于「自动播放请求开启蓝牙」。
- 可见按钮严格等于「允许」。

不得扩大到其他应用、其他系统弹窗或通用「开启」「确定」按钮。不要为了提高成功率而放宽这些条件。

### QQ 音乐自动化

`AutomationState` 定义页面顺序：

- 我的收藏：`我的` → `收藏` → `全部播放`。
- 每日 30 首：`首页`（刷歌页为 `推荐`）→ `每日30首` → `全部播放`。
- 随便听听：`首页` → `刷歌` → 必要时点击 `播放`。

必须保留以下约束：

- 优先匹配节点文字，再按规则匹配 content description。
- 只操作 `isVisibleToUser()` 的节点。
- 「收藏」必须匹配文字，避免误点底部红心。
- 坐标只能由节点当前边界实时计算，禁止写死生产坐标；不使用 OCR 或截图识别。
- 详情页下方可能残留主界面节点，不要删除详情页判断和返回逻辑。
- 最终播放按钮必须配合来源页面标记，不能在其他页面点击通用「全部播放」。
- 广告和未知页面只等待；不要点击「跳过」「关闭」，也不要盲目返回。
- `AudioManager.isMusicActive()` 不是来源正确性的充分证明。

## 无障碍与 GKD

本应用使用独立组件：

```text
com.yechen.autoplay/.QQMusicAccessibilityService
```

不要借用、启停、覆盖或修改 GKD 的服务和规则。恢复授权时必须保留系统已有的无障碍服务列表。`AccessibilityServiceList` 的相关测试不能删除或弱化。

永久恢复使用：

```powershell
adb shell pm grant com.yechen.autoplay android.permission.WRITE_SECURE_SETTINGS
```

这只是用户显式执行的 ADB 授权，不要声称可以绕过 Android 系统安全限制。

## 快捷设置磁贴

3 个磁贴继承 `AutoPlayTileService`，分别选择收藏、每日 30 首和随机来源。磁贴只保存来源并发送 `AutoStartRequest.ACTION`；真正的权限、蓝牙和播放流程仍由 `MainActivity` 统一处理。

不要复制一套启动逻辑到 `TileService`。Activity 重建时不能重复自动播放，相关行为由 `AutoStartRequestTest` 覆盖。

## 验证要求

提交或发布前：

1. 运行 `gradle clean testDebugUnitTest assembleRelease`，确认构建成功且测试 0 失败。
2. 安装最终 APK，至少验证主页显示、设备选择和一种播放来源。
3. 涉及蓝牙时验证：关闭蓝牙 → 开始 → 自动确认 → 连接所选设备。
4. 涉及 QQ 自动化时核对页面、日志和 `dumpsys media_session`。
5. 未执行的真机项目必须明确标注「未验证」。
6. 公开推送前扫描当前文件和全部 Git 历史中的凭据、密钥和个人敏感信息。

真机记录写入 `docs/verification/`，本地截图和转储放在已忽略的 `verification/`。
