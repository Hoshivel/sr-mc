package com.hoshivel.srmc.core;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class SafeRestoreTrackerTest {
    @Test
    public void clearArenaOwnedNeverDeletesOpenWorldEntries() {
        SafeRestoreTracker<String> tracker = new SafeRestoreTracker<String>();
        tracker.track(0, 100, 88, 100, SafeRestoreTracker.EntryKind.WALL, "air", 240, true, false, 0);
        tracker.track(0, 105, 88, 100, SafeRestoreTracker.EntryKind.MELT_NATIVE, "ice", 180, true, false, 0);
        tracker.track(0, 102, 88, 100, SafeRestoreTracker.EntryKind.FIRE, "grass", 100, false, false, 0);
        tracker.track(0, 500, 64, 500, SafeRestoreTracker.EntryKind.WALL, "water", 240, false, false, 0);

        tracker.clearArenaOwned(0, 100, 88, 100, ArenaSpec.CLEANUP_RADIUS);

        assertFalse(tracker.contains(0, 100, 88, 100, SafeRestoreTracker.EntryKind.WALL));
        assertFalse(tracker.contains(0, 105, 88, 100, SafeRestoreTracker.EntryKind.MELT_NATIVE));
        assertTrue(tracker.contains(0, 102, 88, 100, SafeRestoreTracker.EntryKind.FIRE));
        assertTrue(tracker.contains(0, 500, 64, 500, SafeRestoreTracker.EntryKind.WALL));
    }

    @Test
    public void meltThenSteamAndRefreezeRestoreInStrictOrder() {
        SafeRestoreTracker<String> tracker = new SafeRestoreTracker<String>();
        // Native ice melted -> water (180t)
        tracker.track(0, 10, 64, 10, SafeRestoreTracker.EntryKind.MELT_NATIVE, "ice", 180, false, false, 0);
        // Water later steamed (100t)
        tracker.track(0, 10, 64, 10, SafeRestoreTracker.EntryKind.STEAM, "water", 100, false, false, 0);
        // Adjacent native ice melted then refrozen with frost bridge (200t, melt extended to 220t)
        tracker.track(0, 11, 64, 10, SafeRestoreTracker.EntryKind.MELT_NATIVE, "snow_block", 180, false, false, 0);
        tracker.track(0, 11, 64, 10, SafeRestoreTracker.EntryKind.ICE_TEMP, "water", 200, false, false, 0);

        assertEquals(220, tracker.getNativeMelt(0, 11, 64, 10).ticksRemaining);

        final List<String> events = new ArrayList<String>();
        for (int t = 1; t <= 220; t++) {
            final int tick = t;
            tracker.tick(new SafeRestoreTracker.RestoreCallback<String>() {
                @Override
                public void onSpreadFire(SafeRestoreTracker.Entry<String> entry) {
                }

                @Override
                public void onExpire(SafeRestoreTracker.Entry<String> entry) {
                    events.add(tick + ":" + entry.pos.x + ":" + entry.kind + ":" + entry.originalState);
                }
            });
        }

        assertEquals("100:10:STEAM:water", events.get(0));
        assertEquals("180:10:MELT_NATIVE:ice", events.get(1));
        assertEquals("200:11:ICE_TEMP:water", events.get(2));
        assertEquals("220:11:MELT_NATIVE:snow_block", events.get(3));
        assertEquals(0, tracker.size());
    }

    @Test
    public void wildfireSpreadsOncePerRingUpToRingThree() {
        final SafeRestoreTracker<String> tracker = new SafeRestoreTracker<String>();
        tracker.track(0, 0, 64, 0, SafeRestoreTracker.EntryKind.FIRE, "grass", 100, false, false, 0);
        final List<Integer> rings = new ArrayList<Integer>();

        for (int t = 1; t <= 200; t++) {
            tracker.tick(new SafeRestoreTracker.RestoreCallback<String>() {
                @Override
                public void onSpreadFire(SafeRestoreTracker.Entry<String> entry) {
                    rings.add(entry.fireRing + 1);
                    tracker.track(
                        0, entry.fireRing + 1, 64, 0,
                        SafeRestoreTracker.EntryKind.FIRE, "grass", 90, false, false, entry.fireRing + 1
                    );
                }

                @Override
                public void onExpire(SafeRestoreTracker.Entry<String> entry) {
                }
            });
        }

        assertEquals(3, rings.size());
        assertEquals(Integer.valueOf(1), rings.get(0));
        assertEquals(Integer.valueOf(2), rings.get(1));
        assertEquals(Integer.valueOf(3), rings.get(2));
    }

    @Test
    public void clearRemovesBothActiveAndNativeMeltEntries() {
        SafeRestoreTracker<String> tracker = new SafeRestoreTracker<String>();
        tracker.track(0, 1, 64, 1, SafeRestoreTracker.EntryKind.WALL, "air", 240, false, false, 0);
        tracker.track(0, 2, 64, 2, SafeRestoreTracker.EntryKind.MELT_NATIVE, "ice", 180, false, false, 0);
        assertEquals(2, tracker.size());

        tracker.clear();
        assertEquals(0, tracker.size());
        assertFalse(tracker.contains(0, 1, 64, 1, SafeRestoreTracker.EntryKind.WALL));
        assertFalse(tracker.contains(0, 2, 64, 2, SafeRestoreTracker.EntryKind.MELT_NATIVE));
    }

    @Test
    public void drainAllReturnsActiveEntriesBeforeNativeMelts() {
        SafeRestoreTracker<String> tracker = new SafeRestoreTracker<String>();
        tracker.track(0, 10, 64, 10, SafeRestoreTracker.EntryKind.MELT_NATIVE, "ice", 180, false, false, 0);
        tracker.track(0, 10, 64, 10, SafeRestoreTracker.EntryKind.STEAM, "water", 100, false, false, 0);

        List<SafeRestoreTracker.Entry<String>> drained = tracker.drainAll();
        assertEquals(2, drained.size());
        assertEquals(SafeRestoreTracker.EntryKind.STEAM, drained.get(0).kind);
        assertEquals(SafeRestoreTracker.EntryKind.MELT_NATIVE, drained.get(1).kind);
        assertEquals(0, tracker.size());
    }

    @Test
    public void meltThenWallRestoresWaterBeforeNativeIce() {
        SafeRestoreTracker<String> tracker = new SafeRestoreTracker<String>();
        tracker.track(0, 5, 64, 5, SafeRestoreTracker.EntryKind.MELT_NATIVE, "packed_ice", ElementalRules.TIMER_MELT, false, 0, false, 0);
        // Advance 50 ticks before placing temporary wall on melted water.
        for (int t = 0; t < 50; t++) {
            tracker.tick(new SafeRestoreTracker.RestoreCallback<String>() {
                @Override public void onSpreadFire(SafeRestoreTracker.Entry<String> entry) {}
                @Override public void onExpire(SafeRestoreTracker.Entry<String> entry) {}
            });
        }
        tracker.track(0, 5, 64, 5, SafeRestoreTracker.EntryKind.WALL, "water", ElementalRules.TIMER_WALL, false, 0, false, 0);
        assertEquals(ElementalRules.TIMER_MELT_WALLED, tracker.getNativeMelt(0, 5, 64, 5).ticksRemaining);

        final List<String> events = new ArrayList<String>();
        for (int t = 1; t <= ElementalRules.TIMER_MELT_WALLED; t++) {
            final int tick = t;
            tracker.tick(new SafeRestoreTracker.RestoreCallback<String>() {
                @Override public void onSpreadFire(SafeRestoreTracker.Entry<String> entry) {}
                @Override
                public void onExpire(SafeRestoreTracker.Entry<String> entry) {
                    events.add(tick + ":" + entry.kind + ":" + entry.originalState);
                }
            });
        }
        assertEquals("240:WALL:water", events.get(0));
        assertEquals("260:MELT_NATIVE:packed_ice", events.get(1));
        assertEquals(0, tracker.size());
    }

    @Test
    public void wallOverSteamPreservesWaterAndDelaysNativeMelt() {
        SafeRestoreTracker<String> tracker = new SafeRestoreTracker<String>();
        tracker.track(0, 7, 64, 7, SafeRestoreTracker.EntryKind.MELT_NATIVE, "blue_ice", ElementalRules.TIMER_MELT, false, 0, false, 0);
        tracker.track(0, 7, 64, 7, SafeRestoreTracker.EntryKind.STEAM, "water", ElementalRules.TIMER_STEAM, false, 0, false, 0);
        tracker.track(0, 7, 64, 7, SafeRestoreTracker.EntryKind.WALL, "air", ElementalRules.TIMER_WALL, false, 0, false, 0);

        assertEquals("water", tracker.get(0, 7, 64, 7).originalState);
        assertEquals(ElementalRules.TIMER_MELT_WALLED, tracker.getNativeMelt(0, 7, 64, 7).ticksRemaining);
    }

    @Test
    public void drainArenaOwnedIsolatesByArenaIdAndOrdersActiveBeforeMelts() {
        SafeRestoreTracker<String> tracker = new SafeRestoreTracker<String>();
        tracker.track(0, 10, 88, 10, SafeRestoreTracker.EntryKind.MELT_NATIVE, "ice", 180, true, 1, false, 0);
        tracker.track(0, 10, 88, 10, SafeRestoreTracker.EntryKind.WALL, "water", 240, true, 1, false, 0);
        tracker.track(0, 500, 88, 500, SafeRestoreTracker.EntryKind.WALL, "air", 240, true, 2, false, 0);
        tracker.track(0, 20, 64, 20, SafeRestoreTracker.EntryKind.FIRE, "grass", 100, false, 0, false, 0);

        List<SafeRestoreTracker.Entry<String>> drained = tracker.drainArenaOwned(1);
        assertEquals(2, drained.size());
        assertEquals(SafeRestoreTracker.EntryKind.WALL, drained.get(0).kind);
        assertEquals(SafeRestoreTracker.EntryKind.MELT_NATIVE, drained.get(1).kind);
        assertTrue(tracker.contains(0, 500, 88, 500, SafeRestoreTracker.EntryKind.WALL));
        assertTrue(tracker.contains(0, 20, 64, 20, SafeRestoreTracker.EntryKind.FIRE));
        assertFalse(tracker.contains(0, 10, 88, 10, SafeRestoreTracker.EntryKind.WALL));
        assertFalse(tracker.contains(0, 10, 88, 10, SafeRestoreTracker.EntryKind.MELT_NATIVE));
    }

    @Test
    public void restoreLoadedArenaOwnedRetainsUnloadedEntriesAndOrdersActiveBeforeMelts() {
        SafeRestoreTracker<String> tracker = new SafeRestoreTracker<String>();
        // Loaded position (10, 88, 10): both active WALL and underlying MELT_NATIVE.
        tracker.track(0, 10, 88, 10, SafeRestoreTracker.EntryKind.MELT_NATIVE, "ice", 180, true, 1, false, 0);
        tracker.track(0, 10, 88, 10, SafeRestoreTracker.EntryKind.WALL, "water", 240, true, 1, false, 0);
        // Unloaded position (40, 88, 10): both active WALL and underlying MELT_NATIVE must remain retained.
        tracker.track(0, 40, 88, 10, SafeRestoreTracker.EntryKind.MELT_NATIVE, "packed_ice", 180, true, 1, false, 0);
        tracker.track(0, 40, 88, 10, SafeRestoreTracker.EntryKind.WALL, "air", 240, true, 1, false, 0);
        // Another arena (arenaId=2) at loaded position must remain untouched.
        tracker.track(0, 500, 88, 500, SafeRestoreTracker.EntryKind.WALL, "air", 240, true, 2, false, 0);

        final List<String> restored = new ArrayList<String>();
        int count = tracker.restoreLoadedArenaOwned(1, entry -> {
            if (entry.pos.x == 40) {
                return false;
            }
            restored.add(entry.pos.x + ":" + entry.kind + ":" + entry.originalState);
            return true;
        });

        assertEquals(2, count);
        assertEquals("10:WALL:water", restored.get(0));
        assertEquals("10:MELT_NATIVE:ice", restored.get(1));
        assertFalse(tracker.contains(0, 10, 88, 10, SafeRestoreTracker.EntryKind.WALL));
        assertFalse(tracker.contains(0, 10, 88, 10, SafeRestoreTracker.EntryKind.MELT_NATIVE));
        assertTrue(tracker.contains(0, 40, 88, 10, SafeRestoreTracker.EntryKind.WALL));
        assertTrue(tracker.contains(0, 40, 88, 10, SafeRestoreTracker.EntryKind.MELT_NATIVE));
        assertTrue(tracker.contains(0, 500, 88, 500, SafeRestoreTracker.EntryKind.WALL));
    }
}
