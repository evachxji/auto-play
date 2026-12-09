# WebTvLive / 央视频真实设备回归记录

## 2026-12-09：当前工作树（中国标准时间）

### 构建与安装

| 项目 | 本轮验证 | 安装结果 |
| --- | --- | --- |
| auto-play | `clean testDebugUnitTest assembleRelease` 成功；79 个测试，0 失败、0 错误 | vivo USB 手机同签名覆盖安装成功；系统安装界面手动点击「继续安装」 |
| WebTvLive | `scripts/verify.sh` 成功；Gecko 与 WebView 各 59 个单测，0 失败；双内核 Lint 无新增问题，Debug 构建及签名门禁通过 | Gecko ARM32 Debug 和仪器测试包仅安装在 Z7X；未装到手机 |

- auto-play Release SHA-256：`9B1D4DD26F56FD457E7A99DC0E047BDAEE761875A210ACE13E5B6C67BDF9C06C`。
- WebTvLive Gecko ARM32 Debug SHA-256：`AA6243A0FC883B944ABCCE7A709B79CEBD50D0E64ACD1EBE77E91DBA45A08C55`。
- Z7X 全套仪器测试 4 个中有 1 个失败：`RemoteControlKeepAliveJobTest` 固定断言任务 `7001` 已排期，而生产调度在 `7001` / `7002` 之间交替。该测试单独重跑通过；全套不能记为通过，单独重跑也不能证明真实关机后服务恢复。

### 真机结果

| 验收项 | 结果 |
| --- | --- |
| 应用选项与配对 | 实机可选「央视频」或「WebTvLive」；央视频不弹配对窗，WebTvLive 显示 IP、六位配对码和灰字原理说明。六位码保存成功；Z7X 在线时，未认证的健康检查返回 401，正确配对返回 200。 |
| 极米独立唤醒 | 第一次从极米 App 点击「开机」后，Z7X 的 ADB 从 `offline` 恢复至 `device`，可安装 APK。之后用极米 App 明确执行关机，系统先变为 `Asleep` / `Display Power: state=OFF`，再离线。关机等待 75 秒后，auto-play 唤醒未能稳定恢复；极米 App 手动复试也未恢复。未证明可重复唤醒。 |
| auto-play → CCTV-13 | 日志确认触发开机并进入 WebTvLive 等待；一轮就绪超时，另一轮曾有一次健康响应，随后的播放请求连接超时。没有取得 `playing / cctv13`，不能算播放成功。 |
| 投影磁贴 / 重复启动 / 取消 | 已有的 CCTV-13 磁贴可触发正确频道；投影等待时开始按钮不可重复触发。点击取消显示「已取消自动播放」且恢复按钮；该轮后台之后仍记录一次播放请求尝试（连接超时）。取消界面已验证，不能认为已阻止所有后续请求。 |
| 手机 A2DP | 手机真机连上配对音箱；发起投影后 `dumpsys audio` 中 `mBluetoothName` 由已连接变为 `null`。未验证 Z7X 接手音箱或实听。 |
| QQ 音乐 | 「每日30首」进入 Daily 30 详情但未点成「全部播放」；「随便听听」进入刷歌并点击「播放」，仍未达到成功条件。两轮都超时，QQ 音乐媒体会话保持 `NONE`。 |

未验证：关机后 WebTvLive 服务可靠恢复、连续两次完整冷启动、CCTV-6 热切换、自动返回主页后的实际画面与声音、央视频实际 DLNA 投屏。截图和 UI 转储均留在被忽略的目录。

收尾：极米 App 已执行关机，记录到投影 `Asleep`、显示 `OFF`，之后持续 ADB 离线；手机已息屏，ADB 显示 `SCREEN_STATE_OFF`。

### 2026-12-09：用户复测补充

用户随后确认 WebTvLive 路线实际走通。未记录本次成功的频道、冷启动条件或播放日志，所以不据此标记重复冷启动、热切台、扬声器接手或央视频 DLNA 已验证。

## 2026-12-08：历史结果（不作为当前构建验收）

Z7X 已在线时，旧构建曾取得健康检查 HTTP 200，并确认冷启动 `playing / cctv13`、运行中换台 `playing / cctv6`；旧构建不能替代 2026-12-09 的复测。Android 9 的 `InputStream.readNBytes()` 兼容问题已在旧构建更换为循环读取。当日早期记录的 APK 及测试数量不再代表当前构建。
