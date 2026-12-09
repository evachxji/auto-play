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
