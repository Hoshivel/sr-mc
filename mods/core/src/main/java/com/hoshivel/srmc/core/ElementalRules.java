package com.hoshivel.srmc.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * Pure tactical rules shared across legacy Java Forge mods (1.7.10 and 1.12.2).
 */
public final class ElementalRules {
    public static final int COOLDOWN_FLAME = 12;
    public static final int COOLDOWN_FROST = 12;
    public static final int COOLDOWN_WALL = 16;
    public static final int COOLDOWN_VINE = 14;
    public static final int COOLDOWN_RIFT = 14;

    public static final int MAX_RANGE_FLAME = 12;
    public static final int MAX_RANGE_FROST = 12;
    public static final int MAX_RANGE_VINE = 12;
    public static final int MAX_RANGE_WALL = 8;
    public static final int MAX_RANGE_RIFT = 10;

    public static final int MAX_WILDFIRE_RINGS = 3;
    public static final int FREEZE_STACK_THRESHOLD = 3;

    public static final float DMG_FLAME_HIT = 5.0f;
    public static final float DMG_BURN_TICK = 2.0f;
    public static final float DMG_FROST_HIT = 3.0f;
    public static final float DMG_SHATTER = 8.0f;
    public static final float DMG_VINE_BURN = 9.0f;
    public static final float DMG_RIFT_HIT = 3.0f;
    public static final float DMG_RIFT_WALL_SLAM = 6.0f;
    public static final float DMG_RIFT_FIRE_BONUS = 5.0f;
    public static final float DMG_RIFT_CHASM = 999.0f;

    public static final float BLESSING_WILDFIRE_BONUS = 4.0f;
    public static final float BLESSING_PERMAFROST_BONUS = 4.0f;
    public static final int BLESSING_SWIFT_CD_REDUCTION = 4;

    public static final int TIMER_FIRE_SEED = 100;
    public static final int TIMER_FIRE_CHILD = 90;
    public static final int TIMER_STEAM = 100;
    public static final int TIMER_VINE = 160;
    public static final int TIMER_MELT = 180;
    public static final int TIMER_ICE_TEMP = 200;
    public static final int TIMER_MELT_REFROZEN = 220;
    public static final int TIMER_WALL = 240;
    public static final int TIMER_STEAM_WALLED = 250;
    public static final int TIMER_MELT_WALLED = 260;

    public interface CoordPredicate {
        boolean test(int x, int y, int z);
    }

    public static final class BlockCoord {
        public final int x;
        public final int y;
        public final int z;
        public final int ring;

        public BlockCoord(int x, int y, int z, int ring) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.ring = ring;
        }
    }

    private static final int[][] SPREAD_DIRS = new int[][]{
        {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1},
        {1, 1, 0}, {-1, 1, 0}, {0, 1, 1}, {0, 1, -1},
    };

    private ElementalRules() {
    }

    public static float normalizeYaw(float yawDeg) {
        float y = yawDeg % 360.0f;
        if (y >= 180.0f) y -= 360.0f;
        if (y < -180.0f) y += 360.0f;
        return y;
    }

    /**
     * Returns true when a 3x3 wall perpendicular to the caster's facing direction
     * should extend along the X axis (facing North or South).
     * Uses non-overlapping half-open sectors covering [-180, 180).
     */
    public static boolean isWallAlongX(float yawDeg) {
        float y = normalizeYaw(yawDeg);
        return (y >= -45.0f && y < 45.0f) || y >= 135.0f || y < -135.0f;
    }

    public static List<BlockCoord> buildWallOffsets(float yawDeg) {
        boolean alongX = isWallAlongX(yawDeg);
        List<BlockCoord> out = new ArrayList<BlockCoord>(9);
        for (int dy = 0; dy <= 2; dy++) {
            for (int d = -1; d <= 1; d++) {
                out.add(alongX ? new BlockCoord(d, dy, 0, 0) : new BlockCoord(0, dy, d, 0));
            }
        }
        return out;
    }

    /**
     * Plans breadth-first wildfire spread capped at maxRings (default 3).
     * Excludes the seed coordinate from the returned child list.
     */
    public static List<BlockCoord> planWildfireSpread(
        int seedX,
        int seedY,
        int seedZ,
        int maxRings,
        CoordPredicate isFlammable
    ) {
        List<BlockCoord> result = new ArrayList<BlockCoord>();
        Queue<BlockCoord> queue = new ArrayDeque<BlockCoord>();
        Set<Long> seen = new HashSet<Long>();

        queue.add(new BlockCoord(seedX, seedY, seedZ, 0));
        seen.add(SafeRestoreTracker.packPos(seedX, seedY, seedZ));

        while (!queue.isEmpty()) {
            BlockCoord curr = queue.poll();
            if (curr.ring >= maxRings) {
                continue;
            }
            for (int[] d : SPREAD_DIRS) {
                int nx = curr.x + d[0];
                int ny = curr.y + d[1];
                int nz = curr.z + d[2];
                long key = SafeRestoreTracker.packPos(nx, ny, nz);
                if (seen.contains(key)) {
                    continue;
                }
                if (isFlammable.test(nx, ny, nz)) {
                    seen.add(key);
                    BlockCoord next = new BlockCoord(nx, ny, nz, curr.ring + 1);
                    result.add(next);
                    queue.add(next);
                }
            }
        }
        return result;
    }

    public static List<BlockCoord> getAdjacentSpreadNeighbors(int x, int y, int z, int nextRing) {
        List<BlockCoord> out = new ArrayList<BlockCoord>(SPREAD_DIRS.length);
        for (int[] d : SPREAD_DIRS) {
            out.add(new BlockCoord(x + d[0], y + d[1], z + d[2], nextRing));
        }
        return out;
    }

    public static boolean shouldTriggerShatter(int currentFrostStacks) {
        return currentFrostStacks >= FREEZE_STACK_THRESHOLD;
    }

    public static boolean shouldTriggerVineBurn(int remainingVineTicks) {
        return remainingVineTicks > 0;
    }

    public static int effectiveCooldown(int baseCooldownTicks, int blessing) {
        if (blessing == SrConstants.BLESSING_SWIFT) {
            return Math.max(4, baseCooldownTicks - BLESSING_SWIFT_CD_REDUCTION);
        }
        return baseCooldownTicks;
    }
}
