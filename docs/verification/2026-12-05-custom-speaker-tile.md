# 2026-12-05 音箱自定义磁贴与 Tab 真机验证

## 环境与安装

- 设备：vivo V2458A / Android 16，序列号 `10AF593AJ8002LC`。
- 使用同签名 Debug 包覆盖安装，未卸载、未清除配置。
- vivo「外部来源应用」弹窗中已点击严格匹配文字「继续安装」，ADB 最终输出 `Performing Push Install` 和 `Success`。
- 安装包：`app/build/outputs/apk/debug/app-debug.apk`，165882 字节，SHA256 `B83CB38304D4B2E8554CEFD04CEDEDD1AC97F2DD3565D4B519FF94600D0E79A2`。

## 构建与测试

- `gradle clean testDebugUnitTest assembleRelease assembleDebug`：成功。
- 17 个测试套件，72 个测试，0 失败、0 错误、0 跳过。

## 已通过的真机项目

- 音箱页显示「应用程序 / QQ音乐」与「播放来源 / 我的收藏」两个独立入口；设备仍为「晨的AirPods」。
- 两个 Tab 的按钮下说明均已删除，页面中不再出现「蓝牙连接后自动打开 QQ 音乐」和「先开启蓝牙和默认极米投影，再投屏所选电视频道」。
- 音箱到电视/投影、电视/投影到音箱均截获动画中间帧：选中胶囊平滑换位，页面按相反方向滑动并淡入淡出；最终帧无重叠或残留页面。
- 音箱右上角添加按钮打开保存弹窗，预览包含「晨的AirPods · QQ音乐 · 我的收藏」。输入自定义名称 `AirPods Favorites` 后，系统弹出控制中心快捷方式授权；点击「允许」后出现「磁贴已添加到控制中心」。
- 控制中心真实显示 `AirPods Favorites`；原自定义投屏磁贴 `CCTV-13` 仍保留。
- 投屏页添加按钮仍能打开正确弹窗，预览为当前频道及「极米投影仪 · 央视频」；本轮未重新投屏。
- Manifest 中只注册 `SpeakerTileService`、`ProjectionTileService` 两个磁贴组件；旧 `FavoritesTileService`、`Daily30TileService`、`RadioTileService` 和旧基类已删除。
- vivo 会保留此前已加入控制中心的旧磁贴缓存，因此额外执行了三次 `adb shell cmd statusbar remove-tile`。复查控制中心，`AP-收藏`、`AP-30首`、`AP-随机` 数量为 0。
- 本应用和 GKD 的无障碍条目均仍保留。

## 磁贴点击链路

- 从控制中心真实点击 `AirPods Favorites`，保存方案读取为设备 `AC:97:38:EF:6D:0D`、来源 `favorites`。
- 蓝牙关闭时能进入自动开启流程；蓝牙已开启时再次点击，主页按钮进入「正在连接蓝牙音箱…」，证明点击已交给统一启动协调器。
- AirPods 当前未建立音频连接，`mBluetoothName=null`；连接结束后回到「开始播放」。QQ 音乐实际播放：**未验证**。

## 本地证据

截图和 UI 转储位于已忽略的 `verification/ui-custom-tiles/`，包括双向动画中间帧、两页最终帧、系统添加授权、添加成功 Toast 和控制中心清理后的截图。

未提交、未推送。
