package com.hoshivel.srmc.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Coordinates temporary terrain restoration and delayed wildfire ring spread
 * with strict arena-owned vs open-world isolation.
 * Native melted ice/snow records live in a separate map so overlapping
 * steam (100t) or frost bridge (200t) timers restore water first and then
 * native ice/snow at 180t/220t.
 *
 * @param <S> platform-specific saved block state (e.g., Block+meta or IBlockState)
 */
public final class SafeRestoreTracker<S> {
    public enum EntryKind {
        WALL,
        ICE_TEMP,
        STEAM,
        VINE,
        FIRE,
        MELT_NATIVE,
    }

    public static final class PosKey {
        public final int dimId;
        public final int x;
        public final int y;
        public final int z;

        public PosKey(int dimId, int x, int y, int z) {
            this.dimId = dimId;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PosKey)) return false;
            PosKey other = (PosKey) o;
            return dimId == other.dimId && x == other.x && y == other.y && z == other.z;
        }

        @Override
        public int hashCode() {
            int h = dimId;
            h = 31 * h + x;
            h = 31 * h + y;
            h = 31 * h + z;
            return h;
        }
    }

    public static final class Entry<S> {
        public final PosKey pos;
        public final EntryKind kind;
        public final S originalState;
        public final boolean arenaOwned;
        public final int arenaId;
        public final boolean persistOpen;
        public final int fireRing;
        public int ticksRemaining;
        public boolean spreadDone;

        Entry(
            PosKey pos,
            EntryKind kind,
            S originalState,
            int ticksRemaining,
            boolean arenaOwned,
            int arenaId,
            boolean persistOpen,
            int fireRing
        ) {
            this.pos = pos;
            this.kind = kind;
            this.originalState = originalState;
            this.ticksRemaining = ticksRemaining;
            this.arenaOwned = arenaOwned;
            this.arenaId = arenaId;
            this.persistOpen = persistOpen;
            this.fireRing = fireRing;
            this.spreadDone = false;
        }
    }

    public interface RestoreCallback<S> {
        void onSpreadFire(Entry<S> entry);
        void onExpire(Entry<S> entry);
    }

    private final Map<PosKey, Entry<S>> entries = new HashMap<PosKey, Entry<S>>();
    private final Map<PosKey, Entry<S>> nativeMelts = new HashMap<PosKey, Entry<S>>();

    public static long packPos(int x, int y, int z) {
        long lx = ((long) x) & 0x3FFFFFFL;
        long lz = ((long) z) & 0x3FFFFFFL;
        long ly = ((long) y) & 0xFFFL;
        return (lx << 38) | (lz << 12) | ly;
    }

    public java.util.Collection<Entry<S>> getActiveEntries() {
        return java.util.Collections.unmodifiableCollection(entries.values());
    }

    public int size() {
        return entries.size() + nativeMelts.size();
    }

    public void clear() {
        entries.clear();
        nativeMelts.clear();
    }

    public List<Entry<S>> drainAll() {
        List<Entry<S>> drained = new ArrayList<Entry<S>>(entries.size() + nativeMelts.size());
        drained.addAll(entries.values());
        drained.addAll(nativeMelts.values());
        entries.clear();
        nativeMelts.clear();
        return drained;
    }

    public Entry<S> get(int dimId, int x, int y, int z) {
        PosKey key = new PosKey(dimId, x, y, z);
        Entry<S> active = entries.get(key);
        return active != null ? active : nativeMelts.get(key);
    }

    public Entry<S> getNativeMelt(int dimId, int x, int y, int z) {
        return nativeMelts.get(new PosKey(dimId, x, y, z));
    }

    public boolean contains(int dimId, int x, int y, int z, EntryKind kind) {
        PosKey key = new PosKey(dimId, x, y, z);
        if (kind == EntryKind.MELT_NATIVE) {
            return nativeMelts.containsKey(key);
        }
        Entry<S> e = entries.get(key);
        return e != null && e.kind == kind;
    }

    public void track(
        int dimId,
        int x,
        int y,
        int z,
        EntryKind kind,
        S originalState,
        int ticks,
        boolean arenaOwned,
        boolean persistOpen,
        int fireRing
    ) {
        track(dimId, x, y, z, kind, originalState, ticks, arenaOwned, 0, persistOpen, fireRing);
    }

    public void track(
        int dimId,
        int x,
        int y,
        int z,
        EntryKind kind,
        S originalState,
        int ticks,
        boolean arenaOwned,
        int arenaId,
        boolean persistOpen,
        int fireRing
    ) {
        PosKey key = new PosKey(dimId, x, y, z);
        if (kind == EntryKind.MELT_NATIVE) {
            if (!nativeMelts.containsKey(key)) {
                nativeMelts.put(key, new Entry<S>(key, kind, originalState, ticks, arenaOwned, arenaId, persistOpen, 0));
            }
            return;
        }

        Entry<S> existing = entries.get(key);
        S savedOriginal = originalState;
        if (existing != null && existing.kind == kind) {
            existing.ticksRemaining = ticks;
        } else {
            // Preserve steamed water restoration when a temporary wall overrides an active steam tile.
            if (existing != null && existing.kind == EntryKind.STEAM && !existing.persistOpen && kind == EntryKind.WALL && existing.originalState != null) {
                savedOriginal = existing.originalState;
            }
            entries.put(key, new Entry<S>(key, kind, savedOriginal, ticks, arenaOwned, arenaId, persistOpen, fireRing));
        }

        // Delay any underlying native ice/snow record so steam, temp ice, or temp wall resolves first.
        Entry<S> melt = nativeMelts.get(key);
        if (melt != null) {
            if (kind == EntryKind.STEAM && melt.ticksRemaining < ElementalRules.TIMER_MELT) {
                melt.ticksRemaining = ElementalRules.TIMER_MELT;
            } else if (kind == EntryKind.ICE_TEMP && melt.ticksRemaining < ElementalRules.TIMER_MELT_REFROZEN) {
                melt.ticksRemaining = ElementalRules.TIMER_MELT_REFROZEN;
            } else if (kind == EntryKind.WALL && melt.ticksRemaining < ElementalRules.TIMER_MELT_WALLED) {
                melt.ticksRemaining = ElementalRules.TIMER_MELT_WALLED;
            }
        }
    }

    public Entry<S> remove(int dimId, int x, int y, int z) {
        return entries.remove(new PosKey(dimId, x, y, z));
    }

    public interface RestoreHandler<S> {
        /**
         * Attempt to restore the entry in the world.
         * Returns true if the target chunk is loaded and handled (safe to remove),
         * or false to retain the entry until the chunk reloads.
         */
        boolean tryRestore(Entry<S> entry);
    }

    /**
     * Restores and removes only arena-owned entries whose target chunks are currently loaded,
     * keeping unloaded entries retained (active overlays first, then native ice/snow melts).
     */
    public int restoreLoadedArenaOwned(int arenaId, RestoreHandler<S> handler) {
        int restored = 0;
        restored += restoreMapByArenaId(entries, arenaId, handler);
        restored += restoreMapByArenaId(nativeMelts, arenaId, handler);
        return restored;
    }

    private int restoreMapByArenaId(Map<PosKey, Entry<S>> map, int arenaId, RestoreHandler<S> handler) {
        int restored = 0;
        Iterator<Map.Entry<PosKey, Entry<S>>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Entry<S> e = it.next().getValue();
            if (e.arenaOwned && e.arenaId == arenaId && handler.tryRestore(e)) {
                it.remove();
                restored += 1;
            }
        }
        return restored;
    }

    /**
     * Drains all arena-owned entries belonging to the specified arenaId so callers can
     * restore temporary overlays (active entries first) before native ice/snow melts
     * and before deleting arena blocks.
     */
    public List<Entry<S>> drainArenaOwned(int arenaId) {
        List<Entry<S>> drained = new ArrayList<Entry<S>>();
        drainMapByArenaId(entries, arenaId, drained);
        drainMapByArenaId(nativeMelts, arenaId, drained);
        return drained;
    }

    private void drainMapByArenaId(Map<PosKey, Entry<S>> map, int arenaId, List<Entry<S>> out) {
        Iterator<Map.Entry<PosKey, Entry<S>>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Entry<S> e = it.next().getValue();
            if (e.arenaOwned && e.arenaId == arenaId) {
                out.add(e);
                it.remove();
            }
        }
    }

    public void clearArenaOwned(int dimId, int originX, int originY, int originZ, int radius) {
        int r2 = radius * radius;
        clearMapArenaOwned(entries, dimId, originX, originY, originZ, r2);
        clearMapArenaOwned(nativeMelts, dimId, originX, originY, originZ, r2);
    }

    private void clearMapArenaOwned(Map<PosKey, Entry<S>> map, int dimId, int ox, int oy, int oz, int r2) {
        Iterator<Map.Entry<PosKey, Entry<S>>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Entry<S> e = it.next().getValue();
            if (!e.arenaOwned || e.pos.dimId != dimId) {
                continue;
            }
            int dx = e.pos.x - ox;
            int dy = e.pos.y - oy;
            int dz = e.pos.z - oz;
            if (dx * dx + dy * dy + dz * dz <= r2) {
                it.remove();
            }
        }
    }

    public void tick(RestoreCallback<S> callback) {
        List<Entry<S>> toSpread = new ArrayList<Entry<S>>();
        List<Entry<S>> toExpire = new ArrayList<Entry<S>>();

        tickMap(entries, toSpread, toExpire);
        tickMap(nativeMelts, toSpread, toExpire);

        for (Entry<S> e : toSpread) {
            callback.onSpreadFire(e);
        }
        for (Entry<S> e : toExpire) {
            callback.onExpire(e);
        }
    }

    private void tickMap(Map<PosKey, Entry<S>> map, List<Entry<S>> toSpread, List<Entry<S>> toExpire) {
        Iterator<Map.Entry<PosKey, Entry<S>>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Entry<S> e = it.next().getValue();
            e.ticksRemaining -= 1;

            if (e.kind == EntryKind.FIRE && !e.spreadDone && e.fireRing < ElementalRules.MAX_WILDFIRE_RINGS) {
                int spreadThreshold = e.fireRing == 0 ? 84 : 74;
                if (e.ticksRemaining <= spreadThreshold) {
                    e.spreadDone = true;
                    toSpread.add(e);
                }
            }

            if (e.ticksRemaining <= 0) {
                it.remove();
                toExpire.add(e);
            }
        }
    }
}
