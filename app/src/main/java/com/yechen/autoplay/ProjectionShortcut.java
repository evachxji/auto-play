package com.yechen.autoplay;

public final class ProjectionShortcut {
    private ProjectionShortcut() {}

    public static String encodeTarget(String channelId, String deviceName) {
        return channelId + "\n" + deviceName;
    }

    public static boolean matches(String savedTarget, TvChannel channel, String deviceName) {
        return summaryPrefix(channel) != null
                && encodeTarget(channel.id(), deviceName).equals(savedTarget);
    }

    public static boolean matchesAnySummary(Iterable<String> summaries, TvChannel channel) {
        String prefix = summaryPrefix(channel);
        if (prefix == null) return false;
        for (String summary : summaries) {
            if (summary != null && summary.replace(" ", "").startsWith(prefix)) return true;
        }
        return false;
    }

    public static boolean hasAnyChannelSummary(Iterable<String> summaries) {
        for (String summary : summaries) {
            if (summary == null) continue;
            String normalized = summary.replace(" ", "");
            if (normalized.matches("^(?:CCTV(?:\\d+\\+?|[48]K)-|CGTN[^-]*-).*$")) {
                return true;
            }
        }
        return false;
    }

    public static boolean canSwipeToFindIcon(int completedSwipes) {
        return completedSwipes < 4;
    }

    private static String summaryPrefix(TvChannel channel) {
        if (channel.occurrence() != 0 || channel.id().startsWith("cgtn_")
                || channel.id().startsWith("cctv_")) return null;
        String label = channel.label();
        int space = label.indexOf(' ');
        String code = space > 0 ? label.substring(0, space) : label;
        if (!code.startsWith("CCTV") && !"CGTN".equals(code)) return null;
        return code.replace("-", "") + "-";
    }
}
