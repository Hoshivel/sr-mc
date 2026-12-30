package com.hoshivel.srmc.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure data blueprint and full-volume 23x14x23 sky-clearance verifier
 * for the Frostfire Crossing floating island arena.
 */
public final class ArenaSpec {
    public static final int MIN_X = -11;
    public static final int MAX_X = 11;
    public static final int MIN_Y = -4;
    public static final int MAX_Y = 9;
    public static final int MIN_Z = -11;
    public static final int MAX_Z = 11;
    public static final int ORIGIN_Y_OFFSET = 24;
    public static final int VOLUME_BLOCKS = 23 * 14 * 23; // 7,406

    public static final int LANDING_REL_X = -7;
    public static final int LANDING_REL_Y = 0;
    public static final int LANDING_REL_Z = 0;
    public static final int CLEANUP_RADIUS = 24;

    public static final int[][] CORNERS = new int[][]{
        {MIN_X, MIN_Y, MIN_Z},
        {MIN_X, MIN_Y, MAX_Z},
        {MIN_X, MAX_Y, MIN_Z},
        {MIN_X, MAX_Y, MAX_Z},
        {MAX_X, MIN_Y, MIN_Z},
        {MAX_X, MIN_Y, MAX_Z},
        {MAX_X, MAX_Y, MIN_Z},
        {MAX_X, MAX_Y, MAX_Z},
    };

    public enum BlockKind {
        AIR,
        DIRT,
        COARSE_DIRT,
        STONE,
        STONE_BRICKS,
        MOSSY_STONE_BRICKS,
        GRASS_BLOCK,
        MOSS_SURFACE,
        SHORT_GRASS,
        TALL_GRASS,
        POPPY,
        DANDELION,
        WATER,
        OAK_PLANKS,
        OAK_FENCE,
        OAK_LOG,
        OAK_LEAVES,
        OAK_STAIRS_EAST,
        LANTERN,
        BOUNDARY_WALL,
    }

    public static final class RegionFill {
        public final int x1;
        public final int y1;
        public final int z1;
        public final int x2;
        public final int y2;
        public final int z2;
        public final BlockKind kind;

        public RegionFill(int x1, int y1, int z1, int x2, int y2, int z2, BlockKind kind) {
            this.x1 = Math.min(x1, x2);
            this.y1 = Math.min(y1, y2);
            this.z1 = Math.min(z1, z2);
            this.x2 = Math.max(x1, x2);
            this.y2 = Math.max(y1, y2);
            this.z2 = Math.max(z1, z2);
            this.kind = kind;
        }
    }

    public static final class SingleBlock {
        public final int x;
        public final int y;
        public final int z;
        public final BlockKind kind;

