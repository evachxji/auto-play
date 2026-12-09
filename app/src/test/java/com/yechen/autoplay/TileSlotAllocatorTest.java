package com.yechen.autoplay;

import static org.junit.Assert.*;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;

public class TileSlotAllocatorTest {
    @Test public void speakerAndProjectionEachHaveEightSlots() {
        assertEquals(8, TileSlotAllocator.SPEAKER_SLOTS);
        assertEquals(8, TileSlotAllocator.PROJECTION_SLOTS);
    }

    @Test public void firstUnusedSlotIsAllocatedAndReleasedSlotCanBeReused() {
        boolean[] occupied = new boolean[TileSlotAllocator.SPEAKER_SLOTS];
        assertEquals(0, TileSlotAllocator.firstFree(occupied));
        occupied[0] = true;
        occupied[1] = true;
        assertEquals(2, TileSlotAllocator.firstFree(occupied));
        occupied[0] = false;
        assertEquals(0, TileSlotAllocator.firstFree(occupied));
    }

    @Test public void exhaustedSlotsReturnNoSlot() {
        boolean[] occupied = new boolean[TileSlotAllocator.SPEAKER_SLOTS];
        java.util.Arrays.fill(occupied, true);
        assertEquals(-1, TileSlotAllocator.firstFree(occupied));
    }

    @Test public void everySlotHasADistinctSpeakerAndProjectionService() {
        Set<Class<?>> speakerServices = new HashSet<>();
        Set<Class<?>> projectionServices = new HashSet<>();
        for (int slot = 0; slot < TileSlotAllocator.SPEAKER_SLOTS; slot++) {
            Class<? extends android.service.quicksettings.TileService> speaker =
                    SpeakerTileService.serviceClass(slot);
            Class<? extends android.service.quicksettings.TileService> projection =
                    ProjectionTileService.serviceClass(slot);
            assertTrue(speakerServices.add(speaker));
            assertTrue(projectionServices.add(projection));
            assertEquals(slot, SpeakerTileService.slotForClass(speaker));
            assertEquals(slot, ProjectionTileService.slotForClass(projection));
        }
    }

    @Test public void oldestCreatedOccupiedSlotIsSelectedForReplacement() {
        boolean[] occupied = new boolean[TileSlotAllocator.SPEAKER_SLOTS];
        long[] creationOrder = new long[TileSlotAllocator.SPEAKER_SLOTS];
        occupied[2] = true;
        occupied[5] = true;
        occupied[7] = true;
        creationOrder[2] = 30;
        creationOrder[5] = 10;
        creationOrder[7] = 20;
        assertEquals(5, TileSlotAllocator.oldest(occupied, creationOrder));
        occupied[5] = false;
        assertEquals(7, TileSlotAllocator.oldest(occupied, creationOrder));
    }

    @Test public void legacyTileWithoutCreationOrderIsOldest() {
        boolean[] occupied = new boolean[TileSlotAllocator.SPEAKER_SLOTS];
        long[] creationOrder = new long[TileSlotAllocator.SPEAKER_SLOTS];
        occupied[0] = true;
        occupied[1] = true;
        creationOrder[1] = 1;
        assertEquals(0, TileSlotAllocator.oldest(occupied, creationOrder));
    }

    @Test public void savedTileAwaitingSystemAdditionIsNotReused() {
        boolean[] occupied = new boolean[TileSlotAllocator.SPEAKER_SLOTS];
        occupied[0] = true;
        assertEquals(1, TileSlotAllocator.firstFree(occupied));
    }

    @Test public void noOccupiedSlotMeansThereIsNothingToReplace() {
        assertEquals(-1, TileSlotAllocator.oldest(
                new boolean[TileSlotAllocator.SPEAKER_SLOTS],
                new long[TileSlotAllocator.SPEAKER_SLOTS]));
    }

    @Test public void invalidSlotsAreRejected() {
        assertFalse(TileSlotAllocator.isValid(-1));
        assertFalse(TileSlotAllocator.isValid(TileSlotAllocator.SPEAKER_SLOTS));
        assertThrows(IllegalArgumentException.class, () -> SpeakerTileService.serviceClass(-1));
        assertThrows(IllegalArgumentException.class,
                () -> ProjectionTileService.serviceClass(TileSlotAllocator.PROJECTION_SLOTS));
    }
}
