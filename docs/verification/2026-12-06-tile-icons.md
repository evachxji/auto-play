# 控制中心磁贴图标真机验证（2026-12-06）

## 范围

验证音乐播放与电视/投影两个自定义磁贴的最新矢量图标，不包含磁贴点击后的 QQ 音乐播放或央视频投屏流程。

## 构建与安装

- 设备：vivo V2458A，Android 16 / API 36（指定 USB 真机，序列号脱敏）。
- 命令：`gradle clean testDebugUnitTest assembleRelease assembleDebug`。
- 结果：17 个测试套件，74 个测试，0 失败、0 错误、0 跳过；debug 与 release APK 均构建成功。
- APK：`app/build/outputs/apk/debug/app-debug.apk`，SHA256 `D1A0F1E9BD3FB892043DB1F1018A63ABEF706FF6C1EB62464CE340CF7BFB7F38`。
- release APK：`app/build/outputs/apk/release/app-release.apk`，SHA256 `B47215FA50417D3AFA8BE9FC725A846E8A9952F905DD3BF42B7E64B84FC01FBD`；APK Signature Scheme v2 验证通过。
- 安装：`Install-VivoApk.ps1` 自动确认「继续安装」，ADB 返回 `Success`；`pm path` 与 `lastUpdateTime=2026-12-06 15:26:25` 复核通过。

## 真机结果

- 音乐磁贴「X 收藏」显示参考图样式的双音符与 `AUTO`；竖线上下连接处无凸出。
- 投影磁贴「CCTV-13」显示电视与 `AUTO`，两者间距正常。
- 两个磁贴均由系统渲染为圆角透明玻璃背景。
- 根据系统磁贴同屏对比再次放大电视与双音符主图案，`AUTO` 大小不变，底部间距保留。
- 已核对完整控制中心截图及局部放大截图。

证据（本地忽略目录）：

- `verification/real-2026-12-06/control-center.png`
- `verification/real-2026-12-06/control-center-tiles-crop.png`
- `verification/real-2026-12-06/control-center.xml`
- `verification/real-2026-12-06/system-vs-auto-tiles.png`

## 未验证

- 磁贴点击后的音乐播放与电视投屏流程。
- release 包安装。
