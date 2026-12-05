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

音箱与投影各提供一个用户自定义磁贴。音箱磁贴保存名称、设备地址和播放来源；投影磁贴保存名称和频道。磁贴只发送自动启动请求，真正的权限、蓝牙、播放与投屏流程仍由 `MainActivity` 统一处理。不再提供固定的 AP-收藏、AP-30首、AP-随机磁贴。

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

## 当前任务进度（2026-12-05 中断快照）

任务来源：「新增电视投影自动化标签页」。当前改动均未提交、未推送，最终验收尚未完成；后续只用真机 `10AF593AJ8002LC`，不要再用模拟器。

### 已实现

- 主页新增「音箱 / 电视/投影」两个标签页；原音箱流程保留在第一个标签页。
- 音箱设备、播放来源、投影设备、应用程序和直播频道均改为主题色弹窗列表选择。
- 投影页当前固定「极米投影仪 + 央视频」，频道目录共 30 项：27 个 CCTV/CGTN 免费频道及 3 个明确标注「限免」的剧场频道；重复节点文字用 occurrence 区分。
- `ProjectionStartCoordinator` 串行执行：极米开机/已开机检查 → 断开当前蓝牙音频 → 央视频选择频道 → TV 投屏 → 默认「我的Z7X 高亮版」。
- 央视频自动化使用真实节点：`电视`、`CCTV`、频道列表、直播容器、右上角 `icon_dlna_entry`，成功状态匹配「投屏中」或「投放中」。
- 极米使用 `CLEAR_TASK` 避免残留子页面；央视频不用 `CLEAR_TASK`，避免重建直播任务并进入画中画。
- 新增投影快捷设置磁贴及保存方案；磁贴只发送自动启动请求，启动仍由 `MainActivity` 统一处理。

### 已取得的真机证据

- 用户曾明确确认投影仪投屏成功；本地截图也出现 CCTV-6 和「投屏中/投放中」。这些只能证明当时流程成功，不能代替当前最终源码回归。
- `dumpsys audio` 在 11:27 记录原 A2DP 设备由连接变为 `null`，确认投屏流程断开已连接音箱。
- 一次带节点诊断的流程在 `dlna_state_text_view` 读到「投放中」后自动停止，证明成功判定路径可以工作。
- 本地截图和转储在已忽略的 `verification/real-2026-12-05/`。

### 当前源码与测试状态

- 在加入手势修复前，`gradle clean testDebugUnitTest assembleRelease` 已通过：56 个测试，0 失败、0 错误；当时 release SHA256 为 `07FEFC7E14D3C4A8E95FA8BE39A763D7C0D8D9069ED69D604EDBA6C14A95D8E7`。
- 随后新增 `ProjectionGestureContractTest`，已先观察到红灯，再让定向测试转绿；当前源码尚未重新执行全量测试和 release 构建，上述 release 产物已过期。
- 当前 `QQMusicAccessibilityService` 的直播容器处理为 `tapPlayerNode`：优先节点自身 `ACTION_CLICK`，不可点击时按实时边界手势兜底；这个最新改动尚未取得有效真机通过证据。
- 当前仍保留临时日志 `player tap bounds=...`，完成调试后必须删除。
- release 覆盖安装被 `INSTALL_FAILED_UPDATE_INCOMPATIBLE` 拒绝，因为手机保留 debug 签名版本；不要为安装 release 擅自卸载并清除配置。最终真机回归继续使用同签名 debug 包。

### 当前阻塞与下一步

1. 最近一次覆盖安装后，系统无障碍列表仍包含本应用和 GKD，`dumpsys accessibility` 也显示本应用 Bound，但未再观察到 `accessibility service connected` 日志；最后一次流程没有有效日志，不能判定通过。重绑本应用组件时已完整恢复 GKD 条目，未修改 GKD 规则。
2. 先恢复并确认本应用服务真实可用，再单独验证直播容器 `ACTION_CLICK`/手势能稳定显示 TV 控制层；随后核对选择默认投影和「投屏中/投放中」，不能只凭打开央视频判定成功。
3. 若继续修改，保持只操作可见节点、坐标来自当前节点边界，不扩大自动点击范围，也不改 QQ/GKD 既有逻辑。
4. 删除临时诊断日志，运行 `gradle clean testDebugUnitTest assembleRelease`，安装最新 debug 包做一次完整真机回归，再把最终结果写入 `docs/verification/`。
