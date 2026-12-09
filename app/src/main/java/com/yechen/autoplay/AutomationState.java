package com.yechen.autoplay;

public final class AutomationState {
    private final PlaybackSource source;
    private final String[] targets;
    private int step;

    public AutomationState(PlaybackSource source) {
        this.source = source;
        if (source == PlaybackSource.FAVORITES) targets = new String[]{"我的", "收藏", "全部播放"};
        else if (source == PlaybackSource.DAILY_30) targets = new String[]{"首页", "每日30首", "全部播放"};
        else targets = new String[]{"首页", "刷歌", "播放"};
    }

    public String nextTarget() {
        return step < targets.length ? targets[step] : null;
    }

    public String nextClickableTarget(boolean recommendTabVisible) {
        String target = nextTarget();
        return recommendTabVisible && "首页".equals(target) ? "推荐" : target;
    }

    public boolean shouldNavigateBack(boolean mainPageVisible, boolean detailPageVisible) {
        return detailPageVisible && !mainPageVisible;
    }

    public boolean isKnownPlayerPage(boolean backVisible, boolean previousVisible, boolean nextVisible) {
        return backVisible && previousVisible && nextVisible;
    }

    public boolean isKnownDetailPage(boolean playAllVisible, boolean backVisible,
            boolean previousVisible, boolean nextVisible) {
        return playAllVisible || isKnownPlayerPage(backVisible, previousVisible, nextVisible);
    }

    public String sourcePageMarker() {
        if (source == PlaybackSource.FAVORITES) return "我的收藏";
        if (source == PlaybackSource.DAILY_30) return "每日30首";
        return "刷歌";
    }

    public boolean isSourcePageVisible(String target, boolean markerVisible) {
        if ("全部播放".equals(target) && source != PlaybackSource.RADIO) return markerVisible;
        if (source == PlaybackSource.RADIO && "播放".equals(target)) return markerVisible;
        return true;
    }

    public boolean requiresTextFor(String target) {
        return "收藏".equals(target);
    }

    public boolean prefersNodeClick(String target) {
        return "首页".equals(target) || "我的".equals(target) || "刷歌".equals(target);
    }

    String progressMessage() {
        String target = nextTarget();
        if ("我的".equals(target)) return "（3/6）QQ 音乐已打开，正在进入「我的」";
        if ("首页".equals(target)) return "（3/6）QQ 音乐已打开，正在进入「首页」";
        if ("收藏".equals(target)) return "（4/6）正在打开《我的收藏》";
        if ("每日30首".equals(target)) return "（4/6）正在打开《每日30首》";
        if ("刷歌".equals(target)) return "（4/6）正在进入「刷歌」";
        if ("全部播放".equals(target)) {
            return "（5/6）已进入《" + source.label() + "》，正在点击「全部播放」";
        }
        if ("播放".equals(target)) return "（5/6）已进入「刷歌」，正在点击「播放」";
        return null;
    }

    public void advance() { step++; }
}
