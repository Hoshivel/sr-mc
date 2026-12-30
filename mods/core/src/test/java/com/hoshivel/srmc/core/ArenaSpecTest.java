package com.hoshivel.srmc.core;

import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

public class ArenaSpecTest {
    @Test
    public void verifySkyClearanceChecksAll7406Blocks() {
        final Set<String> visited = new HashSet<String>();
        boolean ok = ArenaSpec.verifySkyClearance(
            100, 88, 100,
            (x, y, z) -> true,
            (x, y, z) -> {
                visited.add(x + "," + y + "," + z);
                return true;
            }
        );
        assertTrue(ok);
        assertEquals(ArenaSpec.VOLUME_BLOCKS, visited.size());
    }

    @Test
    public void verifySkyClearanceRejectsObstacleAndUnloadedCorner() {
        assertFalse(ArenaSpec.verifySkyClearance(
            0, 88, 0,
            (x, y, z) -> true,
            (x, y, z) -> !(x == 1 && y == 90 && z == 1)
        ));
        assertFalse(ArenaSpec.verifySkyClearance(
            0, 88, 0,
            (x, y, z) -> !(x == 11 && y == 97 && z == 11),
            (x, y, z) -> true
        ));
    }

    @Test
    public void fourOriginsStayInBoundsAndFirstThreeIsolateWorldOrigin() {
        int[][] origins = new int[][]{
            {100, 64, 100},
            {-240, 72, -180},
            {0, 100, 0},
            {0, -24, 0},
        };
        for (int i = 0; i < origins.length; i++) {
            int cx = origins[i][0];
            int cy = origins[i][1] + ArenaSpec.ORIGIN_Y_OFFSET;
            int cz = origins[i][2];
            boolean touchedZero = false;
            Map<String, ArenaSpec.BlockKind> world = new HashMap<String, ArenaSpec.BlockKind>();

            for (ArenaSpec.RegionFill f : ArenaSpec.FILLS) {
                for (int x = f.x1; x <= f.x2; x++) {
                    for (int y = f.y1; y <= f.y2; y++) {
                        for (int z = f.z1; z <= f.z2; z++) {
                            assertTrue(x >= ArenaSpec.MIN_X && x <= ArenaSpec.MAX_X);
                            assertTrue(y >= ArenaSpec.MIN_Y && y <= ArenaSpec.MAX_Y);
                            assertTrue(z >= ArenaSpec.MIN_Z && z <= ArenaSpec.MAX_Z);
                            if (cx + x == 0 && cy + y == 0 && cz + z == 0) touchedZero = true;
                            world.put((cx + x) + "," + (cy + y) + "," + (cz + z), f.kind);
                        }
                    }
                }
            }
            for (ArenaSpec.SingleBlock s : ArenaSpec.SINGLES) {
                assertTrue(s.x >= ArenaSpec.MIN_X && s.x <= ArenaSpec.MAX_X);
                assertTrue(s.y >= ArenaSpec.MIN_Y && s.y <= ArenaSpec.MAX_Y);
                assertTrue(s.z >= ArenaSpec.MIN_Z && s.z <= ArenaSpec.MAX_Z);
                if (cx + s.x == 0 && cy + s.y == 0 && cz + s.z == 0) touchedZero = true;
                world.put((cx + s.x) + "," + (cy + s.y) + "," + (cz + s.z), s.kind);
            }

            if (i < 3) {
                assertFalse("Origin " + i + " must not touch (0,0,0)", touchedZero);
            }
            assertEquals(
                ArenaSpec.BlockKind.MOSS_SURFACE,
                world.get((cx + ArenaSpec.LANDING_REL_X) + "," + (cy + ArenaSpec.LANDING_REL_Y) + "," + (cz + ArenaSpec.LANDING_REL_Z))
            );
            assertEquals(
                ArenaSpec.BlockKind.AIR,
                world.get((cx + ArenaSpec.LANDING_REL_X) + "," + (cy + ArenaSpec.LANDING_REL_Y + 1) + "," + (cz + ArenaSpec.LANDING_REL_Z))
            );
        }
    }

    @Test
    public void boundsAndOverlapCheckExactArenaFootprint() {
        assertTrue(ArenaSpec.isInsideBounds(100, 88, 100, 89, 84, 89));
        assertTrue(ArenaSpec.isInsideBounds(100, 88, 100, 111, 97, 111));
        assertFalse(ArenaSpec.isInsideBounds(100, 88, 100, 100, 98, 100));
        assertFalse(ArenaSpec.isInsideBounds(100, 88, 100, 88, 88, 100));
        assertFalse(ArenaSpec.isInsideBounds(100, 88, 100, 100, 88, 112));

        assertTrue(ArenaSpec.overlaps(0, 88, 0, 22, 88, 0));
        assertFalse(ArenaSpec.overlaps(0, 88, 0, 23, 88, 0));
        assertTrue(ArenaSpec.overlaps(0, 88, 0, 0, 101, 0));
        assertFalse(ArenaSpec.overlaps(0, 88, 0, 0, 102, 0));
    }

    @Test
    public void riverWaterIsFullyContainedWithinArenaSurface() {
        Map<String, ArenaSpec.BlockKind> world = new HashMap<String, ArenaSpec.BlockKind>();
        for (ArenaSpec.RegionFill f : ArenaSpec.FILLS) {
            for (int x = f.x1; x <= f.x2; x++) {
                for (int y = f.y1; y <= f.y2; y++) {
                    for (int z = f.z1; z <= f.z2; z++) {
                        world.put(x + "," + y + "," + z, f.kind);
                    }
                }
            }
        }
        for (ArenaSpec.SingleBlock s : ArenaSpec.SINGLES) {
            world.put(s.x + "," + s.y + "," + s.z, s.kind);
        }
        for (int x = -2; x <= 2; x++) {
            assertEquals(ArenaSpec.BlockKind.STONE_BRICKS, world.get(x + ",0,-11"));
            assertEquals(ArenaSpec.BlockKind.STONE_BRICKS, world.get(x + ",-1,-11"));
            assertEquals(ArenaSpec.BlockKind.STONE_BRICKS, world.get(x + ",0,11"));
            assertEquals(ArenaSpec.BlockKind.STONE_BRICKS, world.get(x + ",-1,11"));
        }
        int[][] dirs = new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}};
        for (Map.Entry<String, ArenaSpec.BlockKind> e : world.entrySet()) {
            if (e.getValue() != ArenaSpec.BlockKind.WATER) continue;
            String[] p = e.getKey().split(",");
            int x = Integer.parseInt(p[0]);
            int y = Integer.parseInt(p[1]);
            int z = Integer.parseInt(p[2]);
            for (int[] d : dirs) {
                ArenaSpec.BlockKind n = world.get((x + d[0]) + "," + (y + d[1]) + "," + (z + d[2]));
                assertNotNull("Water adjacent to void at " + (x + d[0]) + "," + (y + d[1]) + "," + (z + d[2]), n);
                assertNotEquals(
                    "Water adjacent to air at " + (x + d[0]) + "," + (y + d[1]) + "," + (z + d[2]),
                    ArenaSpec.BlockKind.AIR,
                    n
                );
            }
        }
    }
}