        public SingleBlock(int x, int y, int z, BlockKind kind) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.kind = kind;
        }
    }

    public interface BlockPredicate {
        boolean test(int worldX, int worldY, int worldZ);
    }

    public static final List<RegionFill> FILLS;
    public static final List<SingleBlock> SINGLES;

    static {
        List<RegionFill> fills = new ArrayList<RegionFill>();
        // Clear bounding box first.
        fills.add(new RegionFill(-11, -4, -11, 11, 9, 11, BlockKind.AIR));
        // Tapered underside.
        fills.add(new RegionFill(-10, -1, -10, 10, -1, 10, BlockKind.DIRT));
        fills.add(new RegionFill(-8, -2, -8, 8, -2, 8, BlockKind.STONE));
        fills.add(new RegionFill(-5, -3, -5, 5, -3, 5, BlockKind.STONE_BRICKS));
        // West meadow.
        fills.add(new RegionFill(-10, 0, -10, -3, 0, 10, BlockKind.GRASS_BLOCK));
        fills.add(new RegionFill(-8, 0, -4, -4, 0, 4, BlockKind.MOSS_SURFACE));
        fills.add(new RegionFill(-9, 1, -3, -5, 1, -1, BlockKind.SHORT_GRASS));
        fills.add(new RegionFill(-9, 1, 2, -5, 1, 4, BlockKind.SHORT_GRASS));
        // Central river channel.
        fills.add(new RegionFill(-2, -1, -10, 2, -1, 10, BlockKind.COARSE_DIRT));
        fills.add(new RegionFill(-2, 0, -10, 2, 0, 10, BlockKind.WATER));
        // Solid stone retaining walls enclosing north and south river ends.
        fills.add(new RegionFill(-2, -1, -11, 2, 0, -11, BlockKind.STONE_BRICKS));
        fills.add(new RegionFill(-2, -1, 11, 2, 0, 11, BlockKind.STONE_BRICKS));
        // Wooden bridge.
        fills.add(new RegionFill(-3, 0, -1, 3, 0, 1, BlockKind.OAK_PLANKS));
        fills.add(new RegionFill(-2, 1, -2, 2, 1, -2, BlockKind.OAK_FENCE));
        fills.add(new RegionFill(-2, 1, 2, 2, 1, 2, BlockKind.OAK_FENCE));
        // East meadow.
        fills.add(new RegionFill(3, 0, -10, 10, 0, 10, BlockKind.GRASS_BLOCK));
        fills.add(new RegionFill(3, 0, -5, 6, 0, 5, BlockKind.MOSS_SURFACE));
        fills.add(new RegionFill(3, 1, -4, 5, 1, -2, BlockKind.SHORT_GRASS));
        fills.add(new RegionFill(3, 1, 2, 5, 1, 4, BlockKind.SHORT_GRASS));
        // Elevated east stone ledge.
        fills.add(new RegionFill(6, 1, -7, 9, 2, 7, BlockKind.STONE_BRICKS));
        fills.add(new RegionFill(7, 2, -6, 8, 2, 6, BlockKind.MOSSY_STONE_BRICKS));
        // Corner stone pillars.
        fills.add(new RegionFill(-10, 1, -10, -10, 3, -10, BlockKind.STONE_BRICKS));
        fills.add(new RegionFill(-10, 1, 10, -10, 3, 10, BlockKind.STONE_BRICKS));
        fills.add(new RegionFill(10, 1, -10, 10, 3, -10, BlockKind.STONE_BRICKS));
        fills.add(new RegionFill(10, 1, 10, 10, 3, 10, BlockKind.STONE_BRICKS));
        // West oak tree.
        fills.add(new RegionFill(-7, 1, 6, -7, 4, 6, BlockKind.OAK_LOG));
        fills.add(new RegionFill(-9, 3, 4, -5, 4, 8, BlockKind.OAK_LEAVES));
        fills.add(new RegionFill(-8, 5, 5, -6, 5, 7, BlockKind.OAK_LEAVES));
        fills.add(new RegionFill(-7, 3, 6, -7, 4, 6, BlockKind.OAK_LOG));
        // East oak tree.
        fills.add(new RegionFill(5, 1, -7, 5, 4, -7, BlockKind.OAK_LOG));
        fills.add(new RegionFill(3, 3, -9, 7, 4, -5, BlockKind.OAK_LEAVES));
        fills.add(new RegionFill(4, 5, -8, 6, 5, -6, BlockKind.OAK_LEAVES));
        fills.add(new RegionFill(5, 3, -7, 5, 4, -7, BlockKind.OAK_LOG));
        // Perimeter boundary to prevent void knockbacks.
        fills.add(new RegionFill(-11, 1, -11, -11, 6, 11, BlockKind.BOUNDARY_WALL));
        fills.add(new RegionFill(11, 1, -11, 11, 6, 11, BlockKind.BOUNDARY_WALL));
        fills.add(new RegionFill(-11, 1, -11, 11, 6, -11, BlockKind.BOUNDARY_WALL));
        fills.add(new RegionFill(-11, 1, 11, 11, 6, 11, BlockKind.BOUNDARY_WALL));
        FILLS = Collections.unmodifiableList(fills);

        List<SingleBlock> singles = new ArrayList<SingleBlock>();
        singles.add(new SingleBlock(-6, 1, -2, BlockKind.POPPY));
        singles.add(new SingleBlock(-5, 1, 3, BlockKind.DANDELION));
        singles.add(new SingleBlock(-3, 1, -2, BlockKind.OAK_LOG));
        singles.add(new SingleBlock(-3, 2, -2, BlockKind.LANTERN));
        singles.add(new SingleBlock(-3, 1, 2, BlockKind.OAK_LOG));
        singles.add(new SingleBlock(-3, 2, 2, BlockKind.LANTERN));
        singles.add(new SingleBlock(3, 1, -2, BlockKind.OAK_LOG));
        singles.add(new SingleBlock(3, 2, -2, BlockKind.LANTERN));
        singles.add(new SingleBlock(3, 1, 2, BlockKind.OAK_LOG));
        singles.add(new SingleBlock(3, 2, 2, BlockKind.LANTERN));
        singles.add(new SingleBlock(4, 1, 3, BlockKind.TALL_GRASS));
        singles.add(new SingleBlock(4, 1, -3, BlockKind.POPPY));
        singles.add(new SingleBlock(5, 1, -1, BlockKind.OAK_STAIRS_EAST));
        singles.add(new SingleBlock(5, 1, 0, BlockKind.OAK_STAIRS_EAST));
        singles.add(new SingleBlock(5, 1, 1, BlockKind.OAK_STAIRS_EAST));
        singles.add(new SingleBlock(6, 2, -1, BlockKind.OAK_STAIRS_EAST));
        singles.add(new SingleBlock(6, 2, 0, BlockKind.OAK_STAIRS_EAST));
        singles.add(new SingleBlock(6, 2, 1, BlockKind.OAK_STAIRS_EAST));
        singles.add(new SingleBlock(-10, 4, -10, BlockKind.LANTERN));
        singles.add(new SingleBlock(-10, 4, 10, BlockKind.LANTERN));
        singles.add(new SingleBlock(10, 4, -10, BlockKind.LANTERN));
        singles.add(new SingleBlock(10, 4, 10, BlockKind.LANTERN));
        SINGLES = Collections.unmodifiableList(singles);
    }

    private ArenaSpec() {
    }

    public static boolean isInsideBounds(int originX, int originY, int originZ, int wx, int wy, int wz) {
        return wx >= originX + MIN_X && wx <= originX + MAX_X
            && wy >= originY + MIN_Y && wy <= originY + MAX_Y
            && wz >= originZ + MIN_Z && wz <= originZ + MAX_Z;
    }

    public static boolean overlaps(int ax, int ay, int az, int bx, int by, int bz) {
        int maxDx = MAX_X - MIN_X; // 22
        int maxDy = MAX_Y - MIN_Y; // 13
        int maxDz = MAX_Z - MIN_Z; // 22
        return Math.abs(ax - bx) <= maxDx
            && Math.abs(ay - by) <= maxDy
            && Math.abs(az - bz) <= maxDz;
    }

    public static boolean areCornersLoaded(int originX, int originY, int originZ, BlockPredicate isLoaded) {
        for (int[] corner : CORNERS) {
            if (!isLoaded.test(originX + corner[0], originY + corner[1], originZ + corner[2])) {
                return false;
            }
        }
        return true;
    }

    /**
     * Read-only verification across all 8 bounding corners and all 7,406 interior blocks.
     */
    public static boolean verifySkyClearance(
        int originX,
        int originY,
        int originZ,
        BlockPredicate isLoaded,
        BlockPredicate isClearAir
    ) {
        if (!areCornersLoaded(originX, originY, originZ, isLoaded)) {
            return false;
        }
        for (int dy = MIN_Y; dy <= MAX_Y; dy++) {
            for (int dx = MIN_X; dx <= MAX_X; dx++) {
                for (int dz = MIN_Z; dz <= MAX_Z; dz++) {
                    int wx = originX + dx;
                    int wy = originY + dy;
                    int wz = originZ + dz;
                    if (!isLoaded.test(wx, wy, wz) || !isClearAir.test(wx, wy, wz)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
