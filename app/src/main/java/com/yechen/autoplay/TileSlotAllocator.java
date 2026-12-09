package com.yechen.autoplay;

final class TileSlotAllocator {
    static final int SPEAKER_SLOTS = 8;
    static final int PROJECTION_SLOTS = 8;

    private TileSlotAllocator() {}

    static int firstFree(boolean[] occupied) {
        for (int slot = 0; slot < occupied.length; slot++) {
            if (!occupied[slot]) return slot;
        }
        return -1;
    }

    static int oldest(boolean[] occupied, long[] creationOrder) {
        int oldest = -1;
        long oldestOrder = Long.MAX_VALUE;
        for (int slot = 0; slot < occupied.length; slot++) {
            if (occupied[slot] && (oldest < 0 || creationOrder[slot] < oldestOrder)) {
                oldest = slot;
                oldestOrder = creationOrder[slot];
            }
        }
        return oldest;
    }

    static boolean isValid(int slot) {
        return slot >= 0 && slot < SPEAKER_SLOTS;
    }
}
