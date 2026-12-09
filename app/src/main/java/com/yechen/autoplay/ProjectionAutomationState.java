package com.yechen.autoplay;

public final class ProjectionAutomationState {
    public static final int POWER_ON = 0;
    public static final int POWER_CONFIRM = 1;
    public static final int ENTER_TV = 2;
    public static final int SELECT_CCTV = 3;
    public static final int OPEN_CHANNELS = 4;
    public static final int SELECT_CHANNEL = 5;
    public static final int OPEN_CAST = 6;
    public static final int SELECT_DEVICE = 7;
    public static final int CAST_CONFIRM = 8;
    public static final int SHORTCUT_HOME = 9;
    public static final int SHORTCUT_CLICK = 10;

    private final boolean projector;
    private final TvChannel channel;
    private final boolean shortcut;
    private int step;

    private ProjectionAutomationState(boolean projector, TvChannel channel, int step,
            boolean shortcut) {
        this.projector = projector;
        this.channel = channel;
        this.step = step;
        this.shortcut = shortcut;
    }

    public static ProjectionAutomationState powerOn() {
        return new ProjectionAutomationState(true, null, POWER_ON, false);
    }

    public static ProjectionAutomationState cast(TvChannel channel) {
        return new ProjectionAutomationState(false, channel, ENTER_TV, false);
    }

    public static ProjectionAutomationState shortcutCast(TvChannel channel) {
        return new ProjectionAutomationState(false, channel, SHORTCUT_HOME, true);
    }

    public static boolean shouldOpenProjectorCard(boolean cardVisible, boolean powerActionVisible) {
        return cardVisible && !powerActionVisible;
    }

    public static boolean shouldLeaveProjectorManagement(boolean managementTitle,
            boolean boundDevices, boolean powerOffVisible) {
        return managementTitle && boundDevices && !powerOffVisible;
    }

    public int step() { return step; }
    public boolean isProjector() { return projector; }
    public boolean isShortcut() { return shortcut; }
    public TvChannel channel() { return channel; }
    String progressMessage() {
        if (projector) return null;
        if (shortcut) {
            if (step == SHORTCUT_HOME || step == SHORTCUT_CLICK) {
                return "（4/8）正在使用已保存的央视频一键投屏入口";
            }
            if (step == CAST_CONFIRM) {
                return "（7/8）正在连接投影设备「" + ProjectionPlayer.DEFAULT_PROJECTOR_NAME + "」";
            }
            return null;
        }
        if (step == ENTER_TV) return "（4/8）央视频已打开，正在进入「电视」直播页";
        if (step == SELECT_CCTV || step == OPEN_CHANNELS || step == SELECT_CHANNEL) {
            return "（5/8）正在展开频道列表并选择「" + channel.label() + "」";
        }
        if (step == OPEN_CAST) {
            return "（6/8）已选择「" + channel.label() + "」，正在打开投屏入口";
        }
        if (step == SELECT_DEVICE || step == CAST_CONFIRM) {
            return "（7/8）正在连接投影设备「" + ProjectionPlayer.DEFAULT_PROJECTOR_NAME + "」";
        }
        return null;
    }

    public void advance() {
        step = step == SHORTCUT_CLICK ? CAST_CONFIRM : step + 1;
    }
    public boolean isAlreadyOn(boolean connected, boolean powerOffVisible) {
        return projector && connected && powerOffVisible;
    }
    public long timeoutMs() { return projector ? 30_000 : 120_000; }
    public String expectedPackage() {
        return projector ? "com.xgimi.zhushou" : "com.cctv.yangshipin.app.androidp";
    }
}
