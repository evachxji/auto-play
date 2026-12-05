package com.yechen.autoplay;

public final class TvChannel {
    private final String id;
    private final String label;
    private final String appLabel;
    private final int occurrence;

    public TvChannel(String id, String label) {
        this(id, label, label);
    }

    public TvChannel(String id, String label, String appLabel) {
        this(id, label, appLabel, 0);
    }

    public TvChannel(String id, String label, String appLabel, int occurrence) {
        this.id = id;
        this.label = label;
        this.appLabel = appLabel;
        this.occurrence = occurrence;
    }

    public String id() { return id; }
    public String label() { return label; }
    public String appLabel() { return appLabel; }
    public int occurrence() { return occurrence; }
}
