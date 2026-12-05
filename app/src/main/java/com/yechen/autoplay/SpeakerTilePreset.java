package com.yechen.autoplay;

public final class SpeakerTilePreset {
    private final String name;
    private final String address;
    private final PlaybackSource source;

    public SpeakerTilePreset(String requestedName, String requestedAddress, String sourceId) {
        String trimmedAddress = requestedAddress == null ? "" : requestedAddress.trim();
        if (trimmedAddress.isEmpty()) throw new IllegalArgumentException("Missing speaker");
        PlaybackSource matched = null;
        for (PlaybackSource candidate : PlaybackSource.values()) {
            if (candidate.id().equals(sourceId)) {
                matched = candidate;
                break;
            }
        }
        if (matched == null) throw new IllegalArgumentException("Unknown playback source");
        String trimmedName = requestedName == null ? "" : requestedName.trim();
        name = trimmedName.isEmpty() ? matched.label() : trimmedName;
        address = trimmedAddress;
        source = matched;
    }

    public String name() { return name; }
    public String address() { return address; }
    public PlaybackSource source() { return source; }
}
