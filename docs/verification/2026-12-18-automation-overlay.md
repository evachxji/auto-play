# 自动化悬浮步骤与彩色轮廓验证

## 范围

- 使用无障碍服务自有的 `TYPE_ACCESSIBILITY_OVERLAY`，不增加系统悬浮窗权限。
- 顶部深色胶囊只显示当前步骤；胶囊外框与全屏轮廓共享彩色渐变和动画相位，同步出现、流动、消失；两者均不可聚焦、不可触摸。
- 成功完成后显示「任务完成~」，停留 2 秒，再由胶囊平滑收缩淡出、屏幕轮廓同步淡出；失败和取消仍立即移除。
- 删除自动化成功、失败和取消时的底部系统 Toast；权限、配置和磁贴提示保持不变。
- 未修改蓝牙连接、页面识别、坐标、点击、返回、投屏或播放状态机逻辑。

## 构建与安装

- `gradle clean testDebugUnitTest assembleRelease assembleDebug`：成功。
- 测试 XML 汇总：106 tests / 0 failures / 0 errors。
- 真机：vivo V2458A，USB 连接，未使用模拟器。
- 手机原有版本为 release 签名 2.1 / versionCode 3；本次仅因覆盖安装临时使用 versionCode 4，未修改仓库版本配置。
- release 同签名覆盖安装：`Success`；未卸载应用、未清除配置。

## 真机结果

在音箱「随便听听」流程中验证：

- 胶囊正常显示「首页」「推荐」等实际步骤；日志顺序为 `start radio` → `clicked 推荐` → `clicked 刷歌` → `playback active for radio`。
- 彩色轮廓覆盖屏幕四周，连续截图可见渐变位置变化；步骤文字始终可读。
- 播放确认结束后，胶囊和彩色轮廓均移除，底部不再出现自动化结果 Toast。
- 本地证据（已忽略目录）：`verification/overlay-2026-12-18/edge-2.png`、`edge-3.png`（运行中）及 `edge-5.png`、`edge-8.png`（结束后）。
- 胶囊彩色描边复核：`verification/overlay-2026-12-18/capsule-2.png`、`capsule-3.png`（不同动画相位）及 `capsule-5.png`（结束后无残留）。

按用户要求，本轮未启动电视/投影自动化；投影步骤文案由单元测试覆盖，真机投屏未验证。

后续新增的「任务完成~」、2 秒停留与收起动画按用户要求未做真机验证；由源码契约测试及完整构建覆盖，待手机重新连接后安装并由用户手动验收。
